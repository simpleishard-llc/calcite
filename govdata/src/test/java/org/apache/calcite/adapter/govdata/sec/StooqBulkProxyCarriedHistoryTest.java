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

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests which previously held stock price rows survive a bulk zip that no longer carries them. */
@Tag("unit")
class StooqBulkProxyCarriedHistoryTest {

  @TempDir
  Path tempDir;

  private static final String COLUMNS = "ticker VARCHAR, day VARCHAR, open DOUBLE, high DOUBLE, "
      + "low DOUBLE, \"close\" DOUBLE, volume BIGINT, adjusted_close DOUBLE";

  private static void create(Statement stmt) throws SQLException {
    stmt.execute("CREATE TABLE zip_rows (" + COLUMNS + ")");
    stmt.execute("CREATE TABLE prior_rows (src INTEGER, " + COLUMNS + ")");
  }

  private static void zip(Statement stmt, String ticker, String day, double close, long volume)
      throws SQLException {
    stmt.execute("INSERT INTO zip_rows VALUES ('" + ticker + "', '" + day + "', " + close + ", "
        + close + ", " + close + ", " + close + ", " + volume + ", " + close + ")");
  }

  private static void prior(Statement stmt, int src, String ticker, String day, double close,
      long volume) throws SQLException {
    stmt.execute("INSERT INTO prior_rows VALUES (" + src + ", '" + ticker + "', '" + day + "', "
        + close + ", " + close + ", " + close + ", " + close + ", " + volume + ", " + close + ")");
  }

  private static List<String> query(Statement stmt, String sql) throws SQLException {
    List<String> out = new ArrayList<>();
    try (ResultSet rs = stmt.executeQuery(sql)) {
      while (rs.next()) {
        out.add(rs.getString(1));
      }
    }
    return out;
  }

  private static List<String> carried(Statement stmt) throws SQLException {
    return query(stmt, "SELECT ticker || ' ' || day || ' ' || volume FROM carried_rows "
        + "ORDER BY ticker, day");
  }

  @Test void testDroppedTickerIsRetained() throws Exception {
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
         Statement stmt = conn.createStatement()) {
      create(stmt);
      zip(stmt, "AAA.US", "20200102", 10, 100);
      zip(stmt, "AAA.US", "20200106", 11, 110);
      prior(stmt, 0, "GONE.US", "20091231", 4, 40);
      prior(stmt, 0, "GONE.US", "20200102", 5, 50);
      prior(stmt, 0, "GONE.US", "20200106", 6, 60);
      // Later than anything the zip holds: belongs to the current-price top-up, not to history.
      prior(stmt, 0, "GONE.US", "20200107", 7, 70);

      StooqBulkProxy.buildCarriedRows(stmt, "20100101");

      assertEquals(Arrays.asList("GONE.US 20200102 50", "GONE.US 20200106 60"), carried(stmt));
    }
  }

  @Test void testZipIsAuthoritativeFromItsFirstRowOfATicker() throws Exception {
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
         Statement stmt = conn.createStatement()) {
      create(stmt);
      zip(stmt, "REUSE.US", "20200106", 99, 900);
      zip(stmt, "REUSE.US", "20200108", 98, 800);
      prior(stmt, 0, "REUSE.US", "20200102", 5, 50);
      prior(stmt, 0, "REUSE.US", "20200106", 1, 10);
      // Inside the published series and absent from it: withdrawn by the source.
      prior(stmt, 0, "REUSE.US", "20200107", 2, 20);

      StooqBulkProxy.buildCarriedRows(stmt, "20100101");

      assertEquals(Collections.singletonList("REUSE.US 20200102 50"), carried(stmt));
    }
  }

  @Test void testTableRowsArePreferredOverRestoreRows() throws Exception {
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
         Statement stmt = conn.createStatement()) {
      create(stmt);
      zip(stmt, "AAA.US", "20200131", 10, 100);
      prior(stmt, 1, "GONE.US", "20200102", 5, 51);
      prior(stmt, 0, "GONE.US", "20200102", 5, 50);
      prior(stmt, 1, "GONE.US", "20200103", 5, 52);

      StooqBulkProxy.buildCarriedRows(stmt, "20100101");

      assertEquals(Arrays.asList("GONE.US 20200102 50", "GONE.US 20200103 52"), carried(stmt));
    }
  }

  @Test void testRenamedSeriesIsNotRetainedUnderTheOldSymbol() throws Exception {
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
         Statement stmt = conn.createStatement()) {
      create(stmt);
      for (int i = 10; i < 16; i++) {
        prior(stmt, 0, "OLD.US", "202001" + i, i, i * 7L);
        zip(stmt, "NEW.US", "202001" + i, i, i * 7L);
      }
      // A day the republished series revised: the whole old symbol still goes.
      prior(stmt, 0, "OLD.US", "20200109", 3, 33);
      // Coinciding with another symbol on too few days is not a rename.
      for (int i = 10; i < 20; i++) {
        prior(stmt, 0, "GONE.US", "202001" + i, 500 + i, i);
      }
      for (int i = 10; i < 15; i++) {
        zip(stmt, "OTHER.US", "202001" + i, 500 + i, i);
      }
      zip(stmt, "AAA.US", "20200131", 10, 100);

      StooqBulkProxy.buildCarriedRows(stmt, "20100101");

      assertEquals(Collections.singletonList("GONE.US"),
          query(stmt, "SELECT DISTINCT ticker FROM carried_rows"));
      assertEquals(Collections.singletonList("OLD.US>NEW.US 6/7"),
          query(stmt, "SELECT ticker || '>' || new_ticker || ' ' || matched_days || '/' "
              + "|| traded_days FROM renamed_tickers"));
    }
  }

  @Test void testRestoreInputIsMeasuredFromItsParquetFiles() throws Exception {
    StooqBulkProxy proxy = new StooqBulkProxy(tempDir.resolve("d_us_txt.zip").toString(),
        tempDir.resolve("cache").toString(), new LocalFileStorageProvider());
    Path restore = tempDir.resolve("stock_prices__restore");
    assertEquals(0L, proxy.parquetBytes(restore.toString()));

    Files.createDirectories(restore);
    Files.write(restore.resolve("a.parquet"), new byte[7]);
    Files.write(restore.resolve("notes.txt"), new byte[3]);

    assertEquals(7L, proxy.parquetBytes(restore.toString()));
  }
}
