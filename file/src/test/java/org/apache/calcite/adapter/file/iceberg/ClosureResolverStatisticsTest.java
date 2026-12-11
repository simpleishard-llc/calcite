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
package org.apache.calcite.adapter.file.iceberg;

import org.apache.iceberg.BlobMetadata;
import org.apache.iceberg.GenericStatisticsFile;
import org.apache.iceberg.PartitionSpec;
import org.apache.iceberg.Schema;
import org.apache.iceberg.Table;
import org.apache.iceberg.types.Types;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The R2 sync copies, and the R2 cleanup keeps, what the closure resolvers print, so a table's
 * statistics file has to be in that output.
 */
@Tag("unit")
@Isolated("captures System.out")
public class ClosureResolverStatisticsTest {

  @TempDir
  Path tempDir;

  @AfterEach void tearDown() {
    IcebergCatalogManager.clearCache();
  }

  private String warehouseWithStatistics() throws Exception {
    // the resolvers take a URI, which a bare Windows path is not
    String warehouse = tempDir.toUri() + "warehouse";
    Map<String, Object> catalogConfig = new HashMap<>();
    catalogConfig.put("catalogType", "hadoop");
    catalogConfig.put("warehousePath", warehouse);
    Table table = IcebergCatalogManager.createTable(catalogConfig, "trade",
        new Schema(Types.NestedField.optional(1, "name", Types.StringType.get())),
        PartitionSpec.unpartitioned());
    table.newAppend().commit();
    table.refresh();
    Path file = tempDir.resolve("warehouse").resolve("trade").resolve("metadata")
        .resolve("stats-1-a.puffin");
    Files.write(file, new byte[] {1, 2, 3});
    long snapshotId = table.currentSnapshot().snapshotId();
    table.updateStatistics()
        .setStatistics(snapshotId, new GenericStatisticsFile(snapshotId, file.toUri().toString(), 3L, 1L,
            Collections.<BlobMetadata>emptyList()))
        .commit();
    return warehouse;
  }

  private interface Resolver {
    void run(String[] args) throws Exception;
  }

  private static List<String> outputOf(Resolver resolver, String... args) throws Exception {
    PrintStream original = System.out;
    ByteArrayOutputStream captured = new ByteArrayOutputStream();
    System.setOut(new PrintStream(captured, true, "UTF-8"));
    try {
      resolver.run(args);
    } finally {
      System.setOut(original);
    }
    return Arrays.asList(captured.toString("UTF-8").split("\\R"));
  }

  @Test void currentClosureListsTheStatisticsFileWithItsSize() throws Exception {
    List<String> out = outputOf(ClosureResolver::main,
        "--warehouse", warehouseWithStatistics(), "--table", "trade", "--sizes");

    assertTrue(out.contains("metadata/stats-1-a.puffin\t3"), out.toString());
  }

  @Test void retainedClosureListsTheStatisticsFile() throws Exception {
    List<String> out = outputOf(RetainedClosureResolver::main,
        "--warehouse", warehouseWithStatistics(), "--table", "trade");

    assertTrue(out.contains("metadata/stats-1-a.puffin"), out.toString());
  }
}
