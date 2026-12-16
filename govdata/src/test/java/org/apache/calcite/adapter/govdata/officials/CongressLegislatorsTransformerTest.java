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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link CongressLegislatorsTransformer}. */
@Tag("unit")
class CongressLegislatorsTransformerTest {

  private final RequestContext context = RequestContext.builder()
      .url("https://example.test/legislators-current.yaml")
      .build();

  @Test void oneRowPerPerson() throws Exception {
    String yaml = "- id:\n    bioguide: C000127\n"
        + "  name:\n    first: Maria\n    last: Cantwell\n"
        + "  bio:\n    birthday: '1958-10-13'\n    gender: F\n"
        + "  terms:\n  - type: sen\n"
        + "- id:\n    bioguide: X000001\n"
        + "  name:\n    first: No\n    last: Birthday\n"
        + "  bio:\n    gender: M\n";
    JsonNode rows = new ObjectMapper()
        .readTree(new CongressLegislatorsTransformer().transform(yaml, context));
    assertEquals(2, rows.size());
    assertEquals("C000127", rows.get(0).get("bioguide_id").asText());
    assertEquals("F", rows.get(0).get("gender").asText());
    assertEquals("1958-10-13", rows.get(0).get("birth_date").asText());
    assertTrue(rows.get(1).get("birth_date").isNull());
  }

  @Test void emptyResponseFails() {
    assertThrows(IllegalStateException.class,
        () -> new CongressLegislatorsTransformer().transform("", context));
  }
}
