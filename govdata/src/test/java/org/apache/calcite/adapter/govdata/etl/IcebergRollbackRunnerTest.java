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
package org.apache.calcite.adapter.govdata.etl;

import org.apache.calcite.adapter.file.iceberg.IcebergCatalogManager;
import org.apache.calcite.adapter.file.iceberg.IcebergTableWriter;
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

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A table whose latest overwrite dropped rows is rolled back to a named earlier snapshot. */
@Tag("unit")
public class IcebergRollbackRunnerTest {

  private static final Schema SCHEMA = new Schema(
      Types.NestedField.optional(1, "id", Types.IntegerType.get()),
      Types.NestedField.optional(2, "type", Types.StringType.get()));

  @TempDir
  Path tempDir;

  private Table table;
  private long fullSnapshot;
  private long shrunkSnapshot;

  @BeforeEach void setUp() throws Exception {
    Map<String, Object> catalogConfig = new HashMap<>();
    catalogConfig.put("catalog", "hadoop");
    catalogConfig.put("warehouse", tempDir.toString());
    PartitionSpec spec = PartitionSpec.builderFor(SCHEMA).identity("type").build();
    table = IcebergCatalogManager.createTable(catalogConfig, "events", SCHEMA, spec);
    IcebergTableWriter writer = new IcebergTableWriter(table, new LocalFileStorageProvider());

    writer.replacePartitionsDataFiles(java.util.Collections.singletonList(file(writer, 100)));
    fullSnapshot = table.currentSnapshot().snapshotId();
    writer.replacePartitionsDataFiles(java.util.Collections.singletonList(file(writer, 7)));
    shrunkSnapshot = table.currentSnapshot().snapshotId();
  }

  @AfterEach void tearDown() {
    IcebergCatalogManager.clearCache();
  }

  private DataFile file(IcebergTableWriter writer, int rowCount) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<>();
    for (int i = 0; i < rowCount; i++) {
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("id", i);
      row.put("type", "a");
      rows.add(row);
    }
    Map<String, String> partition = new HashMap<>();
    partition.put("type", "a");
    return writer.writeRecords(rows, partition);
  }

  private int run(String... extra) throws Exception {
    List<String> args = new ArrayList<>();
    args.add("--warehouse");
    args.add(tempDir.toString());
    args.add("--table");
    args.add("events");
    java.util.Collections.addAll(args, extra);
    return new IcebergRollbackRunner().run(
        IcebergRollbackRunner.Config.fromArgs(args.toArray(new String[0])));
  }

  private long liveRows() throws IOException {
    table.refresh();
    long rows = 0;
    try (CloseableIterable<FileScanTask> tasks = table.newScan().planFiles()) {
      for (FileScanTask task : tasks) {
        rows += task.file().recordCount();
      }
    }
    return rows;
  }

  @Test void basenameHandlesBothSeparators() {
    assertEquals("f.parquet", IcebergRollbackRunner.basename("s3a://b/t/data/f.parquet"));
    assertEquals("f.parquet", IcebergRollbackRunner.basename("C:\\t\\data\\f.parquet"));
  }

  @Test void dryRunCommitsNothing() throws Exception {
    assertEquals(0, run("--to-snapshot", String.valueOf(fullSnapshot),
        "--tag", "keep", "--tag-days", "30", "--dry-run"));
    assertEquals(7, liveRows());
    assertEquals(shrunkSnapshot, table.currentSnapshot().snapshotId());
    assertEquals(false, table.refs().containsKey("keep"));
  }

  @Test void withoutATargetAFullyPresentCurrentSnapshotStays() throws Exception {
    assertEquals(0, run());
    assertEquals(7, liveRows());
  }

  @Test void rollsBackToTheNamedSnapshot() throws Exception {
    assertEquals(0, run("--to-snapshot", String.valueOf(fullSnapshot)));
    assertEquals(100, liveRows());
    assertEquals(fullSnapshot, table.currentSnapshot().snapshotId());
    // Repeating it is a no-op.
    assertEquals(0, run("--to-snapshot", String.valueOf(fullSnapshot)));
    assertEquals(100, liveRows());
  }

  @Test void taggedSnapshotSurvivesExpiryAfterALaterOverwrite() throws Exception {
    assertEquals(0, run("--to-snapshot", String.valueOf(fullSnapshot),
        "--tag", "keep", "--tag-days", "30"));
    table.refresh();
    IcebergTableWriter writer = new IcebergTableWriter(table, new LocalFileStorageProvider());
    writer.replacePartitionsDataFiles(java.util.Collections.singletonList(file(writer, 3)));
    Thread.sleep(5);
    writer.runMaintenance(0);
    table.refresh();
    assertEquals(3, liveRows());
    assertEquals(0, run("--to-snapshot", String.valueOf(fullSnapshot)));
    assertEquals(100, liveRows());
  }

  @Test void refusesAnUnknownSnapshot() {
    assertThrows(IllegalArgumentException.class, () -> run("--to-snapshot", "12345"));
  }

  @Test void tagNeedsATargetAndALifetime() {
    assertThrows(IllegalArgumentException.class,
        () -> run("--tag", "keep", "--tag-days", "30"));
    assertThrows(IllegalArgumentException.class,
        () -> run("--to-snapshot", String.valueOf(fullSnapshot), "--tag", "keep"));
  }
}
