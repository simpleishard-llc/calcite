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
package org.apache.calcite.adapter.govdata.census;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the 2024 Afghan line shift handling of {@link AcsAsianGroupsTransformer}. */
@Tag("unit")
class AcsAsianGroupsTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Builds a row whose line N of table T has estimate N (so a shift is visible). */
  private static String row(String table, int lines) {
    StringBuilder sb = new StringBuilder("{");
    for (int i = 1; i <= lines; i++) {
      sb.append(String.format("\"%s_%03dE\":\"%d\",\"%s_%03dM\":\"%d\",", table, i, i, table, i, i * 10));
    }
    return sb.append("\"NAME\":\"x\"}").toString();
  }

  @Test void layoutBefore2024IsUnchangedAndAfghanIsNull() throws Exception {
    JsonNode out = MAPPER.readTree(AcsAsianGroupsTransformer.remap("[" + row("B02015", 34) + "]", "u")).get(0);
    assertEquals("29", out.get("B02015_029E").asText());
    assertEquals("34", out.get("B02015_034E").asText());
    assertTrue(out.get("afghan_B02015").isNull());
    assertFalse(out.has("B02018_001E"));
  }

  @Test void layoutFrom2024ShiftsLinesAndSplitsAfghan() throws Exception {
    JsonNode out = MAPPER.readTree(AcsAsianGroupsTransformer.remap("[" + row("B02015", 35) + "]", "u")).get(0);
    assertEquals("29", out.get("afghan_B02015").asText());
    assertEquals("30", out.get("B02015_029E").asText());   // Kazakh, as in 2023 numbering
    assertEquals("35", out.get("B02015_034E").asText());   // Two or more Asian
    assertEquals("350", out.get("B02015_034M").asText());
    assertFalse(out.has("B02015_035E"));
    assertEquals("28", out.get("B02015_028E").asText());
  }

  @Test void b02018ShiftsAtItsOwnLastLine() throws Exception {
    JsonNode out = MAPPER.readTree(AcsAsianGroupsTransformer.remap("[" + row("B02018", 34) + "]", "u")).get(0);
    assertEquals("29", out.get("afghan_B02018").asText());
    assertEquals("34", out.get("B02018_033E").asText());
    assertFalse(out.has("B02018_034E"));
  }
}
