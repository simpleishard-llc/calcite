/*
 * Copyright (c) 2026 Kenneth Stott
 *
 * This source code is licensed under the Business Source License 1.1
 * found in the LICENSE-BSL.txt file in the root directory of this source tree.
 *
 * NOTICE: Use of this software for training artificial intelligence or
 * machine learning models is strictly prohibited without explicit written
 * permission from the copyright holder.
 */
package org.apache.calcite.adapter.file.etl;

import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import org.apache.hadoop.conf.Configuration;
import org.apache.iceberg.Table;
import org.apache.iceberg.data.IcebergGenerics;
import org.apache.iceberg.data.Record;
import org.apache.iceberg.hadoop.HadoopTables;
import org.apache.iceberg.io.CloseableIterable;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A batch that fails for good against a real HTTP source is a failed batch: the other batches
 * commit, the failed one is named in the result, and its partition keeps the rows of the earlier
 * good run.
 */
@Tag("unit")
public class EtlPipelineFailedBatchTest {

  private static final String NAME = "failed_batch_test";

  @TempDir
  File tempDir;

  private HttpServer server;
  private final AtomicInteger requests = new AtomicInteger();
  private volatile String version = "v1";
  private volatile int statusForB = 200;

  @BeforeEach void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/data/", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        requests.incrementAndGet();
        String unit = exchange.getRequestURI().getPath().substring("/data/".length());
        int status = "b".equals(unit) ? statusForB : 200;
        byte[] bytes = status == 200
            ? ("[{\"unit\":\"" + unit + "\",\"v\":\"" + version + "\"}]")
                .getBytes(StandardCharsets.UTF_8)
            : "gateway timeout".getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
          out.write(bytes);
        }
        exchange.close();
      }
    });
    server.start();
  }

  @AfterEach void stopServer() {
    server.stop(0);
  }

  private EtlPipelineConfig config(File warehouseDir) {
    Map<String, DimensionConfig> dims = new LinkedHashMap<String, DimensionConfig>();
    dims.put("unit", DimensionConfig.builder()
        .name("unit")
        .type(DimensionType.LIST)
        .values(Arrays.asList("a", "b", "c"))
        .build());
    List<ColumnConfig> columns = Arrays.asList(
        ColumnConfig.builder().name("unit").type("VARCHAR").build(),
        ColumnConfig.builder().name("v").type("VARCHAR").build());
    return EtlPipelineConfig.builder()
        .name(NAME)
        .source(HttpSourceConfig.builder()
            .url("http://127.0.0.1:" + server.getAddress().getPort() + "/data/{unit}")
            .build())
        .dimensions(dims)
        .materialize(MaterializeConfig.builder()
            .enabled(true)
            .format(MaterializeConfig.Format.ICEBERG)
            .name(NAME)
            .targetTableId(NAME)
            .output(MaterializeOutputConfig.builder().build())
            .columns(columns)
            .partition(MaterializePartitionConfig.builder()
                .columns(Collections.singletonList("unit"))
                .build())
            .iceberg(MaterializeConfig.IcebergConfig.builder()
                .catalogType(MaterializeConfig.IcebergConfig.CatalogType.HADOOP)
                .warehousePath(warehouseDir.getAbsolutePath())
                .namespace("default")
                .overwritePartitions(true)
                .build())
            .build())
        .build();
  }

  private EtlResult run(File warehouseDir) throws IOException {
    return new EtlPipeline(config(warehouseDir), new LocalFileStorageProvider(),
        warehouseDir.getAbsolutePath(), null,
        new EtlPipelineRecreateTrackerTest.MemoryTracker(), null, null).execute();
  }

  private static Map<String, String> rows(File warehouseDir) throws IOException {
    Table table = new HadoopTables(new Configuration())
        .load(new File(warehouseDir, NAME).getAbsolutePath());
    Map<String, String> byUnit = new TreeMap<String, String>();
    try (CloseableIterable<Record> records = IcebergGenerics.read(table).build()) {
      for (Record r : records) {
        byUnit.put(String.valueOf(r.getField("unit")), String.valueOf(r.getField("v")));
      }
    }
    return byUnit;
  }

  @Test void batchThatFailsAfterItsRetriesIsFailedAndKeepsItsPartition() throws IOException {
    File warehouseDir = new File(tempDir, "warehouse");
    warehouseDir.mkdirs();

    EtlResult first = run(warehouseDir);
    assertFalse(first.isFailed(), String.valueOf(first.getFailureMessage()));
    assertEquals(3, first.getSuccessfulBatches());

    version = "v2";
    statusForB = 524;
    EtlResult second = run(warehouseDir);

    assertEquals(2, second.getSuccessfulBatches(), second.toString());
    assertEquals(1, second.getFailedBatches(), second.toString());
    assertEquals(0, second.getSkippedBatches(), second.toString());
    assertTrue(second.isPartiallyFailed() || second.isFailed(), second.toString());
    assertEquals(1, second.getErrors().size(), second.getErrors().toString());
    assertTrue(second.getErrors().get(0).contains("unit=b"), second.getErrors().get(0));
    Map<String, String> expected = new TreeMap<String, String>();
    expected.put("a", "v2");
    expected.put("b", "v1");
    expected.put("c", "v2");
    assertEquals(expected, rows(warehouseDir));
  }
}
