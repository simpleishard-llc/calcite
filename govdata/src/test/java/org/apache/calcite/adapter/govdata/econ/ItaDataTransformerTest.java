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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Maps BEA ITA response rows to the {@code econ.ita_data} columns. */
@Tag("unit")
public class ItaDataTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static JsonNode transform(String response, String frequency) throws Exception {
    Map<String, String> dimensions = new HashMap<String, String>();
    dimensions.put("year", "2026");
    dimensions.put("frequency", frequency);
    RequestContext context = RequestContext.builder()
        .url("https://apps.bea.gov/api/data")
        .dimensionValues(dimensions)
        .build();
    return MAPPER.readTree(new ItaDataTransformer().transform(response, context));
  }

  @Test void mapsQuarterlyRow() throws Exception {
    String response = "{\"BEAAPI\":{\"Results\":{\"Data\":[{\"Indicator\":\"BalGds\","
        + "\"AreaOrCountry\":\"AllCountries\",\"Frequency\":\"QSA\",\"Year\":\"2026\","
        + "\"TimeSeriesId\":\"TSI_ItaBalGds_QSA\","
        + "\"TimeSeriesDescription\":\"Balance on goods; quarterly seasonally adjusted\","
        + "\"TimePeriod\":\"2026Q1\",\"CL_UNIT\":\"USD\",\"UNIT_MULT\":\"6\","
        + "\"DataValue\":\"-250930\",\"NoteRef\":\"Q\"}]}}}";

    JsonNode rows = transform(response, "QSA");

    assertEquals(1, rows.size());
    JsonNode row = rows.get(0);
    assertEquals("TSI_ItaBalGds_QSA", row.path("series_code").asText());
    assertEquals("QSA", row.path("frequency").asText());
    assertEquals("2026Q1", row.path("time_period").asText());
    assertEquals("-250930", row.path("data_value").asText());
  }

  /** An unpublished year answers with a Results object that has no Data array. */
  @Test void unpublishedYearIsEmpty() throws Exception {
    String response = "{\"BEAAPI\":{\"Results\":{\"TsLastUpdated\":\"2026-09-24 08:30:00.000\","
        + "\"Dimensions\":[]}}}";

    assertEquals(0, transform(response, "A").size());
  }
}
