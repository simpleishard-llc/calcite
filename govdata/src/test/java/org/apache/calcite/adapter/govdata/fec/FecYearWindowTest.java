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
package org.apache.calcite.adapter.govdata.fec;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionIterator;
import org.apache.calcite.adapter.file.etl.PipelineClock;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Every year dimension of the FEC schema is bounded by the run's year window on both ends.
 */
@Tag("unit")
class FecYearWindowTest {

  private final Map<String, String> saved = new LinkedHashMap<String, String>();

  @BeforeEach void saveProperties() {
    for (String key : Arrays.asList("GOVDATA_START_YEAR", "GOVDATA_END_YEAR",
        "GOVDATA_CURRENT_YEAR")) {
      saved.put(key, System.getProperty(key));
    }
    System.setProperty("GOVDATA_CURRENT_YEAR", "2026");
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 11, 30));
  }

  @AfterEach void restoreProperties() {
    PipelineClock.clearOverride();
    for (Map.Entry<String, String> entry : saved.entrySet()) {
      if (entry.getValue() == null) {
        System.clearProperty(entry.getKey());
      } else {
        System.setProperty(entry.getKey(), entry.getValue());
      }
    }
  }

  @Test void singleCycleWindowSelectsOnlyThatCycle() throws IOException {
    System.setProperty("GOVDATA_START_YEAR", "2020");
    System.setProperty("GOVDATA_END_YEAR", "2020");
    assertEveryYearDimensionYields(Collections.singletonList("2020"));
  }

  @Test void rangeWindowSelectsTheCyclesInside() throws IOException {
    System.setProperty("GOVDATA_START_YEAR", "2019");
    System.setProperty("GOVDATA_END_YEAR", "2023");
    assertEveryYearDimensionYields(Arrays.asList("2024", "2022", "2020"));
  }

  @Test void oddYearSelectsTheCycleThatContainsIt() throws IOException {
    PipelineClock.setOverrideForTest(LocalDate.of(2027, 1, 1));
    System.setProperty("GOVDATA_CURRENT_YEAR", "2027");
    System.setProperty("GOVDATA_START_YEAR", "2027");
    System.clearProperty("GOVDATA_END_YEAR");
    assertEveryYearDimensionYields(Collections.singletonList("2028"));
  }

  @Test void evenYearDailyWindowSelectsTheCurrentCycle() throws IOException {
    PipelineClock.setOverrideForTest(LocalDate.of(2028, 6, 1));
    System.setProperty("GOVDATA_CURRENT_YEAR", "2028");
    System.setProperty("GOVDATA_START_YEAR", "2028");
    System.clearProperty("GOVDATA_END_YEAR");
    assertEveryYearDimensionYields(Collections.singletonList("2028"));
  }

  @Test void openWindowRunsThroughTheCurrentYear() throws IOException {
    System.setProperty("GOVDATA_START_YEAR", "2022");
    System.clearProperty("GOVDATA_END_YEAR");
    assertEveryYearDimensionYields(Arrays.asList("2026", "2024", "2022"));
  }

  @Test void dailyWindowFromThePriorYearSelectsTheEndedCycleOnlyInOddYears() throws IOException {
    PipelineClock.setOverrideForTest(LocalDate.of(2027, 6, 1));
    System.setProperty("GOVDATA_CURRENT_YEAR", "2027");
    System.setProperty("GOVDATA_START_YEAR", "2026");
    System.clearProperty("GOVDATA_END_YEAR");
    assertEveryYearDimensionYields(Arrays.asList("2028", "2026"));

    PipelineClock.setOverrideForTest(LocalDate.of(2028, 6, 1));
    System.setProperty("GOVDATA_CURRENT_YEAR", "2028");
    System.setProperty("GOVDATA_START_YEAR", "2027");
    assertEveryYearDimensionYields(Collections.singletonList("2028"));
  }

  @SuppressWarnings("unchecked")
  @Test void everyYearTableReopensTwoPublishedCycles() throws IOException {
    int checked = 0;
    for (Map<String, Object> table : (List<Map<String, Object>>) schema().get("partitionedTables")) {
      Map<String, Object> dimensions = (Map<String, Object>) table.get("dimensions");
      if (dimensions == null || !dimensions.containsKey("year")) {
        continue;
      }
      assertEquals(Integer.valueOf(2), table.get("lookbackPeriods"),
          "lookbackPeriods of " + table.get("name"));
      checked++;
    }
    assertFalse(checked == 0, "no year table found in the FEC schema");
  }

  private static Map<String, Object> schema() throws IOException {
    LoaderOptions options = new LoaderOptions();
    options.setMaxAliasesForCollections(1000);
    try (InputStream in = FecYearWindowTest.class.getResourceAsStream("/fec/fec-schema.yaml")) {
      return new Yaml(options).load(in);
    }
  }

  @SuppressWarnings("unchecked")
  private static void assertEveryYearDimensionYields(List<String> expected) throws IOException {
    Map<String, Object> schema = schema();
    List<Map<String, Object>> blocks = new ArrayList<Map<String, Object>>();
    blocks.addAll((List<Map<String, Object>>) schema.get("partitionedTables"));
    blocks.addAll(((Map<String, Map<String, Object>>) schema.get("bulkDownloads")).values());
    int checked = 0;
    for (Map<String, Object> block : blocks) {
      Map<String, Object> dimensions = (Map<String, Object>) block.get("dimensions");
      if (dimensions == null || !dimensions.containsKey("year")) {
        continue;
      }
      DimensionConfig year =
          DimensionConfig.fromMap("year", (Map<String, Object>) dimensions.get("year"));
      List<String> actual = new ArrayList<String>();
      for (Map<String, String> combination
          : new DimensionIterator().expand(Collections.singletonMap("year", year))) {
        actual.add(combination.get("year"));
      }
      assertEquals(expected, actual, "year window of " + block.get("name") + " " + block.get("url"));
      checked++;
    }
    assertFalse(checked == 0, "no year dimension found in the FEC schema");
  }
}
