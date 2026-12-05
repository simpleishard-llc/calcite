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
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Transforms ArcGIS FeatureServer query pages of the HIFLD electric power transmission line
 * layer into {@code electric_transmission_lines} rows.
 *
 * <p>The query requests {@code outSR=4326}, so {@code geometry.paths} are WGS84 degrees.
 * {@code length_m} is the great-circle length of those paths: the layer's own length field is
 * measured in its native Web Mercator projection, which stretches distance by the secant of the
 * latitude. The source marks an unreported voltage with {@value #VOLTAGE_NOT_REPORTED}, which
 * becomes null; its string categories (including {@code NOT AVAILABLE}) are kept as published.
 */
public class TransmissionLineTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Source sentinel for an unreported {@code VOLTAGE}. */
  static final int VOLTAGE_NOT_REPORTED = -999999;

  /** IUGG mean Earth radius in meters. */
  private static final double EARTH_RADIUS_M = 6371008.8;

  @Override public String transform(String response, RequestContext context) {
    try {
      JsonNode root = MAPPER.readTree(response);
      JsonNode features = root.path("features");
      if (!features.isArray()) {
        // ArcGIS reports query failures as HTTP 200 with an "error" body.
        throw new IllegalStateException("electric_transmission_lines: no 'features' array in "
            + "ArcGIS response: " + root.path("error"));
      }

      ArrayNode result = MAPPER.createArrayNode();
      for (JsonNode feature : features) {
        JsonNode attrs = feature.path("attributes");
        JsonNode geometry = feature.path("geometry");
        ObjectNode row = result.addObject();
        row.put("line_id", textOrNull(attrs, "ID"));
        row.put("line_type", textOrNull(attrs, "TYPE"));
        row.put("status", textOrNull(attrs, "STATUS"));
        row.put("owner", textOrNull(attrs, "OWNER"));
        row.put("voltage_kv", voltageOrNull(attrs));
        row.put("volt_class", textOrNull(attrs, "VOLT_CLASS"));
        row.put("voltage_inferred", textOrNull(attrs, "INFERRED"));
        row.put("substation_1", textOrNull(attrs, "SUB_1"));
        row.put("substation_2", textOrNull(attrs, "SUB_2"));
        row.put("source_date", dateOrNull(attrs, "SOURCEDATE"));
        row.put("validation_date", dateOrNull(attrs, "VAL_DATE"));
        row.put("length_m", lengthMeters(geometry));
        row.put("geometry_wkt", EsriPolylineGeometryConverter.convert(geometry));
      }
      return MAPPER.writeValueAsString(result);
    } catch (IOException e) {
      throw new IllegalStateException("electric_transmission_lines: unreadable ArcGIS response", e);
    }
  }

  /** Great-circle length of all paths, or null when the feature has no usable path. */
  static Double lengthMeters(JsonNode geometry) {
    double total = 0;
    boolean measured = false;
    for (JsonNode path : geometry.path("paths")) {
      for (int i = 1; i < path.size(); i++) {
        JsonNode a = path.get(i - 1);
        JsonNode b = path.get(i);
        total += haversineMeters(a.get(0).asDouble(), a.get(1).asDouble(),
            b.get(0).asDouble(), b.get(1).asDouble());
        measured = true;
      }
    }
    return measured ? total : null;
  }

  private static double haversineMeters(double lon1, double lat1, double lon2, double lat2) {
    double sinLat = Math.sin(Math.toRadians(lat2 - lat1) / 2);
    double sinLon = Math.sin(Math.toRadians(lon2 - lon1) / 2);
    double h = sinLat * sinLat
        + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * sinLon * sinLon;
    return 2 * EARTH_RADIUS_M * Math.asin(Math.sqrt(h));
  }

  private static String textOrNull(JsonNode node, String field) {
    JsonNode val = node.path(field);
    return val.isNull() || val.isMissingNode() ? null : val.asText();
  }

  private static Double voltageOrNull(JsonNode attrs) {
    JsonNode val = attrs.path("VOLTAGE");
    if (val.isNull() || val.isMissingNode() || val.asDouble() == VOLTAGE_NOT_REPORTED) {
      return null;
    }
    return val.asDouble();
  }

  /** Converts an Esri epoch-millisecond date into {@code yyyy-MM-dd} (UTC). */
  private static String dateOrNull(JsonNode node, String field) {
    JsonNode val = node.path(field);
    if (val.isNull() || val.isMissingNode()) {
      return null;
    }
    return Instant.ofEpochMilli(val.asLong()).atZone(ZoneOffset.UTC).toLocalDate().toString();
  }
}
