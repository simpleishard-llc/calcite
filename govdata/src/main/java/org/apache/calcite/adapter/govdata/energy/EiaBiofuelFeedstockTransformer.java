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
 * Transforms EIA API v2 {@code petroleum/pnp/feedbiofuel} monthly rows (U.S. feedstock inputs
 * to biofuels production, million pounds). EIA splits soybean, canola and corn oil into a
 * total series plus biodiesel-plant and renewable-diesel-plant series; {@code plant_type}
 * says which. A null value is a month EIA publishes without a figure.
 */
public class EiaBiofuelFeedstockTransformer extends EiaV2Transformer
    implements ResponseTransformer {

  @Override public String transform(String response, RequestContext context) {
    try {
      JsonNode data = extractDataArray(response);
      ArrayNode result = MAPPER.createArrayNode();

      for (JsonNode row : data) {
        String period = getString(row, "period");
        String product = getString(row, "product");

        ObjectNode out = result.addObject();
        out.put("period", period);
        out.put("year", parseYear(period));
        out.put("month", parseMonth(period));
        out.put("series_id", getString(row, "series"));
        out.put("series_description", getString(row, "series-description"));
        out.put("feedstock_code", product);
        out.put("feedstock_name", trim(getString(row, "product-name")));
        out.put("plant_type", plantType(product));
        out.put("input_million_pounds", getDouble(row, "value"));
        out.put("units", getString(row, "units"));
      }

      LOGGER.debug("EIA Biofuel Feedstocks: transformed {} records", result.size());
      return result.toString();

    } catch (Exception e) {
      throw new RuntimeException("EIA Biofuel Feedstocks: failed to parse response for "
          + context.getUrl(), e);
    }
  }

  private static String trim(String value) {
    return value == null ? null : value.trim();
  }

  /** The plant type a feedstock product code is restricted to, or {@code all}. */
  static String plantType(String product) {
    if (product == null) {
      return null;
    }
    switch (product) {
    case "EPOOBDSOD": case "EPOOBDCOD": case "EPOOBDCNOD":
      return "biodiesel";
    case "EPOOBDSOR": case "EPOOBDCOR": case "EPOOBDCNOR":
      return "renewable_diesel";
    default:
      return "all";
    }
  }
}
