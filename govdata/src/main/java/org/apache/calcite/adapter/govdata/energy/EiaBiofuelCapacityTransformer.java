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
 * Transforms EIA API v2 {@code petroleum/pnp/capbio} monthly rows (U.S. operable biofuels
 * production capacity, million gallons per year). The route's process label reads
 * "Biodiesel Production Capacity" on every row, including fuel ethanol, so the fuel is taken
 * from the product fields only.
 */
public class EiaBiofuelCapacityTransformer extends EiaV2Transformer
    implements ResponseTransformer {

  @Override public String transform(String response, RequestContext context) {
    try {
      JsonNode data = extractDataArray(response);
      ArrayNode result = MAPPER.createArrayNode();

      for (JsonNode row : data) {
        String period = getString(row, "period");

        ObjectNode out = result.addObject();
        out.put("period", period);
        out.put("year", parseYear(period));
        out.put("month", parseMonth(period));
        out.put("series_id", getString(row, "series"));
        out.put("fuel_code", getString(row, "product"));
        out.put("fuel_name", getString(row, "product-name"));
        out.put("capacity_million_gallons_per_year", getDouble(row, "value"));
        out.put("units", getString(row, "units"));
      }

      LOGGER.debug("EIA Biofuel Capacity: transformed {} records", result.size());
      return result.toString();

    } catch (Exception e) {
      throw new RuntimeException("EIA Biofuel Capacity: failed to parse response for "
          + context.getUrl(), e);
    }
  }
}
