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
package org.apache.calcite.adapter.askamerica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

class DatasetMaterializerTest {
  private static final String DEFINITION =
      "SELECT 2020 AS yr, 'it''s' AS name, 1.5 AS ratio, CAST(7.25 AS DECIMAL(9,2)) AS amt, "
          + "CAST(NULL AS INTEGER) AS gap, DATE '2020-03-04' AS d "
          + "UNION ALL SELECT 2021, NULL, NULL, NULL, NULL, NULL";

  @Test void roundTripsRowsThroughValues() throws Exception {
    try (Connection c = DriverManager.getConnection("jdbc:duckdb:");
         Statement s = c.createStatement()) {
      String select;
      try (ResultSet rs = s.executeQuery(DEFINITION)) {
        select = DatasetMaterializer.toValuesSelect("panel", rs, 10);
      }
      try (ResultSet rs = s.executeQuery(
          "SELECT count(*), sum(yr), count(name), count(gap), max(name), max(amt) FROM ("
              + select + ")")) {
        assertTrue(rs.next());
        assertEquals(2, rs.getInt(1));
        assertEquals(4041, rs.getInt(2));
        assertEquals(1, rs.getInt(3));
        assertEquals(0, rs.getInt(4));
        assertEquals("it's", rs.getString(5));
        assertEquals(0, new java.math.BigDecimal("7.25").compareTo(rs.getBigDecimal(6)));
      }
    }
  }

  @Test void emptyResultKeepsColumns() throws Exception {
    try (Connection c = DriverManager.getConnection("jdbc:duckdb:");
         Statement s = c.createStatement()) {
      String select;
      try (ResultSet rs = s.executeQuery("SELECT 1 AS a, 'x' AS b WHERE 1 = 0")) {
        select = DatasetMaterializer.toValuesSelect("panel", rs, 10);
      }
      try (ResultSet rs = s.executeQuery("SELECT a, b FROM (" + select + ")")) {
        assertEquals(2, rs.getMetaData().getColumnCount());
        assertEquals(false, rs.next());
      }
    }
  }

  @Test void overCapNamesTheDataset() throws Exception {
    try (Connection c = DriverManager.getConnection("jdbc:duckdb:");
         Statement s = c.createStatement();
         ResultSet rs = s.executeQuery("SELECT * FROM range(5) t(i)")) {
      IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
          () -> DatasetMaterializer.toValuesSelect("district_panel", rs, 4));
      assertTrue(e.getMessage().contains("'district_panel'"), e.getMessage());
    }
  }

  @Test void failedMaterializationLeavesNothingRegistered() {
    DatasetRegistry r = new DatasetRegistry();
    assertThrows(IllegalStateException.class, () -> r.define("panel", "SELECT 1 AS a",
        (name, sql) -> {
          throw new java.io.IOException("boom");
        }));
    assertTrue(r.names().isEmpty());
  }

  @Test void materializedBodyIsWhatExpandEmits() {
    DatasetRegistry r = new DatasetRegistry();
    r.define("panel", "SELECT 1 AS a", (name, sql) -> "SELECT 9 AS a");
    assertEquals("WITH panel AS (SELECT 9 AS a) SELECT * FROM panel",
        r.expand("SELECT * FROM panel"));
  }

  /** A DOUBLE column mixing ordinary and exponent-range values must run on Calcite, the
   *  engine that executes the expanded dataset CTE. */
  @Test void doubleColumnMixingExponentAndPlainValuesRunsOnCalcite() throws Exception {
    String select;
    try (Connection c = DriverManager.getConnection("jdbc:duckdb:");
         Statement s = c.createStatement();
         ResultSet rs = s.executeQuery("SELECT CAST(i * 1e-9 AS DOUBLE) AS tiny, "
             + "CAST(i * 1e12 AS DOUBLE) AS huge, CAST(i * 1.5 AS DOUBLE) AS plain "
             + "FROM range(5) t(i)")) {
      select = DatasetMaterializer.toValuesSelect("panel", rs, 10);
    }
    DatasetRegistry r = new DatasetRegistry();
    r.define("panel", "SELECT 1 AS a", (n, q) -> select);
    try (Connection c = DriverManager.getConnection("jdbc:calcite:", new java.util.Properties());
         Statement s = c.createStatement();
         ResultSet rs = s.executeQuery(
             r.expand("SELECT count(*), sum(\"tiny\"), sum(\"huge\"), sum(\"plain\") "
                 + "FROM panel"))) {
      assertTrue(rs.next());
      assertEquals(5, rs.getInt(1));
      assertEquals(1.0E-8, rs.getDouble(2), 1e-15);
      assertEquals(1.0E13, rs.getDouble(3), 1.0);
      assertEquals(15.0, rs.getDouble(4), 1e-9);
    }
  }
}
