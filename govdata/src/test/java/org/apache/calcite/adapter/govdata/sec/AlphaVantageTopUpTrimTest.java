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

import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The persisted top-up is trimmed against the bulk snapshot even when nothing is fetched. */
@Tag("integration")
class AlphaVantageTopUpTrimTest {

  @TempDir
  Path tempDir;

  @Test void testRowsTheBulkCoversAreDroppedWithoutAKey() throws Exception {
    String topup = tempDir.resolve("stock_prices__topup").toString();
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
         Statement stmt = conn.createStatement()) {
      stmt.execute("COPY (SELECT '1' AS cik, 'A.US' AS ticker, d AS date, 1.0 AS open, "
          + "1.0 AS high, 1.0 AS low, 1.0 AS \"close\", 1 AS volume, 1.0 AS adjusted_close, "
          + "2026 AS year FROM (SELECT unnest(['2026-11-20', '2026-11-24']) AS d)) TO '" + topup
          + "' (FORMAT PARQUET, PARTITION_BY (year))");
    }
    AlphaVantageDownloader downloader =
        new AlphaVantageDownloader(null, new LocalFileStorageProvider());

    assertEquals(1, downloader.topUpStockPrices(topup,
        Collections.<StooqDownloader.TickerCikPair>emptyList(), "2026-11-23"));
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
         Statement stmt = conn.createStatement();
         ResultSet rs = stmt.executeQuery(
             "SELECT min(date), count(*) FROM read_parquet('" + topup + "/**/*.parquet')")) {
      rs.next();
      assertEquals("2026-11-24", rs.getString(1));
      assertEquals(1, rs.getInt(2));
    }
    assertEquals(0, downloader.topUpStockPrices(topup,
        Collections.<StooqDownloader.TickerCikPair>emptyList(), "2026-11-30"));
  }
}
