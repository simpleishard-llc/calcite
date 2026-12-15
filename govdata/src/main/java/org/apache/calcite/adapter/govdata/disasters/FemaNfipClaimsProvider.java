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
 * DataProvider for {@code disasters.nfip_claims}: the OpenFEMA {@code NfipClaims} v3 dataset, one
 * row per claim (about 2.7 million rows, losses from 1978), read from its bulk Parquet file, one
 * year of loss a batch; see {@link AbstractOpenFemaBulkProvider}.
 *
 * <p>County and tract. {@code countyCode} is the 5-digit county FIPS and its first two digits are
 * the state FIPS. {@code censusGeoid} is the 12-digit census block group; its first 11 digits are
 * the tract, after restoring a leading zero. Either may be absent without the other.
 */
public class FemaNfipClaimsProvider extends AbstractOpenFemaBulkProvider {

  private static final String YEAR_SQL =
      "SELECT "
      + "  LEFT(county, 2) AS state_fips, "
      + "  county AS county_fips, "
      + "  NULLIF(state, '') AS state_abbr, "
      + "  CAST(dateOfLoss AS VARCHAR) AS date_of_loss, "
      + "  NULLIF(ratedFloodZone, '') AS flood_zone, "
      + "  NULLIF(causeOfDamage, '') AS cause_of_damage, "
      + "  CAST(occupancyType AS INTEGER) AS occupancy_type, "
      + "  CAST(policyCount AS INTEGER) AS policy_count, "
      + "  CAST(amountPaidOnBuildingClaim AS DOUBLE) AS amount_paid_building, "
      + "  CAST(amountPaidOnContentsClaim AS DOUBLE) AS amount_paid_contents, "
      + "  CAST(amountPaidOnIncreasedCostOfComplianceClaim AS DOUBLE) AS amount_paid_icc, "
      + "  CAST(totalBuildingInsuranceCoverage AS DOUBLE) AS total_building_coverage, "
      + "  CAST(totalContentsInsuranceCoverage AS DOUBLE) AS total_contents_coverage, "
      + "  LEFT(LPAD(NULLIF(censusGeoid, ''), 12, '0'), 11) AS census_tract, "
      + "  NULLIF(reportedZipCode, '') AS reported_zip_code, "
      + "  CAST(latitude AS DOUBLE) AS latitude, "
      + "  CAST(longitude AS DOUBLE) AS longitude, "
      + "  CAST(NULLIF(NULLIF(originalConstructionDate, DATE '1492-10-12'), DATE '0001-01-01') AS VARCHAR) AS original_construction_date, "
      + "  CAST(NULLIF(originalNBDate, DATE '0001-01-01') AS VARCHAR) AS original_nb_date, "
      + "  CAST(numberOfFloorsInTheInsuredBuilding AS INTEGER) AS number_of_floors, "
      + "  CAST(numberOfUnits AS INTEGER) AS number_of_units, "
      + "  CAST(buildingDescriptionCode AS INTEGER) AS building_description_code, "
      + "  NULLIF(foundationType, '') AS foundation_type, "
      + "  NULLIF(nfipCommunityNumberCurrent, '') AS nfip_community_number_current, "
      + "  LPAD(NULLIF(censusGeoid, ''), 12, '0') AS census_block_group, "
      + "  CAST(netBuildingPaymentAmount AS DOUBLE) AS net_building_payment, "
      + "  CAST(netContentsPaymentAmount AS DOUBLE) AS net_contents_payment, "
      + "  CAST(netIccPaymentAmount AS DOUBLE) AS net_icc_payment, "
      + "  CAST(buildingDamageAmount AS DOUBLE) AS building_damage_amount, "
      + "  CAST(contentsDamageAmount AS DOUBLE) AS contents_damage_amount, "
      + "  CAST(buildingPropertyValue AS DOUBLE) AS building_property_value, "
      + "  CAST(buildingReplacementCost AS DOUBLE) AS building_replacement_cost, "
      + "  CAST(yearOfLoss AS INTEGER) AS year_of_loss, "
      + "  NULLIF(floodEvent, '') AS flood_event, "
      + "  NULLIF(eventDesignationNumber, '') AS event_designation_number, "
      + "  CAST(waterDepth AS INTEGER) AS water_depth, "
      + "  CAST(elevationDifference AS INTEGER) AS elevation_difference, "
      + "  CAST(primaryResidenceIndicator AS BOOLEAN) AS primary_residence_indicator, "
      + "  CAST(rentalPropertyIndicator AS BOOLEAN) AS rental_property_indicator, "
      + "  CAST(elevatedBuildingIndicator AS BOOLEAN) AS elevated_building_indicator, "
      + "  CAST(preFirmIndicator AS BOOLEAN) AS pre_firm_indicator, "
      + "  CAST(id AS VARCHAR) AS id "
      + "FROM (SELECT *, CASE WHEN LENGTH(countyCode) = 5 THEN countyCode END AS county "
      + "      FROM read_parquet(?)) "
      + "WHERE yearOfLoss = ?";

  @Override String url() {
    return "https://www.fema.gov/about/reports-and-data/openfema/v3/NfipClaimsV3.parquet";
  }

  @Override String label() {
    return "OpenFEMA NFIP claims";
  }

  @Override String stagingPrefix() {
    return "nfip-claims-";
  }

  @Override String yearSql() {
    return YEAR_SQL;
  }

  @Override void bindYear(PreparedStatement statement, int year) throws SQLException {
    statement.setInt(2, year);
  }
}
