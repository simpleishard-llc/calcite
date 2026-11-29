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
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;
import org.apache.calcite.adapter.govdata.geo.CensusResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Response transformer for {@code census.acs_occupation}.
 *
 * <p>ACS table C24010 is "Sex by Occupation": it publishes each broad occupation category only
 * per sex, so a category total is the sum of its male and female cells. The cell numbering of the
 * 2009 vintage differs from 2010 on, and 2009 publishes farming, fishing and forestry as its own
 * category, which later vintages include in natural resources, construction and maintenance.
 *
 * <p>This transformer runs the standard {@link CensusResponseTransformer} and adds, to each row,
 * one estimate field and one margin-of-error field per category, named after the table column
 * (the margin of error with the {@code _moe} suffix). The margin of error of a sum follows the
 * Census Bureau approximation: the root of the summed squares, counting only the largest margin
 * among the zero estimates. A category with any suppressed cell estimate is null, as is a margin
 * with any suppressed or negative-sentinel component.
 */
public class AcsOccupationTransformer implements ResponseTransformer {

  static final String[] CATEGORIES = {
      "management_business_science_arts",
      "service_occupations",
      "sales_office",
      "natural_resources_construction_maintenance",
      "production_transportation_moving"};

  /** C24010 line numbers for each entry of {@link #CATEGORIES}, 2009 vintage. */
  private static final int[][] CELLS_2009 = {
      {3, 40}, {18, 55}, {26, 63}, {29, 30, 66, 67}, {33, 70}};

  /** C24010 line numbers for each entry of {@link #CATEGORIES}, 2010 vintage onward. */
  private static final int[][] CELLS_2010_ON = {
      {3, 39}, {19, 55}, {27, 63}, {30, 66}, {34, 70}};

  private static final int FIRST_VINTAGE = 2009;

  private static final Pattern YEAR_IN_URL = Pattern.compile("/data/(\\d{4})/acs/acs5\\?");
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final CensusResponseTransformer census = new CensusResponseTransformer();

  @Override public String transform(String response, RequestContext context) {
    String base = census.transform(response, context);
    int[][] cells = cellsOf(yearOf(context.getUrl()));
    try {
      JsonNode rows = MAPPER.readTree(base);
      if (!rows.isArray()) {
        throw new IllegalStateException("acs_occupation: response is not an array of rows");
      }
      for (JsonNode node : rows) {
        ObjectNode row = (ObjectNode) node;
        for (int i = 0; i < CATEGORIES.length; i++) {
          addCategory(row, CATEGORIES[i], cells[i]);
        }
      }
      return MAPPER.writeValueAsString(rows);
    } catch (IOException e) {
      throw new RuntimeException("acs_occupation: failed to total C24010 cells: "
          + e.getMessage(), e);
    }
  }

  private static int yearOf(String url) {
    Matcher m = YEAR_IN_URL.matcher(url);
    if (!m.find()) {
      throw new IllegalStateException(
          "acs_occupation: no data year in URL path of the C24010 request");
    }
    return Integer.parseInt(m.group(1));
  }

  private static int[][] cellsOf(int year) {
    if (year < FIRST_VINTAGE) {
      throw new IllegalStateException(
          "acs_occupation: no C24010 cell mapping for the " + year + " vintage");
    }
    return year == FIRST_VINTAGE ? CELLS_2009 : CELLS_2010_ON;
  }

  private static void addCategory(ObjectNode row, String column, int[] lines) {
    long total = 0;
    boolean totalKnown = true;
    double sumOfSquares = 0;
    long largestZeroMoe = 0;
    boolean moeKnown = true;
    for (int line : lines) {
      Long estimate = cell(row, line, 'E');
      Long moe = cell(row, line, 'M');
      if (estimate == null) {
        totalKnown = false;
        moeKnown = false;
      } else {
        total += estimate;
      }
      if (moe == null || moe < 0) {
        moeKnown = false;
      } else if (estimate != null && estimate == 0) {
        largestZeroMoe = Math.max(largestZeroMoe, moe);
      } else {
        sumOfSquares += (double) moe * moe;
      }
    }
    if (totalKnown) {
      row.put(column, total);
    } else {
      row.putNull(column);
    }
    if (moeKnown) {
      sumOfSquares += (double) largestZeroMoe * largestZeroMoe;
      row.put(column + "_moe", Math.round(Math.sqrt(sumOfSquares)));
    } else {
      row.putNull(column + "_moe");
    }
  }

  /** Value of one C24010 cell; null when the API returned null. The field must be present. */
  private static Long cell(ObjectNode row, int line, char suffix) {
    String variable = String.format(java.util.Locale.ROOT, "C24010_%03d%c", line, suffix);
    JsonNode value = row.get(variable);
    if (value == null) {
      throw new IllegalStateException("acs_occupation: response lacks variable " + variable);
    }
    return value.isNull() ? null : Long.valueOf(value.asText());
  }
}
