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

/**
 * Transforms NRCS AWDB REST API (wcc.sc.egov.usda.gov/awdbRestApi) responses for the Bureau of
 * Reclamation ("BOR") reservoir network into flat JSON rows. One class serves two tables,
 * selected by the {@code type} dimension:
 *
 * <ul>
 *   <li>{@code bor_reservoir_station}: {@code /stations} list, one row per reservoir station
 *       that reports reservoir storage (element RESC).</li>
 *   <li>{@code bor_reservoir_storage}: {@code /data} for RESC (reservoir storage, acre-feet),
 *       DAILY duration, one state and one calendar year per request. One row per station-day.</li>
 * </ul>
 */
public class BorReservoirTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String STORAGE_UNIT = "ac_ft";

  @Override public String transform(String response, RequestContext context) {
    String type = context.getDimensionValues().get("type");
    if (type == null) {
      throw new IllegalStateException("BOR reservoirs: type dimension missing for "
          + context.getUrl());
    }
    JsonNode root;
    try {
      root = MAPPER.readTree(response);
    } catch (IOException e) {
      throw new RuntimeException("BOR reservoirs: unparseable response for " + context.getUrl(), e);
    }
    if (root == null || !root.isArray()) {
      throw new IllegalStateException("BOR reservoirs: expected a JSON array from "
          + context.getUrl());
    }
    if ("bor_reservoir_station".equals(type)) {
      return stations(root).toString();
    }
    if ("bor_reservoir_storage".equals(type)) {
      return storage(root, context.getDimensionValues().get("state_abbr")).toString();
    }
    throw new IllegalStateException("BOR reservoirs: unknown type " + type);
  }

  private static ArrayNode stations(JsonNode root) {
    ArrayNode out = MAPPER.createArrayNode();
    for (JsonNode s : root) {
      ObjectNode row = MAPPER.createObjectNode();
      row.put("station_id", s.path("stationTriplet").asText());
      row.put("station_code", s.path("stationId").asText());
      row.put("state_abbr", s.path("stateCode").asText());
      row.put("station_name", s.path("name").asText());
      putText(row, "county_name", s.path("countyName"));
      String huc = s.path("huc").asText(null);
      putString(row, "huc12", huc);
      putString(row, "huc8", huc != null && huc.length() >= 8 ? huc.substring(0, 8) : null);
      putString(row, "huc6", huc != null && huc.length() >= 6 ? huc.substring(0, 6) : null);
      putNumber(row, "elevation_ft", s.path("elevation"));
      putNumber(row, "latitude", s.path("latitude"));
      putNumber(row, "longitude", s.path("longitude"));
      putDate(row, "begin_date", s.path("beginDate"));
      putDate(row, "end_date", s.path("endDate"));
      out.add(row);
    }
    return out;
  }

  private static ArrayNode storage(JsonNode root, String state) {
    ArrayNode out = MAPPER.createArrayNode();
    for (JsonNode station : root) {
      String triplet = station.path("stationTriplet").asText();
      for (JsonNode element : station.path("data")) {
        String code = element.path("stationElement").path("elementCode").asText();
        if (!"RESC".equals(code)) {
          throw new IllegalStateException("BOR reservoirs: unexpected element " + code
              + " for " + triplet);
        }
        String unit = element.path("stationElement").path("storedUnitCode").asText();
        if (!STORAGE_UNIT.equals(unit)) {
          throw new IllegalStateException("BOR reservoirs: unexpected unit " + unit
              + " for " + triplet);
        }
        for (JsonNode v : element.path("values")) {
          if (v.path("value").isMissingNode() || v.path("value").isNull()) {
            continue;
          }
          String date = v.path("date").asText();
          ObjectNode row = MAPPER.createObjectNode();
          row.put("station_id", triplet);
          row.put("state_abbr", state);
          row.put("date", date);
          row.put("year", Integer.parseInt(date.substring(0, 4)));
          row.put("storage_af", v.path("value").asDouble());
          out.add(row);
        }
      }
    }
    return out;
  }

  private static void putText(ObjectNode row, String col, JsonNode v) {
    putString(row, col, v.isMissingNode() || v.isNull() ? null : v.asText());
  }

  private static void putString(ObjectNode row, String col, String v) {
    if (v == null) {
      row.putNull(col);
    } else {
      row.put(col, v);
    }
  }

  private static void putNumber(ObjectNode row, String col, JsonNode v) {
    if (v.isMissingNode() || v.isNull()) {
      row.putNull(col);
    } else {
      row.put(col, v.asDouble());
    }
  }

  /** "1965-10-01 00:00" becomes "1965-10-01"; the 2100-01-01 open-end sentinel becomes null. */
  private static void putDate(ObjectNode row, String col, JsonNode v) {
    if (v.isMissingNode() || v.isNull()) {
      row.putNull(col);
      return;
    }
    String d = v.asText().substring(0, 10);
    if (d.startsWith("2100-")) {
      row.putNull(col);
    } else {
      row.put(col, d);
    }
  }
}
