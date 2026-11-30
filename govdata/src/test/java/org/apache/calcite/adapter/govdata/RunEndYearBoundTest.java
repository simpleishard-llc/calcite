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
package org.apache.calcite.adapter.govdata;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionIterator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * No year dimension of these schemas selects a year after the run's end year.
 */
@Tag("unit")
class RunEndYearBoundTest {

  private static final List<String> SCHEMAS =
      Arrays.asList("census/census", "edu/edu", "geo/geo", "health/health");

  private final Map<String, String> saved = new LinkedHashMap<String, String>();

  @BeforeEach void saveProperties() {
    for (String key : Arrays.asList("GOVDATA_START_YEAR", "GOVDATA_END_YEAR",
        "GOVDATA_CURRENT_YEAR")) {
      saved.put(key, System.getProperty(key));
    }
    System.setProperty("GOVDATA_CURRENT_YEAR", "2026");
  }

  @AfterEach void restoreProperties() {
    for (Map.Entry<String, String> entry : saved.entrySet()) {
      if (entry.getValue() == null) {
        System.clearProperty(entry.getKey());
      } else {
        System.setProperty(entry.getKey(), entry.getValue());
      }
    }
  }

  @Test void historicalWindowStopsAtItsEndYear() throws IOException {
    assertNoYearAfter(2010, 2015);
  }

  @Test void singleYearWindowStopsAtThatYear() throws IOException {
    for (int year = 2010; year <= 2025; year++) {
      assertNoYearAfter(year, year);
    }
  }

  @Test void openWindowRunsThroughTheCurrentYear() throws IOException {
    System.setProperty("GOVDATA_START_YEAR", "2024");
    System.clearProperty("GOVDATA_END_YEAR");
    for (Map.Entry<String, DimensionConfig> year : yearDimensions().entrySet()) {
      // A null end is the "current" spelling: DimensionIterator runs it through the current year.
      Integer end = year.getValue().getEnd();
      assertTrue(end == null || end == 2026, year.getKey() + " ends at " + end);
    }
  }

  private static void assertNoYearAfter(int start, int end) throws IOException {
    System.setProperty("GOVDATA_START_YEAR", String.valueOf(start));
    System.setProperty("GOVDATA_END_YEAR", String.valueOf(end));
    for (Map.Entry<String, DimensionConfig> year : yearDimensions().entrySet()) {
      List<String> after = new ArrayList<String>();
      for (Map<String, String> combination : new DimensionIterator()
          .expand(Collections.singletonMap("year", year.getValue()))) {
        if (Integer.parseInt(combination.get("year")) > end) {
          after.add(combination.get("year"));
        }
      }
      assertEquals(Collections.<String>emptyList(), after,
          year.getKey() + " in window " + start + "-" + end);
    }
  }

  /** Year dimensions keyed by {@code schema.table}, parsed under the current properties. */
  @SuppressWarnings("unchecked")
  private static Map<String, DimensionConfig> yearDimensions() throws IOException {
    Map<String, DimensionConfig> years = new LinkedHashMap<String, DimensionConfig>();
    for (String schemaName : SCHEMAS) {
      Map<String, Object> schema;
      LoaderOptions options = new LoaderOptions();
      options.setMaxAliasesForCollections(1000);
      options.setCodePointLimit(10 * 1024 * 1024);
      try (InputStream in = RunEndYearBoundTest.class
          .getResourceAsStream("/" + schemaName + "-schema.yaml")) {
        schema = new Yaml(options).load(in);
      }
      int before = years.size();
      for (Map<String, Object> table
          : (List<Map<String, Object>>) schema.get("partitionedTables")) {
        Map<String, Object> dimensions = (Map<String, Object>) table.get("dimensions");
        if (dimensions == null || !(dimensions.get("year") instanceof Map)) {
          continue;
        }
        Map<String, Object> year = (Map<String, Object>) dimensions.get("year");
        if ("yearRange".equals(year.get("type"))) {
          years.put(schemaName + "." + table.get("name"), DimensionConfig.fromMap("year", year));
        }
      }
      assertFalse(years.size() == before, "no year dimension found in " + schemaName);
    }
    return years;
  }
}
