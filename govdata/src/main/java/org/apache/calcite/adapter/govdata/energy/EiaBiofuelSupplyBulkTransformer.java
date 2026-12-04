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
package org.apache.calcite.adapter.govdata.energy;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Streams the EIA bulk {@code TOTAL.zip} (Monthly Energy Review) and materializes the monthly
 * U.S. biodiesel, renewable diesel and other-biofuels supply series (MER tables 10.4a-c), plus
 * distillate fuel oil product supplied ({@code DFTCPUS}) as the distillate-pool denominator.
 *
 * <p>A mnemonic series name (MSN) is fuel (2 chars) + measure (2 chars) + unit (1 char) +
 * {@code US}. Months EIA publishes as {@code NA} or {@code -} carry no observation and
 * produce no row.
 */
public class EiaBiofuelSupplyBulkTransformer extends EiaBulkSeriesTransformer {

  private static final Pattern SUPPLY_SERIES =
      Pattern.compile("^TOTAL\\.((?:BD|B1|BO)[A-Z]{2}[A-Z]US|DFTCPUS)\\.M$");

  private static final Map<String, String> FUELS;
  private static final Map<String, String> MEASURES;

  static {
    Map<String, String> fuels = new HashMap<String, String>();
    fuels.put("BD", "biodiesel");
    fuels.put("B1", "renewable_diesel");
    fuels.put("BO", "other_biofuels");
    fuels.put("DF", "distillate_fuel_oil");
    FUELS = Collections.unmodifiableMap(fuels);

    Map<String, String> measures = new HashMap<String, String>();
    measures.put("PR", "production");
    measures.put("TC", "consumption");
    measures.put("AC", "transportation_consumption");
    measures.put("IM", "imports");
    measures.put("EX", "exports");
    measures.put("NI", "net_imports");
    measures.put("PS", "stocks");
    measures.put("SC", "stock_change");
    measures.put("FD", "feedstock");
    measures.put("LC", "losses_and_coproducts");
    MEASURES = Collections.unmodifiableMap(measures);
  }

  @Override protected List<Map<String, Object>> rowsForSeries(JsonNode series) {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    JsonNode sidNode = series.get("series_id");
    if (sidNode == null) {
      return rows;
    }
    Matcher matcher = SUPPLY_SERIES.matcher(sidNode.asText());
    if (!matcher.matches()) {
      return rows;
    }
    String seriesId = sidNode.asText();
    String msn = matcher.group(1);
    String fuel = FUELS.get(msn.substring(0, 2));
    String measure = measureOf(msn);
    String seriesName = requiredText(series, "name", seriesId);
    String units = requiredText(series, "units", seriesId);

    JsonNode data = series.get("data");
    if (data == null || !data.isArray()) {
      throw new IllegalStateException("EIA biofuel supply: no data array for " + seriesId);
    }
    for (JsonNode point : data) {
      String period = point.get(0).asText();
      JsonNode value = point.get(1);
      if (value.isTextual() && ("NA".equals(value.asText()) || "-".equals(value.asText()))) {
        continue;
      }
      if (!value.isNumber() || period.length() != 6) {
        throw new IllegalStateException("EIA biofuel supply: unrecognized observation "
            + point + " in " + seriesId);
      }
      int year = Integer.parseInt(period.substring(0, 4));
      int month = Integer.parseInt(period.substring(4));
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      // 'year' is the partition column (single cumulative fetch → partition by the data year).
      row.put("year", year);
      row.put("month", month);
      row.put("period", period.substring(0, 4) + "-" + period.substring(4));
      row.put("series_id", seriesId);
      row.put("msn", msn);
      row.put("fuel", fuel);
      row.put("measure", measure);
      row.put("series_name", seriesName);
      row.put("value", value.asDouble());
      row.put("units", units);
      rows.add(row);
    }
    return rows;
  }

  /** The measure named by an MSN; distillate "consumption" is EIA's product supplied. */
  static String measureOf(String msn) {
    if ("DFTCPUS".equals(msn)) {
      return "product_supplied";
    }
    // BDTCEUS: the consumption series expressed in the CO2-emissions unit.
    if (msn.charAt(4) == 'E') {
      return "co2_emissions";
    }
    String measure = MEASURES.get(msn.substring(2, 4));
    if (measure == null) {
      throw new IllegalStateException("EIA biofuel supply: unknown measure in MSN " + msn);
    }
    return measure;
  }

  private static String requiredText(JsonNode series, String field, String seriesId) {
    JsonNode node = series.get(field);
    if (node == null || node.asText().isEmpty()) {
      throw new IllegalStateException(
          "EIA biofuel supply: series " + seriesId + " has no " + field);
    }
    return node.asText();
  }
}
