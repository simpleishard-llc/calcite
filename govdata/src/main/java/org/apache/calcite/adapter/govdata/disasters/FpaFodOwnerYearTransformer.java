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
package org.apache.calcite.adapter.govdata.disasters;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseText;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Flattens the USFS FPA FOD ArcGIS statistics response (one request per fire year, grouped
 * server-side by {@code state, owner_descr}) into
 * {@code wildfire_occurrence_by_owner_year_fpa} rows.
 *
 * <p>The source spells a few records' state or owner in another letter case ({@code ok} beside
 * {@code OK}, {@code Private} beside {@code PRIVATE}), so both are upper-cased and the groups
 * that then coincide are summed.
 * A response flagged {@code exceededTransferLimit}, or one with no groups, is an error: every
 * year in the edition has fires, and the table is only correct when all groups are returned.
 */
public class FpaFodOwnerYearTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Override public String transform(String response, RequestContext context) {
    JsonNode root;
    try {
      root = MAPPER.readTree(response);
    } catch (IOException e) {
      throw new RuntimeException("FPA FOD statistics: response is not JSON: " + e.getMessage(), e);
    }
    JsonNode error = root.path("error");
    if (!error.isMissingNode() && !error.isNull()) {
      throw new RuntimeException("FPA FOD statistics: ArcGIS error: " + error);
    }
    if (root.path("exceededTransferLimit").asBoolean(false)) {
      throw new RuntimeException("FPA FOD statistics: response exceeded the server transfer "
          + "limit; groups would be missing");
    }
    JsonNode features = root.path("features");
    if (!features.isArray() || features.size() == 0) {
      throw new RuntimeException("FPA FOD statistics: no groups in response: "
          + ResponseText.printable(response.substring(0, Math.min(200, response.length()))));
    }
    String requested = context.getDimensionValues().get("fire_year");
    if (requested == null) {
      throw new RuntimeException("FPA FOD statistics: the request carries no fire_year");
    }
    int fireYear = Integer.parseInt(requested);
    Map<String, ObjectNode> rows = new LinkedHashMap<String, ObjectNode>();
    for (JsonNode feature : features) {
      JsonNode a = feature.path("attributes");
      String state = required(a, "state").asText().toUpperCase(Locale.ROOT);
      String fips = WfigsIncidentOwnerYearTransformer.STATE_FIPS.get(state);
      if (fips == null) {
        throw new RuntimeException("FPA FOD statistics: unknown state code '" + state + "'");
      }
      String owner = required(a, "owner_descr").asText().toUpperCase(Locale.ROOT);
      String key = state + '|' + owner;
      ObjectNode row = rows.get(key);
      if (row == null) {
        row = MAPPER.createObjectNode();
        row.put("fire_year", fireYear);
        row.put("state_abbr", state);
        row.put("state_fips", fips);
        row.put("owner_descr", owner);
        row.put("fire_count", 0);
        row.put("fire_size_acres", 0d);
        rows.put(key, row);
      }
      row.put("fire_count", row.get("fire_count").asInt() + required(a, "fire_count").asInt());
      row.put("fire_size_acres",
          row.get("fire_size_acres").asDouble() + required(a, "fire_size_acres").asDouble());
    }
    ArrayNode out = MAPPER.createArrayNode();
    out.addAll(rows.values());
    return out.toString();
  }

  private static JsonNode required(JsonNode attributes, String name) {
    JsonNode v = attributes.path(name);
    if (v.isMissingNode() || v.isNull()) {
      throw new RuntimeException("FPA FOD statistics: group has no '" + name + "': " + attributes);
    }
    return v;
  }
}
