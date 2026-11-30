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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link CdeArrestOffenseTransformer}.
 */
@Tag("unit")
class CdeArrestOffenseTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String RESPONSE = "{"
      + "\"Arrestee Sex\": {\"Male\": 3, \"Female\": 1},"
      + "\"Arrestee Race\": {\"White\": 1, \"Black or African American\": 3},"
      + "\"Male Arrests By Age\": {\"18\": 3},"
      + "\"Female Arrests By Age\": {\"19\": 1},"
      + "\"Offense Name\": {\"Vagrancy\": 4},"
      + "\"Offense Breakdown\": {\"Vagrancy\": 4, \"Fraud\": 0},"
      + "\"cde_properties\": {\"max_data_date\": {\"UCR\": \"11/2026\"}}"
      + "}";

  private static RequestContext context(String offenseCode) {
    Map<String, String> dims = new HashMap<>();
    dims.put("state_abbr", "CA");
    dims.put("year", "2024");
    dims.put("offense_code", offenseCode);
    return RequestContext.builder()
        .url("https://cde.ucr.cjis.gov/LATEST/arrest/state/CA/" + offenseCode)
        .dimensionValues(dims)
        .build();
  }

  @Test void emitsOneRowPerDemographicLabel() throws Exception {
    JsonNode rows =
        MAPPER.readTree(new CdeArrestOffenseTransformer().transform(RESPONSE, context("300")));

    assertEquals(6, rows.size());
    JsonNode black = rows.get(3);
    assertEquals("CA", black.get("state_abbr").asText());
    assertEquals(2024, black.get("year").asInt());
    assertEquals("300", black.get("offense_code").asText());
    assertEquals("Vagrancy", black.get("offense").asText());
    assertEquals("Society Crimes", black.get("offense_group").asText());
    assertEquals("Arrestee Race", black.get("section").asText());
    assertEquals("Black or African American", black.get("label").asText());
    assertEquals(3, black.get("count").asLong());
  }

  @Test void rejectsCountsForAnotherOffense() {
    assertThrows(IllegalStateException.class,
        () -> new CdeArrestOffenseTransformer().transform(RESPONSE, context("158")));
  }

  @Test void rejectsUnknownOffenseCode() {
    assertThrows(IllegalStateException.class,
        () -> new CdeArrestOffenseTransformer().transform(RESPONSE, context("999")));
  }

  @Test void rejectsResponseWithoutDemographics() {
    assertThrows(IllegalStateException.class,
        () -> new CdeArrestOffenseTransformer().transform("{}", context("300")));
  }

  @Test void schemaRequestsExactlyTheNamedOffenseCodes() throws Exception {
    try (InputStream yaml = getClass().getResourceAsStream("/crime/crime-schema.yaml");
         InputStream json =
             getClass().getResourceAsStream("/crime/arrest_offense_codes.json")) {
      Set<String> requested = new HashSet<>();
      String text = new String(yaml.readAllBytes(), StandardCharsets.UTF_8);
      int start = text.indexOf("  arrest_offense_codes: &arrest_offense_codes");
      JsonNode block =
          new ObjectMapper(new YAMLFactory())
              .readTree(text.substring(start, text.indexOf("\n\n", start)));
      block.get("arrest_offense_codes").forEach(code -> requested.add(code.asText()));
      Set<String> named = new HashSet<>();
      MAPPER.readTree(json).fieldNames().forEachRemaining(named::add);

      assertEquals(named, requested);
      assertEquals(48, named.size());
    }
  }
}
