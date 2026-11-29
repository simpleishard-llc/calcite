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
package org.apache.calcite.adapter.govdata.geo;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests {@link AcsVeteransResponseTransformer}.
 */
@Tag("unit")
class AcsVeteransResponseTransformerTest {

  private final AcsVeteransResponseTransformer transformer = new AcsVeteransResponseTransformer();

  private static RequestContext context(String vintage) {
    return RequestContext.builder()
        .url("https://api.census.gov/data/" + vintage + "/acs/acs5")
        .dimensionValues(Collections.singletonMap("effective_year", vintage))
        .build();
  }

  /** A 2009 response whose cell NNN holds the estimate NNN and the margin 1NNN. */
  private static String response2009() {
    StringBuilder headers = new StringBuilder("\"NAME\",\"B21001_001E\",\"B21001_001M\"");
    StringBuilder values = new StringBuilder("\"Wyoming\",\"900\",\"9\"");
    for (int cell : new int[] {4, 7, 10, 13, 16, 20, 23, 26, 29, 32}) {
      headers.append(String.format(",\"B21001_%03dE\",\"B21001_%03dM\"", cell, cell));
      values.append(",\"").append(cell).append("\",\"").append(1000 + cell).append('"');
    }
    for (int cell : new int[] {5, 8, 11, 14, 17, 21, 24, 27, 30, 33}) {
      headers.append(String.format(",\"B21001_%03dE\"", cell));
      values.append(",\"").append(cell).append('"');
    }
    return "[[" + headers + ",\"state\"],[" + values + ",\"56\"]]";
  }

  private static JsonNode firstRow(String json) throws IOException {
    return new ObjectMapper().readTree(json).get(0);
  }

  @Test void rewrites2009CellsToLaterCodes() throws IOException {
    JsonNode row = firstRow(transformer.transform(response2009(), context("2009")));

    assertEquals("4", row.get("B21001_008E").asText());    // male 18-34
    assertEquals("1004", row.get("B21001_008M").asText());
    assertEquals("16", row.get("B21001_020E").asText());   // male 75+
    assertEquals("20", row.get("B21001_026E").asText());   // female 18-34
    assertEquals("32", row.get("B21001_038E").asText());   // female 75+
    assertEquals("900", row.get("B21001_001E").asText());
    assertEquals("56", row.get("state").asText());
  }

  @Test void sums2009SubtotalsWithoutMargins() throws IOException {
    JsonNode row = firstRow(transformer.transform(response2009(), context("2009")));

    assertEquals("180", row.get("B21001_002E").asText());  // all veteran cells
    assertEquals("190", row.get("B21001_003E").asText());  // all nonveteran cells
    assertEquals("50", row.get("B21001_005E").asText());   // male veteran cells
    assertEquals("130", row.get("B21001_023E").asText());  // female veteran cells
    for (String margin : new String[] {"002M", "003M", "005M", "023M"}) {
      assertTrue(row.get("B21001_" + margin).isNull(), margin);
    }
  }

  @Test void laterVintageKeepsPublishedCodes() throws IOException {
    String response = "[[\"NAME\",\"B21001_002E\",\"state\"],[\"Wyoming\",\"40253\",\"56\"]]";

    JsonNode row = firstRow(transformer.transform(response, context("2010")));

    assertEquals("40253", row.get("B21001_002E").asText());
  }

  @Test void missing2009CellFails() {
    String response = "[[\"NAME\",\"B21001_001E\",\"state\"],[\"Wyoming\",\"1\",\"56\"]]";

    assertThrows(IllegalStateException.class,
        () -> transformer.transform(response, context("2009")));
  }
}
