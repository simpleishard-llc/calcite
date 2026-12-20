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
 * Transforms EIA API v2 {@code coal/price-by-rank} rows (annual average coal price by
 * state or coal-producing region and coal rank). EIA publishes a non-numeric marker
 * (for example {@code w}, withheld to avoid disclosing company data) in place of the
 * price for some cells; the marker is kept in {@code price_note} and the price is null.
 */
public class EiaCoalPriceByRankTransformer extends EiaV2Transformer
    implements ResponseTransformer {

  @Override
  public String transform(String response, RequestContext context) {
    try {
      JsonNode data = extractDataArray(response);
      ArrayNode result = MAPPER.createArrayNode();

      for (JsonNode row : data) {
        String period = getString(row, "period");
        ObjectNode out = MAPPER.createObjectNode();
        out.put("year", parseYear(period));
        putText(out, "region_code", getString(row, "stateRegionId"));
        putText(out, "region_name", getString(row, "stateRegionDescription"));
        putText(out, "coal_rank_code", getString(row, "coalRankId"));
        putText(out, "coal_rank", getString(row, "coalRankDescription"));
        Double price = getDouble(row, "price");
        if (price != null) {
          out.put("price_dollars_per_short_ton", price);
          out.putNull("price_note");
        } else {
          out.putNull("price_dollars_per_short_ton");
          putText(out, "price_note", getString(row, "price"));
        }
        result.add(out);
      }

      LOGGER.debug("EIA Coal Price By Rank: transformed {} records", result.size());
      return result.toString();

    } catch (Exception e) {
      throw new RuntimeException("EIA Coal Price By Rank: failed to parse response for "
          + context.getUrl(), e);
    }
  }

  private static void putText(ObjectNode out, String key, String value) {
    if (value != null) {
      out.put(key, value);
    } else {
      out.putNull(key);
    }
  }
}
