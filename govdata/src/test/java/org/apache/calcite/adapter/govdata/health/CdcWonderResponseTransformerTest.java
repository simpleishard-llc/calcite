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
package org.apache.calcite.adapter.govdata.health;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Covers label whitespace in CDC WONDER {@code <data-table>} responses, using cells shaped
 * like the live D158 and D157 responses.
 */
@Tag("unit")
class CdcWonderResponseTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Test void trimsPaddedYearLabelOnEveryRow() throws Exception {
    String xml = "<page><data-table>"
        + "<r><c l=\"2024 \"/><c l=\"Certain infections\" cd=\"A00-A09 \"/>"
        + "<c v=\"1,234\"/><c v=\"340,110,988\"/><c v=\"0.4\"/></r>"
        + "</data-table></page>";

    JsonNode rows = MAPPER.readTree(
        new CdcWonderCauseOfDeathResponseTransformer().transform(xml, null));

    assertEquals(1, rows.size());
    assertEquals("2024", rows.get(0).get("year").asText());
    assertEquals("A00-A09", rows.get(0).get("icd_subchapter_code").asText());
    assertEquals("1234", rows.get(0).get("deaths").asText());
  }

  @Test void trimsCarriedForwardYearLabel() throws Exception {
    String xml = "<page><data-table>"
        + "<r><c l=\"2024 \" r=\"2\"/><c l=\"Cause one\"/>"
        + "<c v=\"10\"/><c v=\"100\"/><c v=\"1.0\"/></r>"
        + "<r><c l=\"Cause two\"/><c v=\"20\"/><c v=\"100\"/><c v=\"2.0\"/></r>"
        + "</data-table></page>";

    JsonNode rows = MAPPER.readTree(
        new CdcWonderMultipleCauseOfDeathResponseTransformer().transform(xml, null));

    assertEquals(2, rows.size());
    assertEquals("2024", rows.get(0).get("year").asText());
    assertEquals("2024", rows.get(1).get("year").asText());
    assertEquals("Cause two", rows.get(1).get("cause").asText());
  }
}
