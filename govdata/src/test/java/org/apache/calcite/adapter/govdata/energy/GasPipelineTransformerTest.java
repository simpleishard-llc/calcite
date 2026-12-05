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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link GasPipelineTransformer}. */
@Tag("unit")
class GasPipelineTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** One degree of arc on the mean-radius sphere, in meters. */
  private static final double DEGREE_M = 111195.08;

  private static JsonNode transform(String response) throws IOException {
    return MAPPER.readTree(new GasPipelineTransformer().transform(response, null));
  }

  @Test void lengthIsGroundDistanceNotWebMercator() throws IOException {
    // One degree of longitude at 60 N is half a degree of arc; Web Mercator would report a whole one.
    JsonNode row = transform("{\"features\":[{\"attributes\":{\"FID\":7,"
        + "\"TYPEPIPE\":\"Interstate\",\"Operator\":\"Op\",\"Status\":\"Operating\","
        + "\"Shape__Length\":222390.0},"
        + "\"geometry\":{\"paths\":[[[-150.0,60.0],[-149.0,60.0]]]}}]}").get(0);

    assertEquals(DEGREE_M / 2, row.get("length_m").asDouble(), 5.0);
    assertEquals(7, row.get("segment_id").asInt());
    assertEquals("LINESTRING (-150 60, -149 60)", row.get("geometry_wkt").asText());
  }

  @Test void lengthSumsEveryUsablePathWithoutBridgingThem() throws IOException {
    JsonNode row = transform("{\"features\":[{\"attributes\":{\"FID\":1},"
        + "\"geometry\":{\"paths\":[[[-90.0,30.0],[-90.0,31.0]],[[-80.0,40.0]],"
        + "[[-90.0,33.0],[-90.0,34.0],[-90.0,35.0]]]}}]}").get(0);

    assertEquals(3 * DEGREE_M, row.get("length_m").asDouble(), 5.0);
  }

  @Test void segmentWithoutGeometryHasNullLength() throws IOException {
    JsonNode row = transform(
        "{\"features\":[{\"attributes\":{\"FID\":2,\"Shape__Length\":10.0}}]}").get(0);

    assertTrue(row.get("length_m").isNull());
    assertTrue(row.get("geometry_wkt").isNull());
  }

  @Test void errorBodyFails() {
    assertThrows(IllegalStateException.class,
        () -> transform("{\"error\":{\"code\":400,\"message\":\"Invalid query\"}}"));
  }
}
