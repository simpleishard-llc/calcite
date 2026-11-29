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
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Base for response transformers of ACS tables in which a column's total is the sum of several
 * cells, such as the male and female cells of a "Sex by ..." table, and in which the cells making
 * up a column depend on the vintage.
 *
 * <p>The transformer runs the standard {@link CensusResponseTransformer} and adds, to each row,
 * one estimate field and one margin-of-error field per category, named after the table column
 * (the margin of error with the {@code _moe} suffix). The margin of error of a sum follows the
 * Census Bureau approximation: the root of the summed squares, counting only the largest margin
 * among the zero estimates. A category with any suppressed cell estimate is null, as is a margin
 * with any suppressed or negative-sentinel component.
 */
abstract class AcsSexTotalTransformer implements ResponseTransformer {

  private static final Pattern YEAR_IN_URL = Pattern.compile("/data/(\\d{4})/acs/acs5(?:/subject)?\\?");
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final CensusResponseTransformer census = new CensusResponseTransformer();
  private final String tableName;
  private final String censusTable;
  private final String[] categories;

  AcsSexTotalTransformer(String tableName, String censusTable, String[] categories) {
    this.tableName = tableName;
    this.censusTable = censusTable;
    this.categories = categories.clone();
  }

  /** Line numbers of the cells to add for each category, in category order, for one vintage. */
  abstract int[][] cellsOf(int year);

  @Override public String transform(String response, RequestContext context) {
    String base = census.transform(response, context);
    int[][] cells = cellsOf(yearOf(context.getUrl()));
    try {
      JsonNode rows = MAPPER.readTree(base);
      if (!rows.isArray()) {
        throw new IllegalStateException(tableName + ": response is not an array of rows");
      }
      for (JsonNode node : rows) {
        ObjectNode row = (ObjectNode) node;
        for (int i = 0; i < categories.length; i++) {
          addCategory(row, categories[i], cells[i]);
        }
      }
      return MAPPER.writeValueAsString(rows);
    } catch (IOException e) {
      throw new RuntimeException(tableName + ": failed to total " + censusTable + " cells: "
          + e.getMessage(), e);
    }
  }

  private int yearOf(String url) {
    Matcher m = YEAR_IN_URL.matcher(url);
    if (!m.find()) {
      throw new IllegalStateException(
          tableName + ": no data year in URL path of the " + censusTable + " request");
    }
    return Integer.parseInt(m.group(1));
  }

  private void addCategory(ObjectNode row, String column, int[] lines) {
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

  /** Value of one cell; null when the API returned null. The field must be present. */
  private Long cell(ObjectNode row, int line, char suffix) {
    String variable = String.format(Locale.ROOT, "%s_%03d%c", censusTable, line, suffix);
    JsonNode value = row.get(variable);
    if (value == null) {
      throw new IllegalStateException(tableName + ": response lacks variable " + variable);
    }
    return value.isNull() ? null : Long.valueOf(value.asText());
  }
}
