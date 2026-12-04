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
package org.apache.calcite.adapter.govdata.sec;

import org.apache.calcite.adapter.file.iceberg.IcebergCatalogManager;
import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import org.apache.iceberg.DataFiles;
import org.apache.iceberg.PartitionSpec;
import org.apache.iceberg.Table;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the check that stock_prices already holds data, which gates the bulk ingest. */
@Tag("unit")
class StooqBulkProxyHasDataTest {

  @TempDir
  Path tempDir;

  /** A store that cannot list the table: the check must not depend on listing data files. */
  private static final class UnlistableProvider extends LocalFileStorageProvider {
    @Override public List<StorageProvider.FileEntry> listFiles(String path, boolean recursive)
        throws IOException {
      throw new IOException("S3 LIST failed for " + path);
    }
  }

  private StooqBulkProxy proxy() {
    IcebergCatalogManager.clearCache();
    return new StooqBulkProxy(tempDir.resolve("d_us_txt.zip").toString(),
        tempDir.resolve("cache").toString(), new UnlistableProvider());
  }

  private String tableDir() {
    return tempDir.resolve("sec").resolve("stock_prices").toString();
  }

  private Table createTable() {
    return IcebergCatalogManager.createTableFromColumns(
        IcebergCatalogManager.hadoopCatalogConfig(tempDir.resolve("sec").toString(), null),
        "stock_prices",
        Collections.singletonList(new IcebergCatalogManager.ColumnDef("ticker", "VARCHAR")),
        Collections.<String>emptyList());
  }

  @Test void testAbsentTableHasNoData() throws Exception {
    assertFalse(proxy().stockPricesHasData(tableDir()));
  }

  @Test void testTableWithoutDataFilesHasNoData() throws Exception {
    createTable();
    assertFalse(proxy().stockPricesHasData(tableDir()));
  }

  @Test void testCommittedDataFileIsSeenWithoutListing() throws Exception {
    Table table = createTable();
    table.newAppend()
        .appendFile(DataFiles.builder(PartitionSpec.unpartitioned())
            .withPath(tableDir() + "/data/a.parquet")
            .withFileSizeInBytes(1)
            .withRecordCount(1)
            .build())
        .commit();
    assertTrue(proxy().stockPricesHasData(tableDir()));
  }

  @Test void testUnreadableTableMetadataIsThrown() throws Exception {
    createTable();
    Files.write(tempDir.resolve("sec/stock_prices/metadata/version-hint.text"),
        "1".getBytes(StandardCharsets.UTF_8));
    try (java.util.stream.Stream<Path> files =
        Files.list(tempDir.resolve("sec/stock_prices/metadata"))) {
      for (Path p : files.filter(f -> f.toString().endsWith(".metadata.json"))
          .collect(java.util.stream.Collectors.toList())) {
        Files.write(p, "not json".getBytes(StandardCharsets.UTF_8));
        Files.deleteIfExists(p.resolveSibling("." + p.getFileName() + ".crc"));
      }
    }
    StooqBulkProxy proxy = proxy();
    assertThrows(RuntimeException.class, () -> proxy.stockPricesHasData(tableDir()));
  }
}
