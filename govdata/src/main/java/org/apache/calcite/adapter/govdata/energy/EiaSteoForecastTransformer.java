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
 * Maps the EIA Short-Term Energy Outlook headline series (crude and liquids production, LNG
 * exports, natural gas, spot and retail prices, world and OPEC supply) into
 * {@code eia_steo_forecast} rows. The series run from history through the 18-month projection
 * horizon; the response carries no flag separating the two and no release date, so the table
 * holds the latest release as published.
 */
public class EiaSteoForecastTransformer extends EiaV2Transformer
    implements ResponseTransformer {

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      LOGGER.warn("EIA STEO forecast: empty response for {}", context.getUrl());
      return "[]";
    }
    try {
      JsonNode data = extractDataArray(response);
      ArrayNode result = MAPPER.createArrayNode();
      int rowsSkipped = 0;

      for (JsonNode row : data) {
        String seriesId = getString(row, "seriesId");
        String period = getString(row, "period");
        Integer month = period == null ? null : parseMonth(period);
        if (seriesId == null || period == null || month == null) {
          rowsSkipped++;
          continue;
        }
        int reportYear;
        try {
          reportYear = parseYear(period);
        } catch (NumberFormatException e) {
          rowsSkipped++;
          continue;
        }
        ObjectNode out = MAPPER.createObjectNode();
        out.put("series_id", seriesId);
        String desc = getString(row, "seriesDescription");
        if (desc != null) {
          out.put("series_description", desc);
        } else {
          out.putNull("series_description");
        }
        String unit = getString(row, "unit");
        if (unit != null) {
          out.put("units", unit);
        } else {
          out.putNull("units");
        }
        out.put("period", period);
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
        LOGGER.warn("EIA STEO forecast: skipped {} row(s) missing seriesId/period", rowsSkipped);
      }
      return result.toString();
    } catch (Exception e) {
      throw new RuntimeException("EIA STEO forecast: failed to parse response for "
          + context.getUrl(), e);
    }
  }
}
