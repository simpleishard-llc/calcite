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
 * Flattens EIA API v2 {@code international} rows (country-level petroleum production)
 * into one row per country, product and month.
 */
public class EiaInternationalProductionTransformer extends EiaV2Transformer
    implements ResponseTransformer {

  @Override
  public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      LOGGER.warn("EIA International: empty response for {}", context.getUrl());
      return "[]";
    }
    try {
      JsonNode data = extractDataArray(response);
      ArrayNode result = MAPPER.createArrayNode();
      int rowsSkipped = 0;
      for (JsonNode row : data) {
        String period = getString(row, "period");
        int year;
        try {
          year = parseYear(period);
        } catch (NumberFormatException e) {
          rowsSkipped++;
          LOGGER.warn("EIA International: skipping row with unparseable period '{}'", period);
          continue;
        }
        ObjectNode out = MAPPER.createObjectNode();
        out.put("production_year", year);
        putNullable(out, "production_month", parseMonth(period));
        putNullable(out, "country_code", getString(row, "countryRegionId"));
        putNullable(out, "country_name", getString(row, "countryRegionName"));
        putNullable(out, "region_type", getString(row, "countryRegionTypeName"));
        putNullable(out, "product_code", getString(row, "productId"));
        putNullable(out, "product_name", getString(row, "productName"));
        putNullable(out, "production_volume", getDouble(row, "value"));
        putNullable(out, "production_unit", getString(row, "unit"));
        putNullable(out, "data_flag", getString(row, "dataFlagDescription"));
        result.add(out);
      }
      if (rowsSkipped > 0) {
        LOGGER.warn("EIA International: skipped {} row(s) with unparseable period", rowsSkipped);
      }
      return result.toString();
    } catch (Exception e) {
      throw new RuntimeException("EIA International: failed to parse response for "
          + context.getUrl(), e);
    }
  }

  private static void putNullable(ObjectNode out, String name, Object value) {
    if (value == null) {
      out.putNull(name);
    } else if (value instanceof Integer) {
      out.put(name, (Integer) value);
    } else if (value instanceof Double) {
      out.put(name, (Double) value);
    } else {
      out.put(name, (String) value);
    }
  }
}
