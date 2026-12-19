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
package org.apache.calcite.adapter.govdata.housing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link HudIncomeLimitsTransformer}. */
@Tag("unit")
class HudIncomeLimitsTransformerTest {

  private static JsonNode row(String body) throws Exception {
    return new ObjectMapper()
        .readTree(new HudIncomeLimitsTransformer().transform(body, null))
        .get(0);
  }

  @Test void lowercaseStateCodeIsUpperCased() throws Exception {
    JsonNode row = row("{\"data\":{\"statecode\":\"fl\",\"stateID\":\"12\"}}");
    assertEquals("FL", row.get("state_abbr").asText());
    assertEquals("12", row.get("state_fips").asText());
  }

  @Test void missingStateCodeStaysNull() throws Exception {
    assertTrue(row("{\"data\":{\"stateID\":1}}").get("state_abbr").isNull());
  }
}
