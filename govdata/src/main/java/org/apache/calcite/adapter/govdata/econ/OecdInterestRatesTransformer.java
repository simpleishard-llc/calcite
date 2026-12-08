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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.PerRecordResponseTransformer;
import org.apache.calcite.adapter.file.etl.RequestContext;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Maps one row of the OECD "Financial market" SDMX CSV (DF_FINMARK, labelled form) to the
 * {@code international_interest_rates} columns. The file carries each code column next to a
 * label column whose header can differ from it only by case, so the row is rebuilt rather than
 * renamed in place. A row that is not a monthly percent-per-annum observation of one of the
 * three requested measures, or that lacks a field, fails the run.
 */
public class OecdInterestRatesTransformer implements PerRecordResponseTransformer {

  private static final Pattern PERIOD = Pattern.compile("^(\\d{4})-(0[1-9]|1[0-2])$");

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        "international_interest_rates is a PerRecordResponseTransformer over CSV rows");
  }

  @Override public void transformRecord(Map<String, Object> row, RequestContext context) {
    String measure = required(row, "MEASURE");
    String rateType = rateType(measure);
    String unit = required(row, "UNIT_MEASURE");
    String frequency = required(row, "FREQ");
    if (!"PA".equals(unit) || !"M".equals(frequency)) {
      throw new IllegalStateException("international_interest_rates: expected a monthly percent "
          + "per annum row, got FREQ=" + frequency + " UNIT_MEASURE=" + unit);
    }
    String period = required(row, "TIME_PERIOD");
    Matcher m = PERIOD.matcher(period);
    if (!m.matches()) {
      throw new IllegalStateException(
          "international_interest_rates: TIME_PERIOD is not yyyy-MM: " + period);
    }

    Map<String, Object> out = new LinkedHashMap<String, Object>();
    out.put("country_code", required(row, "REF_AREA"));
    out.put("country_name", required(row, "Reference area"));
    out.put("rate_type", rateType);
    out.put("measure_code", measure);
    out.put("date", period + "-01");
    out.put("year", Integer.valueOf(m.group(1)));
    out.put("month", Integer.valueOf(m.group(2)));
    out.put("rate_percent", Double.valueOf(required(row, "OBS_VALUE")));
    out.put("obs_status", required(row, "OBS_STATUS"));
    row.clear();
    row.putAll(out);
  }

  private static String rateType(String measure) {
    switch (measure) {
    case "IRLT":
      return "LONG_TERM_GOVT_BOND";
    case "IR3TIB":
      return "SHORT_TERM_3_MONTH";
    case "IRSTCI":
      return "IMMEDIATE_CALL_MONEY";
    default:
      throw new IllegalStateException(
          "international_interest_rates: unrequested MEASURE " + measure);
    }
  }

  private static String required(Map<String, Object> row, String column) {
    Object value = row.get(column);
    if (value == null || value.toString().trim().isEmpty()) {
      throw new IllegalStateException(
          "international_interest_rates: row has no " + column + ": " + row);
    }
    return value.toString().trim();
  }
}
