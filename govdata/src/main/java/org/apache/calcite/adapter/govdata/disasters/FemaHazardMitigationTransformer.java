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

import org.apache.calcite.adapter.govdata.geo.CountyFipsByNameLookup;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Maps FEMA {@code HmaSubapplications} (OpenFEMA v2) records into
 * {@code hazard_mitigation_projects} rows.
 *
 * <p>The source names counties as text and carries no FIPS code. {@code state_fips} comes from the
 * subapplicant state abbreviation. {@code county_fips} is set when the record names exactly one
 * benefiting county (resolved against the Census name crosswalk, or against FEMA's declared areas
 * for territories, which the crosswalk does not carry) or is statewide ({@code SS000}).
 */
public class FemaHazardMitigationTransformer extends AbstractOpenFemaTransformer {

  private static final Map<String, String> PROGRAM_AREAS = new HashMap<String, String>();

  static {
    PROGRAM_AREAS.put("Hazard Mitigation Grant Program", "HMGP");
    PROGRAM_AREAS.put("Hazard Mitigation Grant Program Post Fire", "HMGP");
    PROGRAM_AREAS.put("Fire Management Assistance Grant - Hazard Mitigation Grant Program", "HMGP");
    PROGRAM_AREAS.put("Building Resilient Infrastructure and Communities", "BRIC");
    PROGRAM_AREAS.put("Flood Mitigation Assistance", "FMA");
    PROGRAM_AREAS.put("Flood Mitigation Assistance Swift Current", "FMA");
    PROGRAM_AREAS.put("Pre-Disaster Mitigation", "PDM");
    PROGRAM_AREAS.put("Legislative Pre-Disaster Mitigation", "LPDM");
    PROGRAM_AREAS.put("Pre-Disaster Mitigation Congressionally Directed Spending", "LPDM");
    PROGRAM_AREAS.put("Severe Repetitive Loss", "SRL");
    PROGRAM_AREAS.put("Repetitive Flood Claims", "RFC");
  }

  private static final Set<String> TERRITORIES =
      new HashSet<String>(Arrays.asList("AS", "GU", "MP", "PR", "VI"));

  private static final Pattern INDEPENDENT_CITY =
      Pattern.compile("^(.*?)\\s*\\(city\\)$", Pattern.CASE_INSENSITIVE);

  private static final Pattern AREA_TYPE = Pattern.compile(
      "\\s*(\\(CA\\)|\\s(COUNTY|PARISH|CITY AND BOROUGH|BOROUGH|CENSUS AREA|MUNICIPALITY"
          + "|MUNICIPIO|DISTRICT))$", Pattern.CASE_INSENSITIVE);

  @Override protected String entityName() {
    return "HmaSubapplications";
  }

  @Override protected void mapRow(JsonNode rec, ObjectNode row) {
    putText(row, "project_identifier", rec, "subapplicationIdentifier");
    String program = text(rec, "program");
    row.put("program_area", programArea(program));
    row.put("program_name", program);
    putInt(row, "disaster_number", rec, "disasterNumber");
    putInt(row, "region", rec, "region");

    String stateAbbr = text(rec, "subapplicantStateAbbreviation");
    String stateFips = stateFips(stateAbbr);
    String counties = text(rec, "benefitingCounties");
    row.put("state_fips", stateFips);
    row.put("county_fips", countyFips(stateAbbr, stateFips, counties));
    putText(row, "state_name", rec, "subapplicantState");
    row.put("county_name", counties);

    putText(row, "project_type", rec, "primaryActivity");
    putText(row, "project_subtype", rec, "primarySubactivity");
    putText(row, "status", rec, "status");
    putText(row, "recipient", rec, "applicantName");
    putText(row, "subrecipient", rec, "subapplicantName");
    putDouble(row, "project_amount", rec, "totalSubapplicationAmount");
    putDouble(row, "federal_share_obligated", rec, "totalObligatedAmount");
    putDouble(row, "cost_share_percentage", rec, "federalSharePercentage");
  }

  private static String programArea(String program) {
    String area = PROGRAM_AREAS.get(program);
    if (area == null) {
      throw new IllegalStateException("HmaSubapplications: unmapped program '" + program + "'");
    }
    return area;
  }

  private static String stateFips(String stateAbbr) {
    if (stateAbbr == null) {
      return null;
    }
    String fips = WfigsIncidentStateYearTransformer.STATE_FIPS.get(stateAbbr);
    if (fips == null) {
      throw new IllegalStateException(
          "HmaSubapplications: unknown state abbreviation '" + stateAbbr + "'");
    }
    return fips;
  }

  private static String countyFips(String stateAbbr, String stateFips, String counties) {
    if (stateAbbr == null || counties == null || counties.indexOf(';') >= 0) {
      return null;
    }
    String name = counties.trim();
    if ("Statewide".equalsIgnoreCase(name)) {
      return stateFips + "000";
    }
    if (TERRITORIES.contains(stateAbbr)) {
      try {
        return FemaDeclaredCountyFips.lookupByAreaName(stateAbbr,
            AREA_TYPE.matcher(name).replaceFirst(""));
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
    }
    Matcher city = INDEPENDENT_CITY.matcher(name);
    if (city.matches()) {
      String base = city.group(1);
      // "Franklin (city)" must never resolve to the same-named county.
      return CountyFipsByNameLookup.lookup(stateAbbr,
          base.toUpperCase(Locale.ROOT).endsWith(" CITY") ? base : base + " CITY");
    }
    String fips = CountyFipsByNameLookup.lookup(stateAbbr, name);
    if (fips != null) {
      return fips;
    }
    String bare = AREA_TYPE.matcher(name).replaceFirst("");
    return bare.equals(name) ? null : CountyFipsByNameLookup.lookup(stateAbbr, bare);
  }
}
