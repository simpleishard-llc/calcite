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
import org.apache.iceberg.expressions.Expressions;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rows of a file without a partition value move into the partition their own value names. */
@Tag("unit")
public class IcebergPartitionMoveTest {

  @TempDir
  Path tempDir;

  private Table table;
  private IcebergTableWriter writer;

  @BeforeEach void setUp() throws Exception {
    Schema schema = new Schema(
        Types.NestedField.optional(1, "id", Types.IntegerType.get()),
        Types.NestedField.optional(2, "type", Types.StringType.get()),
        Types.NestedField.optional(3, "as_of", Types.StringType.get()));
    Map<String, Object> cfg = new HashMap<>();
    cfg.put("catalogType", "hadoop");
    cfg.put("warehousePath", tempDir.resolve("warehouse").toString());
    table = IcebergCatalogManager.createTable(cfg, "move_partition", schema,
        PartitionSpec.builderFor(schema).identity("type").identity("as_of").build());
    writer = new IcebergTableWriter(table, new LocalFileStorageProvider());
  }

  @AfterEach void tearDown() {
    IcebergCatalogManager.clearCache();
  }

  /** Writes rows whose as_of column is {@code asOf}; the partition tuple gets it only if given. */
  private DataFile write(int n, String asOf, String partitionAsOf) throws Exception {
    List<Map<String, Object>> rows = new ArrayList<>();
    for (int i = 0; i < n; i++) {
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("id", i);
      row.put("type", "t");
      row.put("as_of", asOf);
      rows.add(row);
    }
    Map<String, String> partition = new LinkedHashMap<>();
    partition.put("type", "t");
    if (partitionAsOf != null) {
      partition.put("as_of", partitionAsOf);
    }
    return writer.writeRecords(rows, partition);
  }

  private long rows(org.apache.iceberg.expressions.Expression filter) throws Exception {
    table.refresh();
    long count = 0;
    try (CloseableIterable<FileScanTask> tasks = table.newScan().filter(filter).planFiles()) {
      for (FileScanTask task : tasks) {
        count += task.file().recordCount();
      }
    }
    return count;
  }

  @Test void movesRowsIntoTheirPartitionInOneSnapshot() throws Exception {
    writer.replacePartitionsDataFiles(Arrays.asList(write(5, "2026-11-28", "2026-11-28"),
        write(7, "2026-11-23", null)));
    assertEquals(0, rows(Expressions.equal("as_of", "2026-11-23")));

    IcebergTableWriter.PartitionMoveReport dry = writer.movePartitionlessFiles("as_of", false, false);
    assertEquals(1, dry.sourceFiles.size());
    assertEquals(7, dry.sourceRows);
    assertEquals(Long.valueOf(7), dry.rowsByTargetPartition.get("type=t/as_of=2026-11-23"));
    assertEquals(1, writer.filesWithNullPartition("as_of").size());

    IcebergTableWriter.PartitionMoveReport done = writer.movePartitionlessFiles("as_of", true, false);
    assertNotNull(done.committedSnapshotId);
    assertNotNull(done.rollbackSnapshotId);
    assertEquals(12, rows(Expressions.alwaysTrue()));
    assertEquals(7, rows(Expressions.equal("as_of", "2026-11-23")));
    assertEquals(0, writer.filesWithNullPartition("as_of").size());
    assertTrue(writer.movePartitionlessFiles("as_of", false, false).sourceFiles.isEmpty());
  }

  @Test void refusesWhenTheColumnIsNullInARow() throws Exception {
    writer.replacePartitionsDataFiles(Arrays.asList(write(3, null, null)));
    assertThrows(IllegalStateException.class,
        () -> writer.movePartitionlessFiles("as_of", false, false));
    assertEquals(1, writer.filesWithNullPartition("as_of").size());
  }

  @Test void refusesWhenTheTargetPartitionHoldsRows() throws Exception {
    writer.replacePartitionsDataFiles(Arrays.asList(write(5, "2026-11-23", "2026-11-23"),
        write(7, "2026-11-23", null)));
    assertThrows(IllegalStateException.class,
        () -> writer.movePartitionlessFiles("as_of", true, false));
    assertEquals(1, writer.filesWithNullPartition("as_of").size());
    assertEquals(12, rows(Expressions.alwaysTrue()));

    writer.movePartitionlessFiles("as_of", true, true);
    assertEquals(12, rows(Expressions.equal("as_of", "2026-11-23")));
  }

