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

import org.apache.calcite.adapter.file.partition.IncrementalTracker;
import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import org.apache.iceberg.Snapshot;
import org.apache.iceberg.Table;
import org.apache.iceberg.data.IcebergGenerics;
import org.apache.iceberg.data.Record;
import org.apache.iceberg.io.CloseableIterable;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for file-passthrough materialization: snapshot maintenance and top-up staging. */
@Tag("integration")
class IcebergMaterializerPassthroughTest {

  @TempDir
  Path tempDir;

  private IcebergMaterializer materializer(StorageProvider storage) {
    IcebergCatalogManager.clearCache();
    return new IcebergMaterializer(
        tempDir.resolve("warehouse").toString(), storage, IncrementalTracker.NOOP);
  }

  private IcebergMaterializer.MaterializationConfig config() {
    return IcebergMaterializer.MaterializationConfig.builder()
        .sourcePattern(tempDir.resolve("prices") + "/year=*/*.parquet")
        .sourceTableName("prices")
        .targetTableId("prices")
        .partitionColumns(Collections.singletonList(
            new org.apache.calcite.adapter.file.partition.PartitionedTableConfig.ColumnDefinition(
                "year", "INTEGER")))
        .tableColumns(
            Arrays.asList(new IcebergCatalogManager.ColumnDef("ticker", "VARCHAR"),
                new IcebergCatalogManager.ColumnDef("year", "INTEGER")))
        .filePassthrough(true)
        .runMaintenance(true)
        .snapshotRetentionDays(7)
        .build();
  }

  private void stage() throws Exception {
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
         Statement stmt = conn.createStatement()) {
      stmt.execute("COPY (SELECT 'A' AS ticker, 2025 AS year) TO '"
          + tempDir.resolve("prices__staging")
          + "' (FORMAT PARQUET, PARTITION_BY (year), OVERWRITE_OR_IGNORE)");
    }
  }

  private void writeTopUp(String... tickers) throws Exception {
    Path topup = tempDir.resolve("prices__topup");
    if (Files.isDirectory(topup)) {
      for (Path old : parquetUnder(topup)) {
        Files.delete(old);
      }
    }
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
         Statement stmt = conn.createStatement()) {
      stmt.execute("COPY (SELECT unnest(['" + String.join("','", tickers)
          + "']) AS ticker, 2025 AS year) TO '" + topup
          + "' (FORMAT PARQUET, PARTITION_BY (year), OVERWRITE_OR_IGNORE)");
    }
  }

  private List<String> tickers(StorageProvider storage) throws IOException {
    Table table = IcebergCatalogManager.loadTable(
        IcebergCatalogManager.hadoopCatalogConfig(
            tempDir.resolve("warehouse").toString(), storage), "prices");
    List<String> result = new ArrayList<>();
    try (CloseableIterable<Record> records = IcebergGenerics.read(table).build()) {
      for (Record record : records) {
        result.add(String.valueOf(record.getField("ticker")));
      }
    }
    Collections.sort(result);
    return result;
  }

  @Test void testTopUpOnlyPassKeepsBulkRowsAndReplacesEarlierTopUp() throws Exception {
    StorageProvider storage = new LocalFileStorageProvider();
    stage();
    writeTopUp("T1");
    materializer(storage).materialize(config());
    assertEquals(Arrays.asList("A", "T1"), tickers(storage));
    assertEquals(1, parquetUnder(tempDir.resolve("prices__topup")).size());

    writeTopUp("T1", "T2");
    materializer(storage).materialize(config());
    materializer(storage).materialize(config());
    assertEquals(Arrays.asList("A", "T1", "T2"), tickers(storage));
  }

  @Test void testBulkCommitCarriesThePersistedTopUp() throws Exception {
    StorageProvider storage = new LocalFileStorageProvider();
    writeTopUp("T1");
    materializer(storage).materialize(config());
    assertEquals(Collections.singletonList("T1"), tickers(storage));

    stage();
    materializer(storage).materialize(config());
    assertEquals(Arrays.asList("A", "T1"), tickers(storage));
  }

  @Test void testCompactionLeavesTopUpFilesUnmerged() throws Exception {
    StorageProvider storage = new LocalFileStorageProvider();
    stage();
    writeTopUp("T1");
    materializer(storage).materialize(config());
    Table table = IcebergCatalogManager.loadTable(
        IcebergCatalogManager.hadoopCatalogConfig(
            tempDir.resolve("warehouse").toString(), storage), "prices");

    assertEquals(0,
        new IcebergTableWriter(table, storage).compactSmallFiles(1L << 27, 2, 1L << 26));
  }

  /** Moves every timestamp in the table's metadata back, so its history is past retention. */
  private void ageHistory(int days) throws IOException {
    long shift = TimeUnit.DAYS.toMillis(days);
    Path metadata = tempDir.resolve("warehouse").resolve("prices").resolve("metadata");
    List<Path> versions;
    try (Stream<Path> files = Files.list(metadata)) {
      versions = files.filter(p -> p.toString().endsWith(".metadata.json"))
          .collect(Collectors.toList());
    }
    Pattern timestamp = Pattern.compile("(\"(?:timestamp-ms|last-updated-ms)\"\\s*:\\s*)(\\d+)");
    for (Path version : versions) {
      Matcher m = timestamp.matcher(
          new String(Files.readAllBytes(version), StandardCharsets.UTF_8));
      StringBuffer aged = new StringBuffer();
      while (m.find()) {
        m.appendReplacement(aged, m.group(1) + (Long.parseLong(m.group(2)) - shift));
      }
      m.appendTail(aged);
      Files.write(version, aged.toString().getBytes(StandardCharsets.UTF_8));
      Files.deleteIfExists(version.resolveSibling("." + version.getFileName() + ".crc"));
    }
  }

  private static List<Path> parquetUnder(Path dir) throws IOException {
    try (Stream<Path> walk = Files.walk(dir)) {
      return walk.filter(p -> p.toString().endsWith(".parquet")).collect(Collectors.toList());
    }
  }

  @Test void testReplacedFilesAreReclaimed() throws Exception {
    StorageProvider storage = new LocalFileStorageProvider();
    for (int run = 0; run < 2; run++) {
      stage();
      materializer(storage).materialize(config());
    }
    ageHistory(30);
    stage();
    materializer(storage).materialize(config());

    Table table = IcebergCatalogManager.loadTable(
        IcebergCatalogManager.hadoopCatalogConfig(
            tempDir.resolve("warehouse").toString(), storage), "prices");
    List<Snapshot> snapshots = new ArrayList<>();
    table.snapshots().forEach(snapshots::add);
    assertEquals(1, snapshots.size());
    // The current file and the one the retained current snapshot replaced; the first is reclaimed
    assertEquals(2, parquetUnder(tempDir.resolve("warehouse").resolve("prices")).size());
  }

  @Test void testTopUpFailurePropagatesAndLeavesBulkStaged() throws Exception {
    StorageProvider storage = new LocalFileStorageProvider() {
      @Override public boolean isDirectory(String path) {
        if (path.endsWith("__topup")) {
          throw new IllegalStateException("LIST failed");
        }
        return super.isDirectory(path);
      }
    };
    stage();

    assertThrows(IllegalStateException.class, () -> materializer(storage).materialize(config()));
    assertEquals(1, parquetUnder(tempDir.resolve("prices__staging")).size());
  }
}
