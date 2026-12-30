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
package org.apache.calcite.adapter.file;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link ParquetCodecGuard}. */
@Tag("unit")
class ParquetCodecGuardTest {

  @TempDir
  Path dir;

  private String write(Connection conn, String name, String codec) throws SQLException {
    String path = dir.resolve(name).toString();
    try (Statement st = conn.createStatement()) {
      st.execute("COPY (SELECT range AS a FROM range(1000)) TO '" + path
          + "' (FORMAT PARQUET, CODEC '" + codec + "')");
    }
    return path;
  }

  @Test void refusesBrotli() throws Exception {
    try (Connection conn = DuckDbSpill.openInMemory()) {
      String path = write(conn, "b.parquet", "BROTLI");
      SQLException e =
          assertThrows(SQLException.class, () -> ParquetCodecGuard.rejectBrotli(conn, path));
      assertTrue(e.getMessage().contains("b.parquet"), e.getMessage());
      assertTrue(e.getMessage().contains("CVE-2026-111497"), e.getMessage());
    }
  }

  @Test void acceptsOtherCodecs() throws Exception {
    try (Connection conn = DuckDbSpill.openInMemory()) {
      for (String codec : new String[] {"SNAPPY", "ZSTD", "GZIP", "UNCOMPRESSED"}) {
        String path = write(conn, codec + ".parquet", codec);
        assertDoesNotThrow(() -> ParquetCodecGuard.rejectBrotli(conn, path), codec);
      }
    }
  }

  @Test void refusesOneBrotliFileInAGlob() throws Exception {
    try (Connection conn = DuckDbSpill.openInMemory()) {
      write(conn, "a.parquet", "SNAPPY");
      write(conn, "z.parquet", "BROTLI");
      SQLException e =
          assertThrows(SQLException.class,
              () -> ParquetCodecGuard.rejectBrotli(conn, dir + "/*.parquet"));
      assertTrue(e.getMessage().contains("z.parquet"), e.getMessage());
    }
  }

  @Test void missingFileIsAnError() throws Exception {
    try (Connection conn = DuckDbSpill.openInMemory()) {
      assertThrows(SQLException.class,
          () -> ParquetCodecGuard.rejectBrotli(conn, dir.resolve("none.parquet").toString()));
    }
  }
}
