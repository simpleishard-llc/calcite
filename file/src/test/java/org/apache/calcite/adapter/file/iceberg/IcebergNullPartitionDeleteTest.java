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

import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import org.apache.iceberg.DataFile;
import org.apache.iceberg.FileScanTask;
import org.apache.iceberg.PartitionSpec;
import org.apache.iceberg.Schema;
import org.apache.iceberg.Table;
import org.apache.iceberg.io.CloseableIterable;
import org.apache.iceberg.types.Types;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Files written with no value for a partition column can be found and removed whole. */
@Tag("unit")
public class IcebergNullPartitionDeleteTest {

  @TempDir
  Path tempDir;

  private Table table;
  private IcebergTableWriter writer;

  @BeforeEach void setUp() throws Exception {
    Schema schema = new Schema(
        Types.NestedField.optional(1, "id", Types.IntegerType.get()),
        Types.NestedField.optional(2, "type", Types.StringType.get()),
        Types.NestedField.optional(3, "first_seen", Types.StringType.get()));
    Map<String, Object> catalogConfig = new HashMap<>();
    catalogConfig.put("catalogType", "hadoop");
    catalogConfig.put("warehousePath", tempDir.resolve("warehouse").toString());
    table = IcebergCatalogManager.createTable(catalogConfig, "null_partition", schema,
        PartitionSpec.builderFor(schema).identity("type").identity("first_seen").build());
    writer = new IcebergTableWriter(table, new LocalFileStorageProvider());
  }

  @AfterEach void tearDown() {
    IcebergCatalogManager.clearCache();
  }

  private DataFile write(int rowCount, String firstSeen) throws Exception {
    List<Map<String, Object>> rows = new ArrayList<>();
    for (int i = 0; i < rowCount; i++) {
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("id", i);
      row.put("type", "ioc_urls");
      row.put("first_seen", "2026-11-29");
      rows.add(row);
    }
    Map<String, String> partition = new LinkedHashMap<>();
    partition.put("type", "ioc_urls");
    if (firstSeen != null) {
      partition.put("first_seen", firstSeen);
    }
    return writer.writeRecords(rows, partition);
  }

  private long rowCount() throws Exception {
    table.refresh();
    long count = 0;
    try (CloseableIterable<FileScanTask> tasks = table.newScan().planFiles()) {
      for (FileScanTask task : tasks) {
        count += task.file().recordCount();
      }
    }
    return count;
  }

  @Test void onlyTheNullPartitionFilesAreRemoved() throws Exception {
    writer.replacePartitionsDataFiles(Arrays.asList(write(5, "2026-11-29"), write(7, null)));
    assertEquals(12, rowCount());

    List<DataFile> nullFiles = writer.filesWithNullPartition("first_seen");
    assertEquals(1, nullFiles.size());
    assertEquals(7, nullFiles.get(0).recordCount());

    writer.deleteDataFiles(nullFiles);
    assertEquals(5, rowCount());
    assertEquals(0, writer.filesWithNullPartition("first_seen").size());
  }
}
