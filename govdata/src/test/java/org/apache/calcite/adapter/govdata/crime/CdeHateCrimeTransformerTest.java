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

/**
 * Unit tests for {@link CdeHateCrimeTransformer}.
 */
@Tag("unit")
class CdeHateCrimeTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Test void testResponseMetadataProducesNoRows() throws Exception {
    Map<String, String> dims = new HashMap<>();
    dims.put("state_abbr", "CA");
    dims.put("year", "2026");
    RequestContext context = RequestContext.builder()
        .url("https://cde.ucr.cjis.gov/LATEST/arrest/state/CA/all"
            + "?from=01-2026&to=12-2026&type=totals")
        .dimensionValues(dims)
        .build();
    String response = "{"
        + "\"cde_properties\": {"
        + "  \"max_data_date\": {\"UCR\": \"11/2026\"},"
        + "  \"last_refresh_date\": {\"UCR\": \"11/15/2026\"}"
        + "},"
        + "\"Offense Breakdown\": {\"Vagrancy\": 5982}"
        + "}";

    JsonNode rows = MAPPER.readTree(new CdeHateCrimeTransformer().transform(response, context));

    assertEquals(1, rows.size());
    assertEquals("Offense Breakdown", rows.get(0).get("section").asText());
    assertEquals("Vagrancy", rows.get(0).get("label").asText());
    assertEquals(5982L, rows.get(0).get("count").asLong());
  }
}
