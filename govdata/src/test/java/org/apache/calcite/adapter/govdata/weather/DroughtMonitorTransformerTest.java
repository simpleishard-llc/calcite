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
package org.apache.calcite.adapter.govdata.weather;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** How {@link DroughtMonitorTransformer} flattens USDM county statistics. */
@Tag("unit")
class DroughtMonitorTransformerTest {

  private static final String HEADER =
      "MapDate,FIPS,County,State,None,D0,D1,D2,D3,D4,ValidStart,ValidEnd,StatisticFormatID\n";

  private static RequestContext context(String year) {
    Map<String, String> dims = new HashMap<String, String>();
    dims.put("state_abbr", "DE");
    dims.put("year", year);
    return RequestContext.builder().url("https://usdmdataservices.unl.edu/api")
        .dimensionValues(dims).build();
  }

  @Test void onlyMapsReleasedInTheRequestedYearAreEmitted() throws Exception {
    String response = HEADER
        + "20060103,10001,Kent County,DE,100,0,0,0,0,0,2006-01-03,2006-01-09,1\n"
        + "20051227,10001,Kent County,DE,100,0,0,0,0,0,2005-12-27,2006-01-02,1\n";

    JsonNode rows = new ObjectMapper().readTree(
        new DroughtMonitorTransformer().transform(response, context("2006")));

    assertEquals(1, rows.size());
    assertEquals("2006-01-03", rows.get(0).get("week_date").asText());
    assertEquals(2006, rows.get(0).get("year").asInt());
  }
}
