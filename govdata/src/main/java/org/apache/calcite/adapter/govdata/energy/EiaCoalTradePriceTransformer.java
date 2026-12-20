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
 * Transforms EIA API v2 {@code coal/exports-imports-quantity-price} quarterly rows into
 * one row per (quarter, direction, coal type, partner country, customs district), with the
 * quantity in short tons and the average price in dollars per short ton.
 */
public class EiaCoalTradePriceTransformer extends EiaV2Transformer
    implements ResponseTransformer {

  @Override
  public String transform(String response, RequestContext context) {
    try {
      JsonNode data = extractDataArray(response);
      ArrayNode result = MAPPER.createArrayNode();

      for (JsonNode row : data) {
        String period = getString(row, "period");
        ObjectNode out = MAPPER.createObjectNode();
        putText(out, "period", period);
        out.put("year", parseYear(period));
        out.put("quarter", parseQuarter(period));
        putText(out, "direction", direction(getString(row, "exportImportType")));
        putText(out, "coal_type_code", getString(row, "coalRankId"));
        putText(out, "coal_type", getString(row, "coalRankDescription"));
        putText(out, "country_code", getString(row, "countryId"));
        putText(out, "country_name", getString(row, "countryDescription"));
        putText(out, "customs_district_code", getString(row, "customsDistrictId"));
        putText(out, "customs_district", getString(row, "customsDistrictDescription"));
        Long quantity = getLong(row, "quantity");
        if (quantity != null) {
          out.put("quantity_short_tons", quantity);
        } else {
          out.putNull("quantity_short_tons");
        }
        Double price = getDouble(row, "price");
        if (price != null) {
          out.put("price_dollars_per_short_ton", price);
        } else {
          out.putNull("price_dollars_per_short_ton");
        }
        result.add(out);
      }

      LOGGER.debug("EIA Coal Trade Price: transformed {} records", result.size());
      return result.toString();

    } catch (Exception e) {
      throw new RuntimeException("EIA Coal Trade Price: failed to parse response for "
          + context.getUrl(), e);
    }
  }

  /** Quarter number from an EIA period such as {@code 2022-Q2}. */
  static int parseQuarter(String period) {
    if (period == null || !period.matches("\\d{4}-Q[1-4]")) {
      throw new IllegalStateException("EIA Coal Trade Price: unexpected period " + period);
    }
    return Integer.parseInt(period.substring(6));
  }

  static String direction(String exportImportType) {
    if ("Exports".equals(exportImportType)) {
      return "export";
    }
    if ("Imports".equals(exportImportType)) {
      return "import";
    }
    throw new IllegalStateException(
        "EIA Coal Trade Price: unexpected exportImportType " + exportImportType);
  }

  private static void putText(ObjectNode out, String key, String value) {
    if (value != null) {
      out.put(key, value);
    } else {
      out.putNull(key);
    }
  }
}
