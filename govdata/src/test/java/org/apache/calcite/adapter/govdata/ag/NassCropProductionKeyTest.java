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
package org.apache.calcite.adapter.govdata.ag;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the columns and primary key of nass_crop_production: it carries the canonical QuickStats
 * columns plus week_ending, and its key names the observation date.
 */
@Tag("unit")
class NassCropProductionKeyTest {

  @SuppressWarnings("unchecked")
  private static Map<String, Object> schema() throws Exception {
    LoaderOptions options = new LoaderOptions();
    options.setMaxAliasesForCollections(500);
    try (InputStream in = NassCropProductionKeyTest.class.getResourceAsStream("/ag/ag-schema.yaml")) {
      return (Map<String, Object>) new Yaml(options).load(in);
    }
  }

  @SuppressWarnings("unchecked")
  private static List<String> columnNames(Map<String, Object> schema, String table) {
    for (Map<String, Object> t : (List<Map<String, Object>>) schema.get("partitionedTables")) {
      if (table.equals(t.get("name"))) {
        List<String> names = new ArrayList<String>();
        for (Map<String, Object> column : (List<Map<String, Object>>) t.get("columns")) {
          names.add((String) column.get("name"));
        }
        return names;
      }
    }
    throw new AssertionError("no table " + table);
  }

  @Test void cropProductionIsCanonicalColumnsPlusWeekEnding() throws Exception {
    Map<String, Object> schema = schema();
    List<String> expected =
        new ArrayList<String>(columnNames(schema, "nass_crop_estimates_current"));
    expected.add("week_ending");
    assertEquals(expected, columnNames(schema, "nass_crop_production"));
  }

  @SuppressWarnings("unchecked")
  @Test void primaryKeySeparatesRepeatedReferencePeriods() throws Exception {
    Map<String, Object> constraints = (Map<String, Object>) schema().get("constraints");
    List<String> key = (List<String>)
        ((Map<String, Object>) constraints.get("nass_crop_production")).get("primaryKey");
    for (String column : new String[] {"asd_code", "freq_desc", "week_ending", "load_time"}) {
      assertTrue(key.contains(column), column);
    }
  }
}
