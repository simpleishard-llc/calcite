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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * Transforms ArcGIS FeatureServer query responses into {@code gas_pipelines} rows.
 *
 * <p>Input: one page of Esri query JSON from
 * {@code Natural_Gas_Interstate_and_Intrastate_Pipelines_1/FeatureServer/0/query} (source is EIA,
 * mirrored under Esri's Federal_User_Community org, "checked monthly for updates" per the item's
 * own listing). The query requests {@code outSR=4326} so {@code geometry.paths} are already WGS84
 * degrees; {@link EsriPolylineGeometryConverter} converts them to WKT. Called once per page by
 * {@code HttpSource}'s OFFSET pagination.
 * <pre>
 * {
 *   "features": [
 *     {
 *       "attributes": {
 *         "FID": 1, "TYPEPIPE": "Interstate", "Operator": "...",
 *         "Status": "Operating"
 *       },
 *       "geometry": { "paths": [ [ [x, y], [x, y], ... ] ] }
 *     }
 *   ]
 * }
 * </pre>
 *
 * <p>Output: JSON array string with columns matching the {@code gas_pipelines} schema.
 * {@code length_m} is the great-circle length of the WGS84 paths: the layer's own length field
 * is measured in its native Web Mercator projection, which stretches distance by the secant of
 * the latitude.
 */
public class GasPipelineTransformer implements ResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(GasPipelineTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Override public String transform(String response, RequestContext context) {
    try {
      JsonNode root = MAPPER.readTree(response);
      JsonNode features = root.path("features");
      if (!features.isArray()) {
        // ArcGIS reports query failures as HTTP 200 with an "error" body.
        throw new IllegalStateException(
            "gas_pipelines: no 'features' array in ArcGIS response: " + root.path("error"));
      }

      ArrayNode result = MAPPER.createArrayNode();
      for (JsonNode feature : features) {
        JsonNode attrs = feature.path("attributes");
        JsonNode geometry = feature.path("geometry");
        ObjectNode row = result.addObject();
        row.put("segment_id", intOrNull(attrs, "FID"));
        row.put("pipeline_type", textOrNull(attrs, "TYPEPIPE"));
        row.put("operator", textOrNull(attrs, "Operator"));
        row.put("status", textOrNull(attrs, "Status"));
        row.put("length_m", EsriPolylineGeometryConverter.lengthMeters(geometry));
        row.put("geometry_wkt", EsriPolylineGeometryConverter.convert(geometry));
      }

      LOGGER.debug("gas_pipelines: transformed {} features", result.size());
      return MAPPER.writeValueAsString(result);
    } catch (IOException e) {
      throw new IllegalStateException("gas_pipelines: unreadable ArcGIS response", e);
    }
  }

  private String textOrNull(JsonNode node, String field) {
    JsonNode val = node.path(field);
    return val.isNull() || val.isMissingNode() ? null : val.asText(null);
  }

  private Integer intOrNull(JsonNode node, String field) {
    JsonNode val = node.path(field);
    if (val.isNull() || val.isMissingNode()) {
      return null;
    }
    return val.asInt();
  }
}
