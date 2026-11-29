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

/**
 * The BEA API numbers every year of a NIPA table by the current layout, so line numbers pass
 * through unchanged whatever year is requested.
 */
@Tag("unit")
public class NationalAccountsLineNumberTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Test void keepsPublishedLineNumbersForEveryYear() throws Exception {
    for (String year : new String[] {"2000", "2016", "2017", "2021", "2026"}) {
      Map<String, String> dimensions = new HashMap<String, String>();
      dimensions.put("year", year);
      dimensions.put("tablename", "T10105");
      RequestContext context = RequestContext.builder()
          .url("https://apps.bea.gov/api/data")
          .dimensionValues(dimensions)
          .build();
      String response = "{\"BEAAPI\":{\"Results\":{\"Data\":["
          + row("T10105", "7", "A006RC", year) + ","
          + row("T10105", "8", "A007RC", year) + ","
          + row("T10303", "26", "A822RX", year) + "]}}}";

      JsonNode rows = MAPPER.readTree(new NationalAccountsTransformer()
          .transform(response, context));

      assertEquals("7", rows.get(0).path("line_number_raw").asText(), year);
      assertEquals("8", rows.get(1).path("line_number_raw").asText(), year);
      assertEquals("26", rows.get(2).path("line_number_raw").asText(), year);
    }
  }

  private static String row(String table, String line, String series, String year) {
    return "{\"TableName\":\"" + table + "\",\"LineNumber\":\"" + line + "\",\"SeriesCode\":\""
        + series + "\",\"TimePeriod\":\"" + year + "\",\"DataValue\":\"1.0\"}";
  }
}
