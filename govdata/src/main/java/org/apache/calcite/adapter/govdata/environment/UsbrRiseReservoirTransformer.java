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
package org.apache.calcite.adapter.govdata.environment;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Maps a Bureau of Reclamation RISE {@code /rise/api/result} response (one catalog item, one
 * year) into {@code usbr_reservoir_conditions} rows. Each catalog item is one daily series of
 * one reservoir; the {@code item_id} partition value comes from the dimension, so only the
 * descriptive columns are emitted. An item id missing from {@link #ITEMS} throws: the schema
 * dimension and this map must be edited together.
 */
public class UsbrRiseReservoirTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** RISE catalog item id -> {reservoir, parameter, unit}. */
  private static final Map<Integer, String[]> ITEMS = new HashMap<>();

  static {
    ITEMS.put(6124, new String[] {"Lake Mead", "storage", "af"});
    ITEMS.put(6123, new String[] {"Lake Mead", "elevation", "ft"});
    ITEMS.put(6122, new String[] {"Lake Mead", "release", "af"});
    ITEMS.put(509, new String[] {"Lake Powell", "storage", "af"});
    ITEMS.put(508, new String[] {"Lake Powell", "elevation", "ft"});
    ITEMS.put(4288, new String[] {"Lake Powell", "inflow", "af"});
    ITEMS.put(4354, new String[] {"Lake Powell", "release", "af"});
  }

  @Override public String transform(String response, RequestContext context) {
    ArrayNode out = MAPPER.createArrayNode();
    if (response == null || response.isEmpty()) {
      return out.toString();
    }
    try {
      for (JsonNode rec : MAPPER.readTree(response).path("data")) {
        JsonNode a = rec.path("attributes");
        int itemId = a.path("itemId").asInt();
        String[] meta = ITEMS.get(itemId);
        if (meta == null) {
          throw new IllegalStateException("RISE: unmapped catalog item " + itemId);
        }
        if (a.path("result").isNull() || a.path("result").isMissingNode()) {
          continue;
        }
        ObjectNode row = MAPPER.createObjectNode();
        row.put("reservoir", meta[0]);
        row.put("location_id", a.path("locationId").asInt());
        row.put("parameter", meta[1]);
        row.put("unit", meta[2]);
        row.put("obs_date", a.path("dateTime").asText().substring(0, 10));
        row.put("value", a.path("result").asDouble());
        row.put("result_type", a.path("resultAttributes").path("resultType").asText());
        out.add(row);
      }
    } catch (IOException e) {
      throw new RuntimeException("RISE: unparseable response for " + context.getUrl(), e);
    }
    return out.toString();
  }
}
