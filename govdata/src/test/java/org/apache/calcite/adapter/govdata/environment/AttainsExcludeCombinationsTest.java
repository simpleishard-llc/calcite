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
package org.apache.calcite.adapter.govdata.environment;

import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ATTAINS summary tables do not request the cycle Guam folded into its 2024 report. */
@Tag("unit")
class AttainsExcludeCombinationsTest {

  @Test void stateUseSummaryExcludesGuam2022Only() throws IOException {
    assertExcludesGuam2022Only("attains_state_use_summary");
  }

  @Test void causeSummaryExcludesGuam2022Only() throws IOException {
    assertExcludesGuam2022Only("attains_cause_summary");
  }

  private static void assertExcludesGuam2022Only(String tableName) throws IOException {
    EtlPipelineConfig config = EtlPipelineConfig.fromMap(table(tableName));
    assertTrue(config.isExcluded(combination("21GUAM", "2022")));
    assertFalse(config.isExcluded(combination("21GUAM", "2020")));
    assertFalse(config.isExcluded(combination("21GUAM", "2024")));
    assertFalse(config.isExcluded(combination("21HI", "2022")));
  }

  private static Map<String, String> combination(String organizationId, String cycle) {
    Map<String, String> combination = new HashMap<String, String>();
    combination.put("organization_id", organizationId);
    combination.put("reporting_cycle", cycle);
    return combination;
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> table(String tableName) throws IOException {
    LoaderOptions options = new LoaderOptions();
    options.setMaxAliasesForCollections(Integer.MAX_VALUE);
    try (InputStream in = AttainsExcludeCombinationsTest.class
        .getResourceAsStream("/environment/environment-schema.yaml")) {
      assertNotNull(in);
      Map<String, Object> schema = new Yaml(options).load(in);
      for (Map<String, Object> table
          : (List<Map<String, Object>>) schema.get("partitionedTables")) {
        if (tableName.equals(table.get("name"))) {
          return table;
        }
      }
    }
    throw new AssertionError("table not declared: " + tableName);
  }
}
