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
          + "reportedZipCode VARCHAR, latitude DECIMAL(9,1), longitude DECIMAL(9,1), "
          + "originalConstructionDate DATE, originalNBDate DATE, "
          + "numberOfFloorsInTheInsuredBuilding SMALLINT, numberOfUnits SMALLINT, "
          + "buildingDescriptionCode SMALLINT, foundationType VARCHAR, "
          + "nfipCommunityNumberCurrent VARCHAR, netBuildingPaymentAmount DECIMAL(12,2), "
          + "netContentsPaymentAmount DECIMAL(12,2), netIccPaymentAmount DECIMAL(12,2), "
          + "buildingDamageAmount DECIMAL(12,2), contentsDamageAmount DECIMAL(12,2), "
          + "buildingPropertyValue DECIMAL(12,2), buildingReplacementCost DECIMAL(12,2), "
          + "floodEvent VARCHAR, eventDesignationNumber VARCHAR, waterDepth SMALLINT, "
          + "elevationDifference SMALLINT, primaryResidenceIndicator BOOLEAN, "
          + "rentalPropertyIndicator BOOLEAN, elevatedBuildingIndicator BOOLEAN, "
          + "preFirmIndicator BOOLEAN)");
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
        + ", 30.5, -87.9, DATE '1975-03-02', DATE '0001-01-01', 2, 1, 11, 'Slab', '010001', "
        + "1100.50, 200.25, 0, 5000.00, 800.00, 150000.00, 200000.00, 'Hurricane Sally', "
        + "'DR-4563', 3, -1, TRUE, FALSE, FALSE, TRUE";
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
    assertEquals("1975-03-02", r.get("original_construction_date"));
    assertNull(r.get("original_nb_date"), "FEMA's 0001-01-01 unknown-date sentinel is nulled");
    assertEquals(2, r.get("number_of_floors"));
    assertEquals(1, r.get("number_of_units"));
    assertEquals(11, r.get("building_description_code"));
    assertEquals("Slab", r.get("foundation_type"));
    assertEquals("010001", r.get("nfip_community_number_current"));
    assertEquals("010030112022", r.get("census_block_group"));
    assertEquals(1100.50, r.get("net_building_payment"));
    assertEquals(200.25, r.get("net_contents_payment"));
    assertEquals(0.0, r.get("net_icc_payment"));
    assertEquals(5000.0, r.get("building_damage_amount"));
    assertEquals(800.0, r.get("contents_damage_amount"));
    assertEquals(150000.0, r.get("building_property_value"));
    assertEquals(200000.0, r.get("building_replacement_cost"));
    assertEquals(2020, r.get("year_of_loss"));
    assertEquals("Hurricane Sally", r.get("flood_event"));
    assertEquals("DR-4563", r.get("event_designation_number"));
    assertEquals(3, r.get("water_depth"));
    assertEquals(-1, r.get("elevation_difference"));
    assertEquals(Boolean.TRUE, r.get("primary_residence_indicator"));
    assertEquals(Boolean.FALSE, r.get("rental_property_indicator"));
    assertEquals(Boolean.FALSE, r.get("elevated_building_indicator"));
    assertEquals(Boolean.TRUE, r.get("pre_firm_indicator"));
    assertEquals(42, r.size());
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
