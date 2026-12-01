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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Iterator;
import java.util.Map;

/**
 * Flattens an FBI CDE {@code /nibrs/{area}/{offense}?type=counts} response into one row per
 * month.
 *
 * <p>The response holds month-keyed ({@code MM-YYYY}) series under {@code offenses.actuals} and
 * {@code offenses.rates}, named {@code "<area> Offenses"} and {@code "<area> Clearances"}, with
 * population and coverage series keyed by {@code <area>}. A state response also repeats the
 * United States rates; the national response carries only the United States series.
 *
 * <p>When no agency in the area reported for a month, {@code participated_population} is null
 * or 0 while the source still sends counts of 0 and rates of -1. The counts and rates are
 * emitted as null; the participation and coverage values are kept as sent.
 * Months after {@code cde_properties.max_data_date} are not yet published and emit no row.
 */
public class CdeNibrsOffenseTransformer implements ResponseTransformer {

  private static final String NATIONAL = "national";
  private static final String UNITED_STATES = "United States";
  private static final String OFFENSES_SUFFIX = " Offenses";

  @Override public String transform(String response, RequestContext context) {
    JsonNode root = CdeNibrsResponses.parse(response, context);
    String stateAbbr = CdeNibrsResponses.dimension(context, "state_abbr");
    String offenseCode = CdeNibrsResponses.dimension(context, "offense");
    int year = Integer.parseInt(CdeNibrsResponses.dimension(context, "year"));

    JsonNode actuals = CdeNibrsResponses.requireObject(root, context, "offenses", "actuals");
    JsonNode rates = CdeNibrsResponses.requireObject(root, context, "offenses", "rates");
    String area = areaName(actuals, stateAbbr, context);

    JsonNode offenses =
        CdeNibrsResponses.requireObject(actuals, context, area + OFFENSES_SUFFIX);
    JsonNode clearances =
        CdeNibrsResponses.requireObject(actuals, context, area + " Clearances");
    JsonNode offenseRates =
        CdeNibrsResponses.requireObject(rates, context, area + OFFENSES_SUFFIX);
    JsonNode clearanceRates =
        CdeNibrsResponses.requireObject(rates, context, area + " Clearances");
    JsonNode population =
        CdeNibrsResponses.requireObject(root, context, "populations", "population", area);
    JsonNode participated =
        CdeNibrsResponses.requireObject(
            root, context, "populations", "participated_population", area);
    JsonNode coverage =
        CdeNibrsResponses.requireObject(
            root, context, "tooltips", "Percent of Population Coverage", area);
    int lastPublished = lastPublishedMonth(root, context);

    ArrayNode result = CdeNibrsResponses.MAPPER.createArrayNode();
    Iterator<Map.Entry<String, JsonNode>> months = offenses.properties().iterator();
    while (months.hasNext()) {
      String month = months.next().getKey();
      if (monthIndex(month, context) > lastPublished) {
        continue;
      }
      boolean reported = participated.path(month).asLong() > 0;

      ObjectNode row = result.addObject();
      row.put("state_abbr", stateAbbr);
      row.put("offense_code", offenseCode);
      row.put("year", year);
      row.put("month", month);
      putNumber(row, "offenses", offenses, month, reported);
      putNumber(row, "clearances", clearances, month, reported);
      putNumber(row, "offense_rate", offenseRates, month, reported);
      putNumber(row, "clearance_rate", clearanceRates, month, reported);
      putNumber(row, "population", population, month, true);
      putNumber(row, "participated_population", participated, month, true);
      putNumber(row, "population_coverage_pct", coverage, month, true);
    }
    return result.toString();
  }

  private static String areaName(JsonNode actuals, String stateAbbr, RequestContext context) {
    if (NATIONAL.equals(stateAbbr)) {
      return UNITED_STATES;
    }
    Iterator<Map.Entry<String, JsonNode>> series = actuals.properties().iterator();
    while (series.hasNext()) {
      String name = series.next().getKey();
      if (name.endsWith(OFFENSES_SUFFIX) && !name.startsWith(UNITED_STATES)) {
        return name.substring(0, name.length() - OFFENSES_SUFFIX.length());
      }
    }
    throw new IllegalStateException(
        "CDE NIBRS: no state offense series in response for " + context.getUrl());
  }

  private static int lastPublishedMonth(JsonNode root, RequestContext context) {
    String maxDataDate = root.path("cde_properties").path("max_data_date").path("UCR").asText();
    String[] parts = maxDataDate.split("/");
    if (parts.length != 2) {
      throw new IllegalStateException("CDE NIBRS: max_data_date.UCR '" + maxDataDate
          + "' is not MM/YYYY in response for " + context.getUrl());
    }
    return Integer.parseInt(parts[1]) * 12 + Integer.parseInt(parts[0]);
  }

  private static int monthIndex(String month, RequestContext context) {
    String[] parts = month.split("-");
    if (parts.length != 2) {
      throw new IllegalStateException("CDE NIBRS: month key '" + month
          + "' is not MM-YYYY in response for " + context.getUrl());
    }
    return Integer.parseInt(parts[1]) * 12 + Integer.parseInt(parts[0]);
  }

  private static void putNumber(ObjectNode row, String column, JsonNode series, String month,
      boolean reported) {
    JsonNode value = series.path(month);
    if (reported && value.isNumber()) {
      row.set(column, value);
    } else {
      row.putNull(column);
    }
  }
}
