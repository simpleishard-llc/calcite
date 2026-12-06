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
package org.apache.calcite.adapter.govdata.transport;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transforms the FAA ADDS {@code DesignatedPoints} ArcGIS FeatureServer (the current NASR
 * FIX_BASE cycle: named waypoints, reporting points and other designated fixes) into
 * {@code faa_nav_fixes} rows. Called once per page by the framework OFFSET paginator; it flattens
 * {@code features[].attributes} and converts the NASR degree-minute-second coordinate text
 * ({@code 42-12-06.790N}) to signed decimal degrees.
 */
public class FaaNavFixesTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Pattern DMS =
      Pattern.compile("^(\\d{1,3})-(\\d{1,2})-(\\d{1,2}(?:\\.\\d+)?)([NSEW])$");

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      throw new RuntimeException("faa_nav_fixes: empty response from FAA ADDS ArcGIS");
    }
    try {
      JsonNode root = MAPPER.readTree(response);
      JsonNode error = root.path("error");
      if (!error.isMissingNode() && !error.isNull()) {
        throw new RuntimeException("FAA ADDS ArcGIS error: " + error.toString());
      }
      JsonNode features = root.path("features");
      if (!features.isArray()) {
        throw new RuntimeException("faa_nav_fixes: no 'features' array in ArcGIS response");
      }
      ArrayNode result = MAPPER.createArrayNode();
      for (JsonNode feature : features) {
        JsonNode a = feature.path("attributes");
        ObjectNode row = MAPPER.createObjectNode();
        putText(row, "fix_id", a, "IDENT");
        putText(row, "fix_type_code", a, "TYPE_CODE");
        putText(row, "state_name", a, "STATE");
        putText(row, "country_name", a, "COUNTRY");
        putText(row, "latitude_dms", a, "LATITUDE");
        putText(row, "longitude_dms", a, "LONGITUDE");
        putDecimal(row, "latitude", a, "LATITUDE");
        putDecimal(row, "longitude", a, "LONGITUDE");
        putText(row, "military_code", a, "MIL_CODE");
        putText(row, "reporting_atc_code", a, "REPATC");
        putText(row, "chart_structures", a, "STRUCTURE");
        putText(row, "reference_facility", a, "REFFAC");
        putText(row, "remarks", a, "REMARKS");
        putDouble(row, "magnetic_variation_deg", a, "MAGVAR");
        putInt(row, "onshore_flag", a, "ONSHORE");
        putInt(row, "alaska_low_flag", a, "AK_LOW");
        putInt(row, "alaska_high_flag", a, "AK_HIGH");
        putInt(row, "us_low_flag", a, "US_LOW");
        putInt(row, "us_high_flag", a, "US_HIGH");
        putInt(row, "us_area_flag", a, "US_AREA");
        putInt(row, "pacific_flag", a, "PACIFIC");
        result.add(row);
      }
      return MAPPER.writeValueAsString(result);
    } catch (RuntimeException e) {
      throw e;
    } catch (Exception e) {
      throw new RuntimeException("faa_nav_fixes transform failed", e);
    }
  }

  /** Converts NASR DMS text to signed decimal degrees; unparseable text is an error. */
  static double parseDms(String text) {
    Matcher m = DMS.matcher(text.trim());
    if (!m.matches()) {
      throw new RuntimeException("faa_nav_fixes: unparseable coordinate '" + text + "'");
    }
    double deg = Integer.parseInt(m.group(1)) + Integer.parseInt(m.group(2)) / 60.0
        + Double.parseDouble(m.group(3)) / 3600.0;
    String h = m.group(4);
    return "S".equals(h) || "W".equals(h) ? -deg : deg;
  }

  private static void putDecimal(ObjectNode row, String col, JsonNode a, String field) {
    JsonNode v = a.path(field);
    if (v.isNull() || v.isMissingNode() || v.asText().trim().isEmpty()) {
      row.putNull(col);
    } else {
      row.put(col, parseDms(v.asText()));
    }
  }

  private static void putText(ObjectNode row, String col, JsonNode a, String field) {
    JsonNode v = a.path(field);
    String s = v.isNull() || v.isMissingNode() ? "" : v.asText().trim();
    if (s.isEmpty() || "||".equals(s.replace(" ", ""))) {
      row.putNull(col);
    } else {
      row.put(col, s);
    }
  }

  private static void putDouble(ObjectNode row, String col, JsonNode a, String field) {
    JsonNode v = a.path(field);
    if (v.isNumber()) {
      row.put(col, v.asDouble());
    } else {
      row.putNull(col);
    }
  }

  private static void putInt(ObjectNode row, String col, JsonNode a, String field) {
    JsonNode v = a.path(field);
    if (v.isNumber()) {
      row.put(col, v.asInt());
    } else {
      row.putNull(col);
    }
  }
}
