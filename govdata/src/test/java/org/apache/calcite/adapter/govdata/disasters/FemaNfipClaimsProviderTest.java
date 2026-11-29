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

/** Tests the per-year row mapping of {@link FemaNfipClaimsProvider}. */
@Tag("unit")
class FemaNfipClaimsProviderTest {

  @TempDir File dir;

  private File parquet(String... rows) throws Exception {
    File out = new File(dir, "claims.parquet");
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:");
         Statement st = conn.createStatement()) {
      st.execute("CREATE TABLE c (id BIGINT, countyCode VARCHAR, censusGeoid VARCHAR, "
          + "state VARCHAR, yearOfLoss SMALLINT, dateOfLoss DATE, ratedFloodZone VARCHAR, "
          + "causeOfDamage VARCHAR, occupancyType SMALLINT, policyCount SMALLINT, "
          + "amountPaidOnBuildingClaim DECIMAL(12,2), amountPaidOnContentsClaim DECIMAL(12,2), "
          + "amountPaidOnIncreasedCostOfComplianceClaim DECIMAL(12,2), "
          + "totalBuildingInsuranceCoverage INTEGER, totalContentsInsuranceCoverage INTEGER, "
          + "reportedZipCode VARCHAR, latitude DECIMAL(9,1), longitude DECIMAL(9,1))");
      for (String row : rows) {
        st.execute("INSERT INTO c VALUES (" + row + ")");
      }
      st.execute("COPY c TO '" + out.getAbsolutePath() + "' (FORMAT PARQUET)");
    }
    return out;
  }

  private static String row(int id, String county, String geoid, int year, String zip) {
    return id + ", " + county + ", " + geoid + ", 'AL', " + year + ", DATE '" + year
        + "-09-16', 'AE', '4', 1, 2, 1200.50, 300.25, 0, 250000, 100000, " + zip
        + ", 30.5, -87.9";
  }

  private static Map<Object, Map<String, Object>> byId(File file, int year) throws Exception {
    Map<Object, Map<String, Object>> rows = new HashMap<Object, Map<String, Object>>();
    try (AbstractOpenFemaBulkProvider.YearRows it =
             new FemaNfipClaimsProvider().openYear(file, year)) {
      while (it.hasNext()) {
        Map<String, Object> r = it.next();
        rows.put(r.get("id"), r);
      }
      assertFalse(it.hasNext());
    }
    return rows;
  }

  @Test void selectsOnlyTheYearOfLossAndMapsEveryColumn() throws Exception {
    File file = parquet(row(1, "'01003'", "'010030112022'", 2019, "'36532'"),
        row(2, "'01003'", "'010030112022'", 2020, "'36532'"),
        row(3, "'01003'", "'010030112022'", 2021, "'36532'"));

    Map<Object, Map<String, Object>> rows = byId(file, 2020);

    assertEquals(1, rows.size());
    Map<String, Object> r = rows.get("2");
    assertEquals("01", r.get("state_fips"));
    assertEquals("01003", r.get("county_fips"));
    assertEquals("AL", r.get("state_abbr"));
    assertEquals("2020-09-16", r.get("date_of_loss"));
    assertEquals("AE", r.get("flood_zone"));
    assertEquals("4", r.get("cause_of_damage"));
    assertEquals(1, r.get("occupancy_type"));
    assertEquals(2, r.get("policy_count"));
    assertEquals(1200.50, r.get("amount_paid_building"));
    assertEquals(300.25, r.get("amount_paid_contents"));
    assertEquals(0.0, r.get("amount_paid_icc"));
    assertEquals(250000.0, r.get("total_building_coverage"));
    assertEquals(100000.0, r.get("total_contents_coverage"));
    assertEquals("01003011202", r.get("census_tract"));
    assertEquals("36532", r.get("reported_zip_code"));
    assertEquals(30.5, r.get("latitude"));
    assertEquals(-87.9, r.get("longitude"));
    assertEquals(18, r.size());
    assertFalse(file.exists(), "the staged file is deleted once the rows are drained");
  }

  @Test void countyAndTractAreIndependentAndNullWhenAbsent() throws Exception {
    File file = parquet(row(1, "NULL", "'10030112022'", 2020, "''"),
        row(2, "'12011'", "NULL", 2020, "'33301'"));

    Map<Object, Map<String, Object>> rows = byId(file, 2020);

    assertNull(rows.get("1").get("state_fips"));
    assertNull(rows.get("1").get("county_fips"));
    assertEquals("01003011202", rows.get("1").get("census_tract"));
    assertNull(rows.get("1").get("reported_zip_code"));
    assertEquals("12", rows.get("2").get("state_fips"));
    assertNull(rows.get("2").get("census_tract"));
  }
}
