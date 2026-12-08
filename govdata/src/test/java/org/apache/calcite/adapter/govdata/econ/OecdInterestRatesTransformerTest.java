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

import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.RequestContext;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for {@link OecdInterestRatesTransformer} over rows of the live OECD CSV. */
@Tag("unit")
class OecdInterestRatesTransformerTest {

  private final OecdInterestRatesTransformer transformer = new OecdInterestRatesTransformer();
  private final RequestContext context = RequestContext.builder().url("http://test").build();

  @Test void mapsEachMeasureToItsRateType() throws IOException {
    List<Map<String, Object>> rows = sample();
    for (Map<String, Object> row : rows) {
      transformer.transformRecord(row, context);
    }
    assertEquals(3, rows.size());

    Map<String, Object> usa = rows.get(0);
    assertEquals("USA", usa.get("country_code"));
    assertEquals("United States", usa.get("country_name"));
    assertEquals("LONG_TERM_GOVT_BOND", usa.get("rate_type"));
    assertEquals("IRLT", usa.get("measure_code"));
    assertEquals("2025-01-01", usa.get("date"));
    assertEquals(2025, usa.get("year"));
    assertEquals(1, usa.get("month"));
    assertEquals(4.63, (Double) usa.get("rate_percent"), 1e-9);
    assertEquals("A", usa.get("obs_status"));
    assertEquals(9, usa.size());

    assertEquals("SHORT_TERM_3_MONTH", rows.get(1).get("rate_type"));
    assertEquals("IMMEDIATE_CALL_MONEY", rows.get(2).get("rate_type"));
    assertEquals(2.918839, (Double) rows.get(2).get("rate_percent"), 1e-9);
  }

  @Test void rejectsAnUnrequestedMeasure() throws IOException {
    Map<String, Object> row = sample().get(0);
    row.put("MEASURE", "CC");
    assertThrows(IllegalStateException.class, () -> transformer.transformRecord(row, context));
  }

  @Test void rejectsARowWithoutAValue() throws IOException {
    Map<String, Object> row = sample().get(0);
    row.put("OBS_VALUE", "");
    assertThrows(IllegalStateException.class, () -> transformer.transformRecord(row, context));
  }

  @Test void rejectsANonMonthlyPeriod() throws IOException {
    Map<String, Object> row = sample().get(0);
    row.put("TIME_PERIOD", "2025-Q1");
    assertThrows(IllegalStateException.class, () -> transformer.transformRecord(row, context));
  }

  private static List<Map<String, Object>> sample() throws IOException {
    try (InputStream in = OecdInterestRatesTransformerTest.class
        .getResourceAsStream("/oecd/finmark_sample.csv");
        BufferedReader reader =
            new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
      List<String> header = CsvRecordReader.splitFields(CsvRecordReader.readRecord(reader), ',');
      List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
      String record;
      while ((record = CsvRecordReader.readRecord(reader)) != null) {
        List<String> fields = CsvRecordReader.splitFields(record, ',');
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        for (int i = 0; i < header.size(); i++) {
          row.put(header.get(i), fields.get(i));
        }
        rows.add(row);
      }
      return rows;
    }
  }
}