  private Table typedTable(String name, Types.NestedField column) {
    Schema schema = new Schema(
        Types.NestedField.optional(1, "id", Types.IntegerType.get()),
        Types.NestedField.optional(2, "type", Types.StringType.get()),
        column);
    Map<String, Object> cfg = new HashMap<>();
    cfg.put("catalogType", "hadoop");
    cfg.put("warehousePath", tempDir.resolve("warehouse").toString());
    return IcebergCatalogManager.createTable(cfg, name, schema,
        PartitionSpec.builderFor(schema).identity("type").identity(column.name()).build());
  }

  /** Moves a partitionless file of one row per value; returns the report of the execute run. */
  private IcebergTableWriter.PartitionMoveReport moveTyped(Table t, String column,
      Object... values) throws Exception {
    IcebergTableWriter w = new IcebergTableWriter(t, new LocalFileStorageProvider());
    List<Map<String, Object>> rows = new ArrayList<>();
    for (int i = 0; i < values.length; i++) {
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("id", i);
      row.put("type", "t");
      row.put(column, values[i]);
      rows.add(row);
    }
    Map<String, String> partition = new LinkedHashMap<>();
    partition.put("type", "t");
    w.replacePartitionsDataFiles(Arrays.asList(w.writeRecords(rows, partition)));
    assertEquals(1, w.filesWithNullPartition(column).size());
    IcebergTableWriter.PartitionMoveReport dry = w.movePartitionlessFiles(column, false, false);
    assertEquals(values.length, dry.sourceRows);
    IcebergTableWriter.PartitionMoveReport done = w.movePartitionlessFiles(column, true, false);
    assertNotNull(done.committedSnapshotId);
    assertEquals(0, w.filesWithNullPartition(column).size());
    assertTrue(w.movePartitionlessFiles(column, false, false).sourceFiles.isEmpty());
    return dry;
  }

  @Test void movesRowsOfADatePartition() throws Exception {
    Table t = typedTable("move_date",
        Types.NestedField.optional(3, "as_of", Types.DateType.get()));
    IcebergTableWriter.PartitionMoveReport r = moveTyped(t, "as_of",
        java.time.LocalDate.of(2026, 11, 23), java.time.LocalDate.of(2026, 11, 23),
        java.time.LocalDate.of(2026, 11, 24));
    assertEquals(Long.valueOf(2), r.rowsByTargetPartition.get("type=t/as_of=2026-11-23"));
    assertEquals(Long.valueOf(1), r.rowsByTargetPartition.get("type=t/as_of=2026-11-24"));
    t.refresh();
    long onDay = 0;
    try (CloseableIterable<FileScanTask> tasks = t.newScan()
        .filter(Expressions.equal("as_of", "2026-11-23")).planFiles()) {
      for (FileScanTask task : tasks) {
        onDay += task.file().recordCount();
      }
    }
    assertEquals(2, onDay);
  }

  @Test void movesRowsOfATimestampPartition() throws Exception {
    Table t = typedTable("move_ts",
        Types.NestedField.optional(3, "at", Types.TimestampType.withoutZone()));
    IcebergTableWriter.PartitionMoveReport r = moveTyped(t, "at",
        java.time.LocalDateTime.of(2026, 11, 23, 1, 2, 3),
        java.time.LocalDateTime.of(2026, 11, 23, 1, 2, 3));
    assertEquals(1, r.rowsByTargetPartition.size());
  }

  @Test void movesRowsOfADecimalPartition() throws Exception {
    Table t = typedTable("move_dec",
        Types.NestedField.optional(3, "amt", Types.DecimalType.of(10, 2)));
    IcebergTableWriter.PartitionMoveReport r = moveTyped(t, "amt",
        new java.math.BigDecimal("12.50"), new java.math.BigDecimal("12.50"),
        new java.math.BigDecimal("3.00"));
    assertEquals(2, r.rowsByTargetPartition.size());
    assertEquals(Long.valueOf(2), r.rowsByTargetPartition.get("type=t/amt=12.50"));
  }
}
