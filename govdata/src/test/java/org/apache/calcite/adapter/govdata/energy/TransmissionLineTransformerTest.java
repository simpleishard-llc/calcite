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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link TransmissionLineTransformer}. */
@Tag("unit")
class TransmissionLineTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static JsonNode transform(String response) throws Exception {
    return MAPPER.readTree(new TransmissionLineTransformer().transform(response, null));
  }

  @Test void mapsAttributesAndMeasuresGreatCircleLength() throws Exception {
    // One degree of latitude is about 111.195 km on the mean sphere, at any longitude.
    JsonNode row = transform("{\"features\":[{\"attributes\":{\"ID\":\"100170\","
        + "\"TYPE\":\"AC; OVERHEAD\",\"STATUS\":\"IN SERVICE\",\"OWNER\":\"APPALACHIAN POWER CO\","
        + "\"VOLTAGE\":765,\"VOLT_CLASS\":\"735 AND ABOVE\",\"INFERRED\":\"N\","
        + "\"SUB_1\":\"A\",\"SUB_2\":\"B\",\"SOURCEDATE\":1727308800000,\"VAL_DATE\":null},"
        + "\"geometry\":{\"paths\":[[[-80.0,37.0],[-80.0,38.0]]]}}]}").get(0);
    assertEquals("100170", row.get("line_id").asText());
    assertEquals(765.0, row.get("voltage_kv").asDouble(), 0.0);
    assertEquals("2024-09-26", row.get("source_date").asText());
    assertTrue(row.get("validation_date").isNull());
    assertEquals(111195.0, row.get("length_m").asDouble(), 1.0);
    assertEquals("LINESTRING (-80 37, -80 38)", row.get("geometry_wkt").asText());
  }

  @Test void unreportedVoltageIsNullAndCategoryStaysAsPublished() throws Exception {
    JsonNode row = transform("{\"features\":[{\"attributes\":{\"ID\":\"1\",\"VOLTAGE\":-999999,"
        + "\"VOLT_CLASS\":\"NOT AVAILABLE\"},\"geometry\":{\"paths\":"
        + "[[[-80.0,37.0],[-80.0,37.5]],[[-80.0,38.0],[-80.0,38.5]]]}}]}").get(0);
    assertTrue(row.get("voltage_kv").isNull());
    assertEquals("NOT AVAILABLE", row.get("volt_class").asText());
    // Two half-degree parts; the gap between them is not part of the line.
    assertEquals(111195.0, row.get("length_m").asDouble(), 1.0);
  }

  @Test void errorBodyFails() {
    assertThrows(IllegalStateException.class,
        () -> transform("{\"error\":{\"code\":400,\"message\":\"Invalid URL\"}}"));
  }
}
