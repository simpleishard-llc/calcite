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

import org.apache.calcite.adapter.file.etl.PerRecordResponseTransformer;
import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Maps the two NCHS provisional COVID-19 death datasets on data.cdc.gov to their tables,
 * selected by the {@code type} dimension:
 *
 * <ul>
 *   <li>{@code cdc_covid_death_rates_state} — mpx5-t7tu, deaths and crude and age-adjusted
 *       rates by jurisdiction of residence, for weekly, three-month and cumulative periods</li>
 *   <li>{@code cdc_covid_deaths_weekly_state} — r8kw-7aab, weekly death counts by
 *       jurisdiction of occurrence</li>
 * </ul>
 *
 * <p>{@code state_fips} and {@code state_name} are filled only on rows that cover a whole
 * state, DC or Puerto Rico. Both sources publish "New York" without New York City, so that
 * row is a {@code partial_state}; only mpx5-t7tu also publishes the whole state, as
 * "New York and New York City".
 *
 * <p>A count or rate that CDC suppresses is absent from the source record and stays NULL.
 * An unrecognized jurisdiction or period group is a source-format change and fails the load.
 */
public class CdcCovidDeathsResponseTransformer implements PerRecordResponseTransformer {
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String RATES = "cdc_covid_death_rates_state";
  private static final String WEEKLY = "cdc_covid_deaths_weekly_state";
  private static final String NEW_YORK = "New York";
  private static final String NEW_YORK_WITH_CITY = "New York and New York City";

  @Override
  public String transform(String response, RequestContext context) {
    try {
      JsonNode root = MAPPER.readTree(response);
      if (!root.isArray()) {
        throw new IllegalStateException(
            "CDC COVID-19 deaths response is not a JSON array: " + context.getUrl());
      }
      ArrayNode out = MAPPER.createArrayNode();
      for (JsonNode record : root) {
        Map<String, Object> row =
            MAPPER.convertValue(record, new TypeReference<LinkedHashMap<String, Object>>() { });
        transformRecord(row, context);
        out.addPOJO(row);
      }
      return MAPPER.writeValueAsString(out);
    } catch (IOException e) {
      throw new IllegalStateException("Failed to parse CDC COVID-19 deaths response", e);
    }
  }

  @Override
  public void transformRecord(Map<String, Object> row, RequestContext context) {
    Map<String, Object> source = new LinkedHashMap<String, Object>(row);
    row.clear();
    String table = context.getDimensionValues().get("type");
    if (RATES.equals(table)) {
      mapRates(source, row);
    } else if (WEEKLY.equals(table)) {
      mapWeekly(source, row);
    } else {
      throw new IllegalStateException("Unknown CDC COVID-19 deaths table: " + table);
    }
  }

  private static void mapRates(Map<String, Object> source, Map<String, Object> row) {
    mapJurisdiction(required(source, "jurisdiction_residence"), row);
    row.put("period_type", periodType(required(source, "group")));
    row.put("period_start", date(required(source, "data_period_start")));
    row.put("period_end", date(required(source, "data_period_end")));
    row.put("covid_deaths", source.get("covid_deaths"));
    row.put("covid_pct_of_total", source.get("covid_pct_of_total"));
    row.put("pct_change_wk", source.get("pct_change_wk"));
    row.put("pct_diff_wk", source.get("pct_diff_wk"));
    row.put("crude_rate", source.get("crude_covid_rate"));
    row.put("age_adjusted_rate", source.get("aa_covid_rate"));
    row.put("crude_rate_annualized", source.get("crude_covid_rate_ann"));
    row.put("age_adjusted_rate_annualized", source.get("aa_covid_rate_ann"));
    row.put("footnote", source.get("footnote"));
    row.put("data_as_of", date(required(source, "data_as_of")));
  }

  private static void mapWeekly(Map<String, Object> source, Map<String, Object> row) {
    mapJurisdiction(required(source, "state"), row);
    row.put("week_ending_date", date(required(source, "week_ending_date")));
    row.put("mmwr_week", source.get("mmwr_week"));
    row.put("covid_deaths", source.get("covid_19_deaths"));
    row.put("total_deaths", source.get("total_deaths"));
    row.put("pneumonia_deaths", source.get("pneumonia_deaths"));
    row.put("pneumonia_and_covid_deaths", source.get("pneumonia_and_covid_19_deaths"));
    row.put("influenza_deaths", source.get("influenza_deaths"));
    row.put("pneumonia_influenza_or_covid_deaths",
        source.get("pneumonia_influenza_or_covid_19_deaths"));
    row.put("percent_of_expected_deaths", source.get("percent_of_expected_deaths"));
    row.put("footnote", source.get("footnote"));
    row.put("data_as_of", date(required(source, "data_as_of")));
  }

  private static void mapJurisdiction(String jurisdiction, Map<String, Object> row) {
    String geoLevel;
    String stateName = null;
    if ("United States".equals(jurisdiction)) {
      geoLevel = "national";
    } else if (jurisdiction.startsWith("Region ")) {
      geoLevel = "hhs_region";
    } else if ("New York City".equals(jurisdiction)) {
      geoLevel = "city";
    } else if (NEW_YORK.equals(jurisdiction)) {
      geoLevel = "partial_state";
    } else {
      geoLevel = "state";
      stateName = NEW_YORK_WITH_CITY.equals(jurisdiction) ? NEW_YORK : jurisdiction;
    }
    String fips = null;
    if (stateName != null) {
      fips = HealthStateCodes.fips(stateName);
      if (fips == null) {
        throw new IllegalStateException("Unrecognized CDC jurisdiction: '" + jurisdiction + "'");
      }
    }
    row.put("state_fips", fips);
    row.put("state_name", stateName);
    row.put("jurisdiction", jurisdiction);
    row.put("geo_level", geoLevel);
  }

  private static String periodType(String group) {
    if ("weekly".equals(group)) {
      return "weekly";
    }
    if ("total".equals(group)) {
      return "cumulative";
    }
    if ("3 month period".equals(group)) {
      return "three_month";
    }
    throw new IllegalStateException("Unrecognized CDC COVID-19 period group: '" + group + "'");
  }

  private static String required(Map<String, Object> source, String field) {
    Object value = source.get(field);
    if (value == null) {
      throw new IllegalStateException("CDC COVID-19 deaths record has no " + field + ": " + source);
    }
    return value.toString();
  }

  /** Socrata renders a calendar date as {@code 2026-09-12T00:00:00.000}; keep the date. */
  private static String date(String timestamp) {
    if (timestamp.length() < 10) {
      throw new IllegalStateException("Unparseable CDC date: '" + timestamp + "'");
    }
    return timestamp.substring(0, 10);
  }
}
