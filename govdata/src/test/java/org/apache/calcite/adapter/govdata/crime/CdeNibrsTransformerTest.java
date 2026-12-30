/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link CdeNibrsOffenseTransformer} and {@link CdeNibrsBreakdownTransformer}.
 */
@Tag("unit")
class CdeNibrsTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static RequestContext context(String state, String year) {
    Map<String, String> dims = new HashMap<String, String>();
    dims.put("state_abbr", state);
    dims.put("offense", "64A");
    dims.put("year", year);
    return RequestContext.builder()
        .url("https://cde.ucr.cjis.gov/LATEST/nibrs/test")
        .dimensionValues(dims)
        .build();
  }

  private static String months(String first, String second) {
    return "{\"11-2026\": " + first + ", \"12-2026\": " + second + "}";
  }

  /** A counts response whose December is past max_data_date. */
  private static String counts(String area, String participated, String count, String rate) {
    String series = "\"" + area + " Offenses\": " + months(count, "null") + ", "
        + "\"" + area + " Clearances\": " + months(count, "null");
    String rates = "\"" + area + " Offenses\": " + months(rate, "null") + ", "
        + "\"" + area + " Clearances\": " + months(rate, "null");
    return "{\"offenses\": {\"actuals\": {" + series + "}, \"rates\": {" + rates + "}},"
        + "\"tooltips\": {\"Percent of Population Coverage\": {\"" + area + "\": "
        + ("null".equals(participated) ? "{}" : months("50.5", "null")) + "}},"
        + "\"populations\": {\"population\": {\"" + area + "\": " + months("1000", "1000")
        + "}, \"participated_population\": {\"" + area + "\": "
        + months(participated, "null") + "}},"
        + "\"cde_properties\": {\"max_data_date\": {\"UCR\": \"11/2026\"}}}";
  }

  @Test void testStateMonth() throws Exception {
    JsonNode rows = MAPPER.readTree(new CdeNibrsOffenseTransformer()
        .transform(counts("California", "505", "9", "0.04"), context("CA", "2026")));

    assertEquals(1, rows.size());
    JsonNode row = rows.get(0);
    assertEquals("CA", row.get("state_abbr").asText());
    assertEquals("64A", row.get("offense_code").asText());
    assertEquals(2026, row.get("year").asInt());
    assertEquals("11-2026", row.get("month").asText());
    assertEquals(9L, row.get("offenses").asLong());
    assertEquals(0.04, row.get("offense_rate").asDouble());
    assertEquals(1000L, row.get("population").asLong());
    assertEquals(505L, row.get("participated_population").asLong());
    assertEquals(50.5, row.get("population_coverage_pct").asDouble());
  }

  @Test void testNationalUsesUnitedStatesSeries() throws Exception {
    JsonNode rows = MAPPER.readTree(new CdeNibrsOffenseTransformer()
        .transform(counts("United States", "505", "254", "0.09"),
            context("national", "2026")));

    assertEquals("national", rows.get(0).get("state_abbr").asText());
    assertEquals(254L, rows.get(0).get("offenses").asLong());
  }

  @Test void testNoReportingAgencyGivesNullMeasures() throws Exception {
    JsonNode row = MAPPER.readTree(new CdeNibrsOffenseTransformer()
        .transform(counts("Wyoming", "null", "0", "-1"), context("WY", "2026"))).get(0);

    assertTrue(row.get("offenses").isNull());
    assertTrue(row.get("clearances").isNull());
    assertTrue(row.get("offense_rate").isNull());
    assertTrue(row.get("population_coverage_pct").isNull());
    assertEquals(1000L, row.get("population").asLong());
  }

  @Test void testZeroParticipationGivesNullMeasures() throws Exception {
    JsonNode row = MAPPER.readTree(new CdeNibrsOffenseTransformer()
        .transform(counts("Montana", "0", "0", "-1"), context("MT", "2026"))).get(0);

    assertTrue(row.get("offenses").isNull());
    assertTrue(row.get("clearance_rate").isNull());
    assertEquals(0L, row.get("participated_population").asLong());
  }

  @Test void testUnexpectedShapeFails() {
    assertThrows(IllegalStateException.class,
        () -> new CdeNibrsOffenseTransformer().transform("{}", context("CA", "2026")));
    assertThrows(IllegalStateException.class,
        () -> new CdeNibrsBreakdownTransformer().transform("{}", context("CA", "2026")));
  }

  @Test void testBreakdownSkipsNullCounts() throws Exception {
    String response = "{\"victim\": {\"sex\": {\"Female\": 200, \"Male\": 0,"
        + " \"Unknown\": null}},"
        + "\"offender\": {\"age\": {\"20-29\": 4}},"
        + "\"offense\": {\"weapons\": {\"None\": null}},"
        + "\"cde_properties\": {}}";

    JsonNode rows = MAPPER.readTree(
        new CdeNibrsBreakdownTransformer().transform(response, context("CA", "2023")));

    assertEquals(3, rows.size());
    assertEquals("victim", rows.get(0).get("section").asText());
    assertEquals("sex", rows.get(0).get("category").asText());
    assertEquals("Female", rows.get(0).get("label").asText());
    assertEquals(200L, rows.get(0).get("count").asLong());
    assertEquals(0L, rows.get(1).get("count").asLong());
    assertEquals("offender", rows.get(2).get("section").asText());
  }
}
