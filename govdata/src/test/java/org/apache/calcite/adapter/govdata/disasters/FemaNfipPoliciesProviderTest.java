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
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tests the per-year row mapping of {@link FemaNfipPoliciesProvider}. */
@Tag("unit")
class FemaNfipPoliciesProviderTest {

  @TempDir File dir;

  private File parquet(String... rows) throws Exception {
    File out = new File(dir, "policies.parquet");
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
         Statement st = conn.createStatement()) {
      st.execute("CREATE TABLE p (id BIGINT, censusGeoid VARCHAR, propertyState VARCHAR, "
          + "policyEffectiveDate DATE, policyTerminationDate DATE, ratedFloodZone VARCHAR, "
          + "occupancyType SMALLINT, policyCount SMALLINT, policyCost INTEGER, "
          + "totalInsurancePremiumOfThePolicy INTEGER, totalBuildingInsuranceCoverage INTEGER, "
          + "totalContentsInsuranceCoverage INTEGER, federalPolicyFee SMALLINT, "
          + "reportedZipCode VARCHAR, latitude DECIMAL(9,1), longitude DECIMAL(9,1))");
      for (String row : rows) {
        st.execute("INSERT INTO p VALUES (" + row + ")");
      }
      st.execute("COPY p TO '" + out.getAbsolutePath() + "' (FORMAT PARQUET)");
    }
    return out;
  }

  private static String row(int id, String geoid, String effective, String zip) {
    return id + ", " + geoid + ", 'AL', DATE '" + effective + "', DATE '2030-01-01', 'AE', "
        + "11, 3, 723, 552, 250000, 100000, 40, " + zip + ", 30.5, -87.9";
  }

  private static Map<Object, Map<String, Object>> byId(File file, int year) throws Exception {
    Map<Object, Map<String, Object>> rows = new HashMap<Object, Map<String, Object>>();
    try (AbstractOpenFemaBulkProvider.YearRows it =
             new FemaNfipPoliciesProvider().openYear(file, year)) {
      while (it.hasNext()) {
        Map<String, Object> r = it.next();
        rows.put(r.get("id"), r);
      }
      assertFalse(it.hasNext());
    }
    return rows;
  }

  @Test void selectsOnlyTheEffectiveYearAndMapsEveryColumn() throws Exception {
    File file = parquet(row(1, "'010030112022'", "2023-12-31", "'36532'"),
        row(2, "'120110601031'", "2024-01-01", "'33301'"),
        row(3, "'120110601031'", "2024-12-31", "''"),
        row(4, "'120110601031'", "2025-01-01", "'33301'"));

    Map<Object, Map<String, Object>> rows = byId(file, 2024);

    assertEquals(2, rows.size());
    Map<String, Object> r = rows.get("2");
    assertEquals("12", r.get("state_fips"));
    assertEquals("12011", r.get("county_fips"));
    assertEquals("12011060103", r.get("census_tract"));
    assertEquals("AL", r.get("property_state"));
    assertEquals("2024-01-01", r.get("policy_effective_date"));
    assertEquals("2030-01-01", r.get("policy_termination_date"));
    assertEquals("AE", r.get("flood_zone"));
    assertEquals(11, r.get("occupancy_type"));
    assertEquals(3, r.get("policy_count"));
    assertEquals(723.0, r.get("policy_cost"));
    assertEquals(552.0, r.get("total_insurance_premium"));
    assertEquals(250000.0, r.get("total_building_coverage"));
    assertEquals(100000.0, r.get("total_contents_coverage"));
    assertEquals(40.0, r.get("federal_policy_fee"));
    assertEquals("33301", r.get("reported_zip_code"));
    assertEquals(30.5, r.get("latitude"));
    assertEquals(-87.9, r.get("longitude"));
    assertEquals(18, r.size());
    assertNull(rows.get("3").get("reported_zip_code"));
    assertFalse(file.exists(), "the staged file is deleted once the rows are drained");
  }

  @Test void restoresTheLeadingZeroOfTheCensusBlockGroup() throws Exception {
    File file = parquet(row(1, "'10030112022'", "2024-06-01", "'36532'"),
        row(2, "NULL", "2024-06-01", "'36532'"));

    Map<Object, Map<String, Object>> rows = byId(file, 2024);

    assertEquals("01", rows.get("1").get("state_fips"));
    assertEquals("01003", rows.get("1").get("county_fips"));
    assertEquals("01003011202", rows.get("1").get("census_tract"));
    assertNull(rows.get("2").get("state_fips"));
    assertNull(rows.get("2").get("county_fips"));
    assertNull(rows.get("2").get("census_tract"));
  }

  @Test void aYearWithoutRowsIsEmpty() throws Exception {
    File file = parquet(row(1, "'010030112022'", "2024-06-01", "'36532'"));

    assertEquals(0, byId(file, 2027).size());
  }
}
