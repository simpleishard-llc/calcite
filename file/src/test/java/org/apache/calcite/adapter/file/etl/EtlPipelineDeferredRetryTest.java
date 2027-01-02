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
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A table whose commit a failed unit blocks fetches the units that failed with a transient error
 * again at the end of the run, before deciding whether to commit. The parameter is the number of
 * fetch threads.
 */
@Tag("unit")
public class EtlPipelineDeferredRetryTest {

  private static final String NAME = "deferred_retry_test";

  @TempDir
  File tempDir;

  private HttpServer server;
  /** Requests seen per unit and offset, as {@code unit@offset}. */
  private final Map<String, Integer> requests = new ConcurrentHashMap<String, Integer>();
  /** Failures left to serve per {@code unit@offset}. */
  private final Map<String, Integer> failures = new ConcurrentHashMap<String, Integer>();
  private volatile int failureStatus = 500;
  private volatile String version = "v1";

  @BeforeEach void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/data/", new HttpHandler() {
      @Override public synchronized void handle(HttpExchange exchange) throws IOException {
        String unit = exchange.getRequestURI().getPath().substring("/data/".length());
        String query = exchange.getRequestURI().getQuery();
        int offset = Integer.parseInt(query.replaceAll(".*offset=(\\d+).*", "$1"));
        String key = unit + "@" + offset;
        Integer seen = requests.get(key);
        requests.put(key, seen == null ? 1 : seen + 1);
        Integer left = failures.get(key);
        int status = 200;
        if (left != null && left > 0) {
          failures.put(key, left - 1);
          status = failureStatus;
        }
        // Two one-row pages per unit, then an empty one.
        String body = status != 200 ? "unavailable"
            : offset < 2
                ? "[{\"unit\":\"" + unit + "\",\"row\":\"" + offset + "\",\"v\":\"" + version
                    + "\"}]"
                : "[]";
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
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

  private EtlPipelineConfig config(File warehouseDir, List<String> units, int threads) {
    Map<String, DimensionConfig> dims = new LinkedHashMap<String, DimensionConfig>();
    dims.put("grp", DimensionConfig.builder()
        .name("grp")
        .type(DimensionType.LIST)
        .values(Collections.singletonList("g"))
        .build());
    dims.put("unit", DimensionConfig.builder()
        .name("unit")
        .type(DimensionType.LIST)
        .values(units)
        .build());
    List<ColumnConfig> columns = Arrays.asList(
        ColumnConfig.builder().name("grp").type("VARCHAR").build(),
        ColumnConfig.builder().name("unit").type("VARCHAR").build(),
        ColumnConfig.builder().name("row").type("VARCHAR").build(),
        ColumnConfig.builder().name("v").type("VARCHAR").build());
    Map<String, Object> rateLimit = new LinkedHashMap<String, Object>();
    rateLimit.put("requestsPerSecond", 0);
    rateLimit.put("maxRetries", 1);
    rateLimit.put("retryBackoffMs", 1);
    return EtlPipelineConfig.builder()
        .name(NAME)
        .source(HttpSourceConfig.builder()
            .url("http://127.0.0.1:" + server.getAddress().getPort() + "/data/{unit}")
            .rateLimit(HttpSourceConfig.RateLimitConfig.fromMap(rateLimit))
            .response(HttpSourceConfig.ResponseConfig.fromMap(paginatedResponse()))
            .parallel(threads)
            .build())
        .dimensions(dims)
        .materialize(MaterializeConfig.builder()
            .enabled(true)
            .format(MaterializeConfig.Format.ICEBERG)
            .name(NAME)
            .targetTableId(NAME)
            .output(MaterializeOutputConfig.builder().build())
            .columns(columns)
            .options(MaterializeOptionsConfig.builder().batchSize(1).build())
            .partition(MaterializePartitionConfig.builder()
                .columns(Collections.singletonList("grp"))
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

  private static Map<String, Object> paginatedResponse() {
    Map<String, Object> pagination = new LinkedHashMap<String, Object>();
    pagination.put("type", "offset");
    pagination.put("limitParam", "limit");
    pagination.put("offsetParam", "offset");
    pagination.put("pageSize", 1);
    Map<String, Object> response = new LinkedHashMap<String, Object>();
    response.put("format", "json");
    response.put("pagination", pagination);
    return response;
  }

  private EtlResult run(File warehouseDir, List<String> units, int threads) throws IOException {
    EtlPipelineConfig config = config(warehouseDir, units, threads);
    assertTrue(PartialPartitionGuard.applies(config), "the table must block on a failed unit");
    return new EtlPipeline(config, new LocalFileStorageProvider(),
        warehouseDir.getAbsolutePath(), null,
        new EtlPipelineRecreateTrackerTest.MemoryTracker(), null, null) {
      @Override protected long[] failedUnitRetryDelaysMs() {
        return new long[] {1L, 1L};
      }
    }.execute();
  }

  /** Every row of the table as {@code unit/row/v}, sorted, duplicates kept. */
  private static List<String> rows(File warehouseDir) throws IOException {
    Table table = new HadoopTables(new Configuration())
        .load(new File(warehouseDir, NAME).getAbsolutePath());
    List<String> rows = new ArrayList<String>();
    try (CloseableIterable<Record> records = IcebergGenerics.read(table).build()) {
      for (Record r : records) {
        rows.add(r.getField("unit") + "/" + r.getField("row") + "/" + r.getField("v"));
      }
    }
    Collections.sort(rows);
    return rows;
  }

  private static List<String> expected(List<String> units, String version) {
    List<String> rows = new ArrayList<String>();
    for (String unit : units) {
      rows.add(unit + "/0/" + version);
      rows.add(unit + "/1/" + version);
    }
    Collections.sort(rows);
    return rows;
  }

  private static List<String> units(int count) {
    List<String> units = new ArrayList<String>();
    for (int i = 0; i < count; i++) {
      units.add("u" + (10 + i));
    }
    return units;
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 2})
  void aUnitThatFailsPartWayIsFetchedAgainAndWrittenOnce(int threads) throws IOException {
    File warehouse = new File(tempDir, "recovered");
    // The first page is delivered and written to a chunk; the second fails twice, which is the
    // request and its one retry.
    failures.put("u11@1", 2);

    EtlResult result = run(warehouse, units(3), threads);

    assertFalse(result.isFailed(), result.getFailureMessage());
    assertEquals(3, result.getSuccessfulBatches());
    assertEquals(0, result.getFailedBatches());
    assertTrue(result.getErrors().isEmpty(), result.getErrors().toString());
    assertEquals(expected(units(3), "v1"), rows(warehouse));
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 2})
  void aUnitThatRecoversOnTheSecondPassCommits(int threads) throws IOException {
    File warehouse = new File(tempDir, "second_pass");
    failures.put("u11@0", 4);

    EtlResult result = run(warehouse, units(3), threads);

    assertFalse(result.isFailed(), result.getFailureMessage());
    assertEquals(expected(units(3), "v1"), rows(warehouse));
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 2})
  void aUnitThatKeepsFailingStillRefusesTheCommit(int threads) throws IOException {
    File warehouse = new File(tempDir, "persistent");
    run(warehouse, units(3), threads);
    requests.clear();
    version = "v2";
    failures.put("u11@0", Integer.MAX_VALUE);

    EtlResult result = run(warehouse, units(3), threads);

    assertTrue(result.isFailed());
    assertTrue(result.getFailureMessage().contains("refusing to commit"),
        result.getFailureMessage());
    // The dispatch and two passes, each one request and one retry.
    assertEquals(Integer.valueOf(6), requests.get("u11@0"));
    assertEquals(expected(units(3), "v1"), rows(warehouse));
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 2})
  void aStatusThatIsNotTransientIsNotRetried(int threads) throws IOException {
    File warehouse = new File(tempDir, "bad_request");
    failureStatus = 422;
    failures.put("u11@0", Integer.MAX_VALUE);

    EtlResult result = run(warehouse, units(3), threads);

    assertTrue(result.isFailed());
    assertEquals(Integer.valueOf(1), requests.get("u11@0"));
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 2})
  void tooManyFailedUnitsAreNotRetried(int threads) throws IOException {
    File warehouse = new File(tempDir, "source_down");
    for (int i = 0; i < 4; i++) {
      failures.put("u1" + i + "@0", Integer.MAX_VALUE);
    }

    EtlResult result = run(warehouse, units(8), threads);

    assertTrue(result.isFailed());
    assertEquals(Integer.valueOf(2), requests.get("u10@0"));
  }
}
