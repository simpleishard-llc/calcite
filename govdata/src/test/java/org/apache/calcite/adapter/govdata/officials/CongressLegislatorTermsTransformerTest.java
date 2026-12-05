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
package org.apache.calcite.adapter.govdata.officials;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link CongressLegislatorTermsTransformer}. */
@Tag("unit")
class CongressLegislatorTermsTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static RequestContext context() {
    return RequestContext.builder()
        .url("https://unitedstates.github.io/congress-legislators/legislators-historical.json")
        .dimensionValues(new HashMap<String, String>())
        .build();
  }

  @Test void emitsOneRowPerTermWithChamberAndUnknownDistrictNull() throws Exception {
    String body = "[{\"id\":{\"bioguide\":\"X000001\"},"
        + "\"name\":{\"first\":\"Ann\",\"last\":\"Lee\"},"
        + "\"bio\":{\"gender\":\"F\"},"
        + "\"terms\":["
        + "{\"type\":\"rep\",\"start\":\"1789-03-04\",\"end\":\"1791-03-03\","
        + "\"state\":\"VA\",\"district\":-1,\"party\":\"Federalist\"},"
        + "{\"type\":\"sen\",\"start\":\"1791-03-04\",\"end\":\"1797-03-03\","
        + "\"state\":\"VA\",\"class\":2,\"how\":\"appointment\"}]}]";

    JsonNode rows = MAPPER.readTree(
        new CongressLegislatorTermsTransformer().transform(body, context()));

    assertEquals(2, rows.size());
    assertEquals("House", rows.get(0).get("chamber").asText());
    assertTrue(rows.get(0).get("district").isNull());
    assertTrue(rows.get(0).get("birth_date").isNull());
    assertEquals(1, rows.get(0).get("term_number").asInt());
    assertEquals("Senate", rows.get(1).get("chamber").asText());
    assertEquals(2, rows.get(1).get("senate_class").asInt());
    assertEquals("appointment", rows.get(1).get("how_seated").asText());
    assertTrue(rows.get(1).get("party").isNull());
  }

  @Test void failsInsteadOfEmittingNothing() {
    CongressLegislatorTermsTransformer transformer = new CongressLegislatorTermsTransformer();
    assertThrows(IllegalStateException.class, () -> transformer.transform("[]", context()));
    assertThrows(IllegalStateException.class,
        () -> transformer.transform("<html></html>", context()));
  }
}
