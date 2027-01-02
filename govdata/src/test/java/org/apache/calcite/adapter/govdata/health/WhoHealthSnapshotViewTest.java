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
package org.apache.calcite.adapter.govdata.health;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the {@code health.who_health_snapshot} view SQL over rows carrying the GHO sex codes:
 * sex-disaggregated indicators contribute their both-sexes row, and indicators without a sex
 * dimension contribute their only row.
 */
@Tag("unit")
class WhoHealthSnapshotViewTest {

  @SuppressWarnings("unchecked")
  private static String viewSql() throws Exception {
    LoaderOptions options = new LoaderOptions();
    options.setMaxAliasesForCollections(1000);
    try (InputStream in =
        WhoHealthSnapshotViewTest.class.getResourceAsStream("/health/health-schema.yaml")) {
      Map<String, Object> schema = new Yaml(options).load(in);
      for (Map<String, Object> view : (List<Map<String, Object>>) schema.get("views")) {
        if ("who_health_snapshot".equals(view.get("name"))) {
          return (String) view.get("sql");
        }
      }
    }
    return null;
  }

  @Test void pivotsBothSexesAndUndisaggregatedRows() throws Exception {
    String sql = viewSql();
    assertNotNull(sql, "who_health_snapshot view not found");
    Class.forName("org.duckdb.DuckDBDriver");
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
        Statement stmt = conn.createStatement()) {
      stmt.execute("CREATE TABLE who_gho_indicators (country_code VARCHAR, year INTEGER,"
          + " indicator_code VARCHAR, sex VARCHAR, value_numeric DOUBLE, is_aggregate BOOLEAN)");
      stmt.execute("INSERT INTO who_gho_indicators VALUES"
          + " ('USA', 2021, 'WHOSIS_000001', 'SEX_BTSX', 76.4, false),"
          + " ('USA', 2021, 'WHOSIS_000001', 'SEX_FMLE', 99.0, false),"
          + " ('USA', 2021, 'WHOSIS_000002', 'SEX_BTSX', 63.2, false),"
          + " ('USA', 2021, 'MDG_0000000001', 'SEX_BTSX', 5.5, false),"
          + " ('USA', 2021, 'MDG_0000000001', 'SEX_MLE', 99.0, false),"
          + " ('USA', 2021, 'UHC_INDEX_REPORTED', NULL, 87.0, false),"
          + " ('USA', 2030, 'SA_0000001520', NULL, NULL, false)");
      // A country-year carrying only other indicators yields no row.
      try (ResultSet rs = stmt.executeQuery(sql)) {
        assertTrue(rs.next());
        assertEquals(76.4, rs.getDouble("life_expectancy"));
        assertEquals(63.2, rs.getDouble("healthy_life_expectancy"));
        assertEquals(5.5, rs.getDouble("under5_mortality_rate"));
        assertEquals(87.0, rs.getDouble("uhc_service_index"));
        assertFalse(rs.next());
      }
    }
  }
}
