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

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The httpfs retry settings reach the connections queries run on. */
@Tag("unit")
class DuckDBHttpSettingsTest {

  private static Connection open(String url) throws SQLException {
    Connection conn = DriverManager.getConnection(url);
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

  @Test void aLaterConnectionSeesTheSettings() throws SQLException {
    String url = "jdbc:duckdb::memory:" + UUID.randomUUID().toString().replace("-", "");
    try (Connection setup = open(url)) {
      DuckDBJdbcSchemaFactory.applyHttpSettings(setup);
      try (Connection later = open(url)) {
        assertEquals("6", query(later, "SELECT current_setting('http_retries')"));
        assertEquals("500", query(later, "SELECT current_setting('http_retry_wait_ms')"));
        assertEquals("60", query(later, "SELECT current_setting('http_timeout')"));
      }
    }
  }

  @Test @Timeout(60) void aReadOutlastsARefusedConnection() throws Exception {
    String url = "jdbc:duckdb::memory:" + UUID.randomUUID().toString().replace("-", "");
    final int port;
    try (ServerSocket probe = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
      port = probe.getLocalPort();
    }
    final HttpServer[] server = new HttpServer[1];
    final byte[] body = "ok".getBytes(StandardCharsets.UTF_8);
    // Nothing listens on the port for the first two seconds of the read.
    Thread late = new Thread(() -> {
      try {
        Thread.sleep(2000);
        server[0] = HttpServer.create(
            new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        server[0].createContext("/", exchange -> {
          boolean head = "HEAD".equals(exchange.getRequestMethod());
          exchange.getResponseHeaders().add("Content-Length", String.valueOf(body.length));
          exchange.sendResponseHeaders(200, head ? -1 : body.length);
          if (!head) {
            exchange.getResponseBody().write(body);
          }
          exchange.close();
        });
        server[0].start();
      } catch (IOException | InterruptedException e) {
        throw new IllegalStateException(e);
      }
    });
    try (Connection setup = open(url)) {
      DuckDBJdbcSchemaFactory.applyHttpSettings(setup);
      try (Connection later = open(url)) {
        String object = "http://" + InetAddress.getLoopbackAddress().getHostAddress() + ":"
            + port + "/object";
        late.start();
        assertEquals("ok", query(later, "SELECT content FROM read_text('" + object + "')"));
      }
    } finally {
      late.join();
      if (server[0] != null) {
        server[0].stop(0);
      }
    }
  }
}
