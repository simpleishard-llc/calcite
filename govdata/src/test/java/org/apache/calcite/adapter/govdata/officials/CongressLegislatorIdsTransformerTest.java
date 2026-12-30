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

/** Tests for {@link CongressLegislatorIdsTransformer}. */
@Tag("unit")
class CongressLegislatorIdsTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static RequestContext context() {
    return RequestContext.builder()
        .url("https://unitedstates.github.io/congress-legislators/legislators-current.json")
        .dimensionValues(new HashMap<String, String>())
        .build();
  }

  @Test void emitsOneRowPerIdAndSplitsArrays() throws Exception {
    String body = "[{\"id\":{\"bioguide\":\"S000033\",\"fec\":[\"H8VT01016\",\"S4VT00033\"],"
        + "\"icpsr\":29147,\"govtrack\":400357,\"wikidata\":\"Q359442\",\"lis\":\"\"}}]";

    JsonNode rows = MAPPER.readTree(
        new CongressLegislatorIdsTransformer().transform(body, context()));

    assertEquals(5, rows.size());
    int fec = 0;
    for (JsonNode row : rows) {
      assertEquals("S000033", row.get("bioguide_id").asText());
      if ("fec".equals(row.get("id_type").asText())) {
        fec++;
      }
      if ("icpsr".equals(row.get("id_type").asText())) {
        assertEquals("29147", row.get("id_value").asText());
      }
    }
    assertEquals(2, fec);
  }

  @Test void failsInsteadOfEmittingNothing() {
    CongressLegislatorIdsTransformer transformer = new CongressLegislatorIdsTransformer();
    assertThrows(IllegalStateException.class, () -> transformer.transform("[]", context()));
    assertThrows(IllegalStateException.class,
        () -> transformer.transform("<html></html>", context()));
    assertThrows(IllegalStateException.class,
        () -> transformer.transform("[{\"id\":{\"fec\":[\"S1\"]}}]", context()));
  }
}
