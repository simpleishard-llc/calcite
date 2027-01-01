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

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link AcsHousingVacancyTransformer}. */
@Tag("unit")
class AcsHousingVacancyTransformerTest {

  private static final String URL = "https://api.census.gov/data/2024/acs/acs1?get=NAME&for=us:*";

  private static final String[] CELLS = {
      "B25004_001", "B25004_002", "B25004_003", "B25004_004", "B25004_005", "B25004_006",
      "B25004_007", "B25004_008", "B25003_001", "B25003_002", "B25003_003"};

  private static JsonNode transform(String geoField, String geoValue, String... estimates)
      throws IOException {
    StringBuilder header = new StringBuilder("[\"NAME\"");
    StringBuilder row = new StringBuilder("[\"Somewhere\"");
    for (int i = 0; i < CELLS.length; i++) {
      header.append(",\"").append(CELLS[i]).append("E\",\"").append(CELLS[i]).append("M\"");
      row.append(",\"").append(estimates[i]).append("\",\"-555555555\"");
    }
    String body = "[" + header + ",\"" + geoField + "\"]," + row + ",\"" + geoValue + "\"]]";
    String out = new AcsHousingVacancyTransformer()
        .transform(body, RequestContext.builder().url(URL).build());
    return new ObjectMapper().readTree(out).get(0);
  }

  @Test void computesBothRatesFromThePublishedNationalCounts() throws IOException {
    // ACS 1-Year 2024, United States.
    JsonNode row = transform("us", "1",
        "14003818", "2800315", "488747", "849448", "556882", "0", "0", "0",
        "132737146", "86635506", "46101640");
    assertEquals(5.67, row.get("rental_vacancy_rate").asDouble(), 0.005);
    assertEquals(0.96, row.get("homeowner_vacancy_rate").asDouble(), 0.005);
    assertTrue(row.get("for_rent_moe").isNull());
    assertTrue(row.get("state").isNull());
    assertTrue(row.get("cbsa_code").isNull());
  }

  @Test void takesTheCbsaCodeFromMetroRows() throws IOException {
    JsonNode row = transform("metropolitan statistical area/micropolitan statistical area",
        "10420", "10", "4", "1", "2", "1", "1", "0", "1", "0", "0", "0");
    assertEquals("10420", row.get("cbsa_code").asText());
    assertEquals(80.0, row.get("rental_vacancy_rate").asDouble(), 0.005);
  }

  @Test void nullCellGivesNullRate() throws IOException {
    JsonNode row = transform("state", "02",
        "10", "4", "1", "2", "1", "1", "0", "1", "100", "60", "-666666666");
    assertEquals("02", row.get("state").asText());
    assertTrue(row.get("rental_vacancy_rate").isNull());
  }

  @Test void missingVariableIsAnError() {
    assertThrows(IllegalStateException.class, () -> new AcsHousingVacancyTransformer()
        .transform("[[\"NAME\",\"us\"],[\"United States\",\"1\"]]",
            RequestContext.builder().url(URL).build()));
  }
}
