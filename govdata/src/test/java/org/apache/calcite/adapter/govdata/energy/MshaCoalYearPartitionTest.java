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
package org.apache.calcite.adapter.govdata.energy;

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

/**
 * The coal mine year partition ({@code effective_year}) is the year requested from the source,
 * including the in-progress year.
 */
@Tag("unit")
class MshaCoalYearPartitionTest {

  private final Map<String, String> saved = new LinkedHashMap<String, String>();

  @BeforeEach void setWindow() {
    for (String key : Arrays.asList("GOVDATA_START_YEAR", "GOVDATA_END_YEAR",
        "GOVDATA_CURRENT_YEAR")) {
      saved.put(key, System.getProperty(key));
    }
    System.setProperty("GOVDATA_START_YEAR", "2024");
    System.setProperty("GOVDATA_CURRENT_YEAR", "2026");
    System.clearProperty("GOVDATA_END_YEAR");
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

  @SuppressWarnings("unchecked")
  @Test void partitionYearIsTheRequestedYear() throws IOException {
    LoaderOptions options = new LoaderOptions();
    options.setMaxAliasesForCollections(1000);
    Map<String, Object> schema;
    try (InputStream in =
        MshaCoalYearPartitionTest.class.getResourceAsStream("/energy/energy-schema.yaml")) {
      schema = new Yaml(options).load(in);
    }
    Map<String, Object> dimensions = null;
    for (Map<String, Object> table : (List<Map<String, Object>>) schema.get("partitionedTables")) {
      if ("eia_coal_mines".equals(table.get("name"))) {
        dimensions = (Map<String, Object>) table.get("dimensions");
      }
    }
    DimensionConfig year =
        DimensionConfig.fromMap("year", (Map<String, Object>) dimensions.get("year"));

    List<String> partitions = new ArrayList<String>();
    for (Map<String, String> combination
        : new DimensionIterator().expand(Collections.singletonMap("year", year))) {
      assertEquals(combination.get("year"), combination.get("effective_year"));
      partitions.add(combination.get("effective_year"));
    }
    Collections.sort(partitions);
    assertEquals(Arrays.asList("2024", "2025", "2026"), partitions);
  }
}
