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
package org.apache.calcite.adapter.file.duckdb;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The value handed to DuckDB's {@code http_timeout} is a number of seconds. */
@Tag("unit")
class DuckDBHttpTimeoutTest {

  private static Connection open() throws SQLException {
    Connection conn = DriverManager.getConnection("jdbc:duckdb:");
    try (Statement stmt = conn.createStatement()) {
      stmt.execute("INSTALL httpfs");
      stmt.execute("LOAD httpfs");
    }
    return conn;
  }

  private static String query(Connection conn, String sql) throws SQLException {
    try (Statement stmt = conn.createStatement();
         ResultSet rs = stmt.executeQuery(sql)) {
      assertTrue(rs.next());
      return rs.getString(1);
    }
  }

  @Test void defaultReadsBackAsSeconds() throws SQLException {
    try (Connection conn = open(); Statement stmt = conn.createStatement()) {
      DuckDBHttpTimeout.apply(stmt);
      assertEquals("60", query(conn, "SELECT current_setting('http_timeout')"));
      String description =
          query(conn, "SELECT description FROM duckdb_settings() WHERE name = 'http_timeout'");
      assertTrue(description.contains("in seconds"), description);
    }
  }

  @Test @Timeout(60) void aSilentServerIsGivenUpAfterThatManySeconds() throws Exception {
    // Accepts the connection into its backlog and never answers.
    try (ServerSocket silent = new ServerSocket(0, 10, InetAddress.getLoopbackAddress());
         Connection conn = open();
         Statement stmt = conn.createStatement()) {
      DuckDBHttpTimeout.apply(stmt, 2);
      stmt.execute("SET http_retries = 0");
      String url = "http://" + silent.getInetAddress().getHostAddress() + ":"
          + silent.getLocalPort() + "/object";
      long start = System.nanoTime();
      assertThrows(SQLException.class,
          () -> query(conn, "SELECT content FROM read_text('" + url + "')"));
      long seconds = (System.nanoTime() - start) / 1_000_000_000L;
      assertTrue(seconds >= 1 && seconds < 30, "waited " + seconds + "s");
    }
  }
}
