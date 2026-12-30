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
package org.apache.calcite.adapter.govdata.disasters;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The providers that hand a downloaded Parquet file to DuckDB refuse a Brotli one. */
@Tag("unit")
class FemaBrotliParquetTest {

  @TempDir File dir;

  private File brotli() throws Exception {
    File out = new File(dir, "b.parquet");
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
         Statement st = conn.createStatement()) {
      st.execute("COPY (SELECT 1 AS a) TO '" + out.getAbsolutePath()
          + "' (FORMAT PARQUET, CODEC 'BROTLI')");
    }
    return out;
  }

  private static void assertRefused(Executable read) {
    SQLException e = assertThrows(SQLException.class, read);
    assertTrue(e.getMessage().contains("CVE-2026-111497"), e.getMessage());
  }

  @Test void nfipClaims() throws Exception {
    File file = brotli();
    assertRefused(() -> new FemaNfipClaimsProvider().openYear(file, 2020));
  }

  @Test void nfipPolicies() throws Exception {
    File file = brotli();
    assertRefused(() -> new FemaNfipPoliciesProvider().openYear(file, 2020));
  }

  @Test void ihpRegistrations() throws Exception {
    File file = brotli();
    assertRefused(() -> new FemaIhpRegistrationsProvider().aggregate(file, (d, s, a) -> null));
  }
}
