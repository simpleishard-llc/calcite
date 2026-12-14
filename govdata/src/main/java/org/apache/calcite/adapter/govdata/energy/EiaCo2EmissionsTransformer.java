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

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Maps EIA Monthly Energy Review Table 11.1-11.6 (CO2 emissions from energy consumption)
 * rows from the {@code total-energy} API route into {@code eia_co2_emissions} rows.
 *
 * <p>The {@code total-energy} route returns every MER series for a month (energy, prices,
 * trade, emissions). The emissions series are exactly those whose unit is
 * "Million Metric Tons of Carbon Dioxide"; every other row is a different table and is
 * dropped by that unit test rather than by a hand-kept list of series codes.
 */
public class EiaCo2EmissionsTransformer extends EiaV2Transformer implements ResponseTransformer {

  private static final String CO2_UNIT_MARKER = "Carbon Dioxide";

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      LOGGER.warn("EIA CO2 Emissions: empty response for {}", context.getUrl());
      return "[]";
    }
    try {
      JsonNode data = extractDataArray(response);
      ArrayNode result = MAPPER.createArrayNode();
      int rowsSkipped = 0;

      for (JsonNode row : data) {
        String unit = getString(row, "unit");
        if (unit == null || !unit.contains(CO2_UNIT_MARKER)) {
          continue;
        }
        String msn = getString(row, "msn");
        String period = getString(row, "period");
        if (msn == null || period == null) {
          rowsSkipped++;
          continue;
        }
        int reportYear;
        try {
          reportYear = parseYear(period);
        } catch (NumberFormatException e) {
          rowsSkipped++;
          LOGGER.warn("EIA CO2 Emissions: skipping row with unparseable period '{}'", period);
          continue;
        }
        Integer month = parseMonth(period);
        if (month == null) {
          rowsSkipped++;
          continue;
        }

        ObjectNode out = MAPPER.createObjectNode();
        out.put("series_id", msn);
        putNullable(out, "series_description", getString(row, "seriesDescription"));
        putNullable(out, "units", unit);
        out.put("report_year", reportYear);
        out.put("report_month", month);
        Double value = getDouble(row, "value");
        if (value != null) {
          out.put("value", value);
        } else {
          out.putNull("value");
        }
        result.add(out);
      }

      if (rowsSkipped > 0) {
        LOGGER.warn("EIA CO2 Emissions: skipped {} row(s) missing msn/period", rowsSkipped);
      }
      LOGGER.debug("EIA CO2 Emissions: transformed {} records", result.size());
      return result.toString();
    } catch (Exception e) {
      throw new RuntimeException("EIA CO2 Emissions: failed to parse response for "
          + context.getUrl(), e);
    }
  }

  private static void putNullable(ObjectNode out, String field, String value) {
    if (value != null) {
      out.put(field, value);
    } else {
      out.putNull(field);
    }
  }
}
