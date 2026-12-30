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

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Refuses Brotli-compressed Parquet from outside sources before DuckDB decodes it.
 *
 * <p>The Brotli decoder bundled in DuckDB before 2.0.1 writes out of bounds on a crafted stream
 * (CVE-2026-111497), and no 1.5 release carries the fix. Every column chunk's codec is recorded
 * in the file footer, which is not itself Brotli-compressed, so {@code parquet_metadata} reads it
 * without running the decoder.
 */
public final class ParquetCodecGuard {

  private static final String BROTLI_FILE_SQL =
      "SELECT file_name FROM parquet_metadata(?) WHERE upper(compression) LIKE 'BROTLI%' LIMIT 1";

  private ParquetCodecGuard() {
  }

  /**
   * Throws if any column chunk of the Parquet file(s) at {@code path} is Brotli-compressed.
   *
   * @param conn DuckDB connection that will read the file
   * @param path path or glob, as given to {@code read_parquet}
   */
  public static void rejectBrotli(Connection conn, String path) throws SQLException {
    try (PreparedStatement ps = conn.prepareStatement(BROTLI_FILE_SQL)) {
      ps.setString(1, path);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          throw new SQLException("Refusing to read Brotli-compressed Parquet file "
              + rs.getString(1) + ": the Brotli decoder in this DuckDB version is vulnerable to "
              + "CVE-2026-111497");
        }
      }
    }
  }
}
