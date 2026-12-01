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

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses CDC WONDER United States Cancer Statistics incidence responses (database D210) for one
 * diagnosis year, grouped by State (B_1) then Cancer Site (B_2), with measures Count (M_1),
 * Population (M_2) and Age-Adjusted Rate with its 95% confidence interval.
 *
 * <p>The year is not a column of the response: it is the request's filter. WONDER echoes the
 * request parameters, so the echoed year is checked against the requested one. The confidence
 * interval is nested inside the rate cell as {@code <l v="(low - high)"/>}.
 */
public class CdcWonderCancerIncidenceBySiteResponseTransformer
    extends AbstractCdcWonderResponseTransformer {
  private static final GroupLevel[] LEVELS = {
      new GroupLevel("state", "state_fips"),
      new GroupLevel("cancer_site"),
  };
  private static final String[] MEASURES = {"cases", "population", "age_adjusted_rate"};

  /** USCS publishes this in place of a count and rate based on fewer than 16 cases. */
  private static final String SUPPRESSED = "Suppressed";

  private static final Pattern INTERVAL =
      Pattern.compile("^\\((\\d+(?:\\.\\d+)?) - (\\d+(?:\\.\\d+)?)\\)$");
  private static final Pattern YEAR_ECHO = Pattern.compile(
      "<name>V_D210\\.V1</name>\\s*<value>([^<]*)</value>");

  @Override
  public String transform(String response, RequestContext context) {
    if (!response.contains("<data-table")) {
      throw new IllegalStateException("CDC WONDER D210: response has no data table");
    }
    String year = requestedYear(context);
    Matcher echo = YEAR_ECHO.matcher(response);
    if (!echo.find() || !year.equals(echo.group(1).trim())) {
      throw new IllegalStateException(
          "CDC WONDER D210: response does not echo the requested year " + year);
    }
    return super.transform(response, context);
  }

  @Override
  protected GroupLevel[] groupLevels() {
    return LEVELS;
  }

  @Override
  protected String[] measureColumns() {
    return MEASURES;
  }

  @Override
  protected String extraColumnName(int level) {
    return level == 1 ? "site_hierarchy_level" : null;
  }

  @Override
  protected String extraAttribute(int level, Element labelCell) {
    return labelCell.hasAttribute("h") ? labelCell.getAttribute("h") : null;
  }

  @Override
  protected void finishRow(ObjectNode row, NodeList cells, int firstMeasureCell,
      RequestContext context) {
    row.put("year", Integer.parseInt(requestedYear(context)));
    row.put("site_hierarchy_level", Integer.parseInt(required(row, "site_hierarchy_level")));

    String cases = required(row, "cases");
    boolean suppressed = SUPPRESSED.equals(cases);
    row.put("is_suppressed", suppressed);
    row.put("population", Long.parseLong(required(row, "population")));
    if (suppressed) {
      row.putNull("cases");
      row.putNull("age_adjusted_rate");
      row.putNull("age_adjusted_rate_lower_ci");
      row.putNull("age_adjusted_rate_upper_ci");
      return;
    }
    row.put("cases", Long.parseLong(cases));
    row.put("age_adjusted_rate", Double.parseDouble(required(row, "age_adjusted_rate")));

    Element rateCell = (Element) cells.item(firstMeasureCell + 2);
    NodeList nested = rateCell.getElementsByTagName("l");
    String interval = nested.getLength() == 1
        ? ((Element) nested.item(0)).getAttribute("v") : "";
    Matcher m = INTERVAL.matcher(interval);
    if (!m.matches()) {
      throw new IllegalStateException(
          "CDC WONDER D210: unrecognized confidence interval '" + interval + "' in " + row);
    }
    row.put("age_adjusted_rate_lower_ci", Double.parseDouble(m.group(1)));
    row.put("age_adjusted_rate_upper_ci", Double.parseDouble(m.group(2)));
  }

  private static String requestedYear(RequestContext context) {
    String year = context.getDimensionValues().get("year");
    if (year == null) {
      throw new IllegalStateException("CDC WONDER D210: no year dimension in the request");
    }
    return year;
  }

  private static String required(ObjectNode row, String field) {
    JsonNode value = row.get(field);
    if (value == null || value.isNull() || value.asText().isEmpty()) {
      throw new IllegalStateException("CDC WONDER D210: row without " + field + ": " + row);
    }
    return value.asText();
  }
}
