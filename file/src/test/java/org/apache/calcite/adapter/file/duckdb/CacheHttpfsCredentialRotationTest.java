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

import org.apache.calcite.adapter.file.FileSchemaFactory;
import org.apache.calcite.adapter.file.storage.RotatingS3Credentials;
import org.apache.calcite.adapter.jdbc.JdbcSchema;
import org.apache.calcite.jdbc.CalciteConnection;
import org.apache.calcite.schema.SchemaPlus;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A replaced S3 secret must apply to files the process has already read, and a file rewritten in
 * place must be read at its new length, with {@code cache_httpfs} loaded as the DuckDB engine
 * configures it. Runs against a local server that accepts only the current session token, as an
 * object store does once the previous set expires.
 */
@Tag("integration")
@DisabledOnOs(OS.WINDOWS)
public class CacheHttpfsCredentialRotationTest {

  private static final String QUERY =
      "SELECT content FROM read_text('s3://bucket/table/metadata/version-hint.text')";

  @TempDir File tempDir;

  private HttpServer server;
  private volatile String validToken = "first";
  private volatile String content = "7";

  @BeforeEach
  public void setUp() throws IOException {
    System.setProperty("duckdb.cache_httpfs.directory",
        new File(tempDir, "httpfs_cache").getAbsolutePath());
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", this::serve);
    server.start();
  }

  @AfterEach
  public void tearDown() {
    server.stop(0);
    System.clearProperty("duckdb.cache_httpfs.directory");
  }

  @Test public void rotatedSecretAppliesToAFileAlreadyRead() throws Exception {
    try (Connection calcite = createDuckDBConnection(null)) {
      JdbcSchema schema = duckDbSchema(calcite);

      createSecret(schema, "first");
      assertEquals("7", read(schema));

      validToken = "second";
      createSecret(schema, "second");
      assertEquals("7", read(schema), "the read after rotation must sign with the new token");

      content = "10";
      assertEquals("10", read(schema), "a rewritten file must be read at its new length");
    }
  }

  /**
   * The path a long-running server takes: the engine creates the secret from the schema's
   * storage config, and {@link RotatingS3Credentials#rotate} must reach a query connection that
   * was already open, for a file read on a connection since closed, when the old set stops being
   * accepted.
   */
  @Test public void rotationReachesAnOpenQueryConnection() throws Exception {
    String firstKey = "first-" + UUID.randomUUID();
    Map<String, Object> storageConfig = new LinkedHashMap<>();
    storageConfig.put("accessKeyId", firstKey);
    storageConfig.put("secretAccessKey", "secret-first");
    storageConfig.put("sessionToken", "first");
    storageConfig.put("region", "auto");
    storageConfig.put("endpoint", "http://127.0.0.1:" + server.getAddress().getPort());

    try (Connection calcite = createDuckDBConnection(storageConfig)) {
      JdbcSchema schema = duckDbSchema(calcite);
      try (Connection query = schema.getDataSource().getConnection()) {
        try {
          // As a pushed-down query does: read, then close the connection.
          assertEquals("7", read(schema));

          assertTrue(
              RotatingS3Credentials.rotate(firstKey, "second-" + UUID.randomUUID(),
                  "secret-second", "second"));
          validToken = "second";

          assertEquals("7", read(query), "the open connection must sign with the new token");
          assertEquals("7", read(schema), "a new connection must sign with the new token");
        } finally {
          // The engine's secret is PERSISTENT; leave none pointing at this test's server.
          try (Statement stmt = query.createStatement()) {
            stmt.execute("DROP PERSISTENT SECRET IF EXISTS duckdb_s3_secret");
          }
        }
      }
    }
  }

  private static JdbcSchema duckDbSchema(Connection calcite) throws SQLException {
    return calcite.unwrap(CalciteConnection.class).getRootSchema()
        .subSchemas().get("files").unwrap(JdbcSchema.class);
  }

  private void createSecret(JdbcSchema schema, String token) throws SQLException {
    try (Connection conn = schema.getDataSource().getConnection();
         Statement stmt = conn.createStatement()) {
      stmt.execute("CREATE OR REPLACE SECRET rotation_test (TYPE s3, PROVIDER config, "
          + "KEY_ID 'key', SECRET 'secret-" + token + "', SESSION_TOKEN '" + token + "', "
          + "REGION 'auto', ENDPOINT '127.0.0.1:" + server.getAddress().getPort() + "', "
          + "URL_STYLE 'path', USE_SSL false, SCOPE 's3://bucket')");
    }
  }

  /** Each read uses its own query connection, as pushed-down queries do. */
  private static String read(JdbcSchema schema) throws SQLException {
    try (Connection conn = schema.getDataSource().getConnection()) {
      return read(conn);
    }
  }

  private static String read(Connection conn) throws SQLException {
    try (Statement stmt = conn.createStatement();
         ResultSet rs = stmt.executeQuery(QUERY)) {
      rs.next();
      return rs.getString(1);
    }
  }

  private void serve(HttpExchange exchange) throws IOException {
    try {
      if (!validToken.equals(exchange.getRequestHeaders().getFirst("x-amz-security-token"))) {
        exchange.sendResponseHeaders(403, -1);
        return;
      }
      byte[] body = content.getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().set("ETag", "\"" + content + "\"");
      exchange.getResponseHeaders().set("Accept-Ranges", "bytes");
      exchange.getResponseHeaders().set("Last-Modified", "Mon, 01 Jan 2024 00:00:00 GMT");
      if ("HEAD".equals(exchange.getRequestMethod())) {
        exchange.getResponseHeaders().set("Content-Length", Integer.toString(body.length));
        exchange.sendResponseHeaders(200, -1);
        return;
      }
      int from = 0;
      int to = body.length - 1;
      int status = 200;
      String range = exchange.getRequestHeaders().getFirst("Range");
      if (range != null) {
        String[] bounds = range.substring("bytes=".length()).split("-");
        from = Integer.parseInt(bounds[0]);
        to = Math.min(to, Integer.parseInt(bounds[1]));
        status = 206;
        exchange.getResponseHeaders().set("Content-Range",
            "bytes " + from + "-" + to + "/" + body.length);
      }
      exchange.sendResponseHeaders(status, to - from + 1);
      try (OutputStream out = exchange.getResponseBody()) {
        out.write(body, from, to - from + 1);
      }
    } finally {
      exchange.close();
    }
  }

  private Connection createDuckDBConnection(Map<String, Object> storageConfig) throws Exception {
    Files.write(new File(tempDir, "items.csv").toPath(),
        Collections.singletonList("id,name\n1,apple"), StandardCharsets.UTF_8);

    Map<String, Object> operand = new LinkedHashMap<>();
    operand.put("directory", tempDir.toString());
    operand.put("baseDirectory", tempDir.toString());
    operand.put("executionEngine", "duckdb");
    operand.put("ephemeralCache", true);
    if (storageConfig != null) {
      operand.put("storageConfig", storageConfig);
    }

    Properties info = new Properties();
    info.put("lex", "ORACLE");
    info.put("unquotedCasing", "TO_LOWER");

    Connection conn = DriverManager.getConnection("jdbc:calcite:", info);
    SchemaPlus rootSchema = conn.unwrap(CalciteConnection.class).getRootSchema();
    rootSchema.add("files", FileSchemaFactory.INSTANCE.create(rootSchema, "files", operand));
    return conn;
  }
}
