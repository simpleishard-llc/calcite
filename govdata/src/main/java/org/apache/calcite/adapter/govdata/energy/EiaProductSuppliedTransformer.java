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
 * Shared transformer for the EIA API v2 petroleum/cons product-supplied routes
 * (weekly wpsup and monthly psup). Product supplied is EIA's measure of U.S.
 * petroleum consumption: production plus imports minus stock change minus exports.
 *
 * <p>Both routes return the same row shape; the subclasses differ only in how the
 * period is split into columns.
 */
public abstract class EiaProductSuppliedTransformer extends EiaV2Transformer
    implements ResponseTransformer {

  /** Label used in log messages. */
  protected abstract String label();

  /** True for the monthly route (period YYYY-MM), false for weekly (YYYY-MM-DD). */
  protected abstract boolean monthly();

  @Override
  public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      LOGGER.warn("{}: empty response for {}", label(), context.getUrl());
      return "[]";
    }

    try {
      JsonNode data = extractDataArray(response);
      ArrayNode result = MAPPER.createArrayNode();
      int rowsSkipped = 0;

      for (JsonNode row : data) {
        String period = getString(row, "period");
        int reportYear;
        try {
          reportYear = parseYear(period);
        } catch (NumberFormatException e) {
          rowsSkipped++;
          LOGGER.warn("{}: skipping row with unparseable period '{}'", label(), period);
          continue;
        }
        ObjectNode out = MAPPER.createObjectNode();

        if (monthly()) {
          out.put("report_year", reportYear);
          Integer month = parseMonth(period);
          if (month != null) {
            out.put("report_month", month);
          } else {
            out.putNull("report_month");
          }
        } else {
          String date = parseDate(period);
          if (date != null) {
            out.put("report_date", date);
          } else {
            out.putNull("report_date");
          }
          out.put("report_year", reportYear);
        }

        putString(out, "eia_area_code", getString(row, "duoarea", "area"));
        putString(out, "padd", getString(row, "area-name"));
        putString(out, "product_code", getString(row, "product"));
        putString(out, "product", getString(row, "product-name"));
        putString(out, "process_code", getString(row, "process"));
        putString(out, "process_name", getString(row, "process-name"));
        putString(out, "series_id", getString(row, "series"));
        putString(out, "series_description", getString(row, "series-description"));
        putString(out, "units", getString(row, "units"));

        Double value = getDouble(row, "value");
        if (value != null) {
          out.put("value", value);
        } else {
          out.putNull("value");
        }

        result.add(out);
      }

      if (rowsSkipped > 0) {
        LOGGER.warn("{}: skipped {} row(s) with unparseable period", label(), rowsSkipped);
      }
      LOGGER.debug("{}: transformed {} records", label(), result.size());
      return result.toString();

    } catch (Exception e) {
      throw new RuntimeException(label() + ": failed to parse response for " + context.getUrl(), e);
    }
  }

  private static void putString(ObjectNode out, String field, String value) {
    if (value != null) {
      out.put(field, value);
    } else {
      out.putNull(field);
    }
  }
}
