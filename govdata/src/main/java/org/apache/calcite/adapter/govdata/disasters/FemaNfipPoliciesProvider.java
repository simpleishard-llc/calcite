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

import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * DataProvider for {@code disasters.nfip_policies}: the OpenFEMA {@code NfipPolicies} v3 dataset,
 * one row per policy term (about 75 million rows).
 *
 * <p>The dataset is read from its bulk Parquet file (about 2.5 GB), one policy effective year a
 * batch; see {@link AbstractOpenFemaBulkProvider}.
 *
 * <p>County and tract. The file carries no county code, only {@code censusGeoid}: the census block
 * group (12 digits), which loses its leading zero for the states with a FIPS code below 10. The
 * code is restored to 12 digits; its first 2, 5 and 11 digits are the state, county and tract. A
 * record without a {@code censusGeoid} keeps all three null.
 */
public class FemaNfipPoliciesProvider extends AbstractOpenFemaBulkProvider {

  private static final String YEAR_SQL =
      "SELECT "
      + "  LEFT(geoid, 2) AS state_fips, "
      + "  LEFT(geoid, 5) AS county_fips, "
      + "  propertyState AS property_state, "
      + "  CAST(policyEffectiveDate AS VARCHAR) AS policy_effective_date, "
      + "  CAST(policyTerminationDate AS VARCHAR) AS policy_termination_date, "
      + "  ratedFloodZone AS flood_zone, "
      + "  CAST(occupancyType AS INTEGER) AS occupancy_type, "
      + "  CAST(policyCount AS INTEGER) AS policy_count, "
      + "  CAST(policyCost AS DOUBLE) AS policy_cost, "
      + "  CAST(totalInsurancePremiumOfThePolicy AS DOUBLE) AS total_insurance_premium, "
      + "  CAST(totalBuildingInsuranceCoverage AS DOUBLE) AS total_building_coverage, "
      + "  CAST(totalContentsInsuranceCoverage AS DOUBLE) AS total_contents_coverage, "
      + "  CAST(federalPolicyFee AS DOUBLE) AS federal_policy_fee, "
      + "  LEFT(geoid, 11) AS census_tract, "
      + "  NULLIF(reportedZipCode, '') AS reported_zip_code, "
      + "  CAST(latitude AS DOUBLE) AS latitude, "
      + "  CAST(longitude AS DOUBLE) AS longitude, "
      + "  CAST(id AS VARCHAR) AS id "
      + "FROM (SELECT *, LPAD(censusGeoid, 12, '0') AS geoid FROM read_parquet(?)) "
      + "WHERE policyEffectiveDate >= MAKE_DATE(CAST(? AS INTEGER), 1, 1) "
      + "  AND policyEffectiveDate < MAKE_DATE(CAST(? AS INTEGER) + 1, 1, 1)";

  @Override String url() {
    return "https://www.fema.gov/about/reports-and-data/openfema/v3/NfipPoliciesV3.parquet";
  }

  @Override String label() {
    return "OpenFEMA NFIP policies";
  }

  @Override String stagingPrefix() {
    return "nfip-policies-";
  }

  @Override String yearSql() {
    return YEAR_SQL;
  }

  @Override void bindYear(PreparedStatement statement, int year) throws SQLException {
    statement.setInt(2, year);
    statement.setInt(3, year);
  }
}
