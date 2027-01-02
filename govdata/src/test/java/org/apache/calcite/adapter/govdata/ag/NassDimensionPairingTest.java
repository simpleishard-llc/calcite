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

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionIterator;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The NASS tables request only the (agg_level_desc, state_alpha) pairings QuickStats holds: it
 * answers any other with HTTP 400, which the tables skip.
 */
@Tag("unit")
class NassDimensionPairingTest {

  @SuppressWarnings("unchecked")
  @Test void requestsOnlyPairingsTheSourceHolds() throws Exception {
    Map<String, Object> schema;
    try (InputStream in =
        NassDimensionPairingTest.class.getResourceAsStream("/ag/ag-schema.yaml")) {
      LoaderOptions options = new LoaderOptions();
      options.setMaxAliasesForCollections(100000);
      schema = new Yaml(new SafeConstructor(options)).load(in);
    }
    Map<String, Integer> expected = new LinkedHashMap<String, Integer>();
    expected.put("nass_crop_production", 50 + 53 + 1);
    expected.put("nass_crop_estimates_current", 53 + 1);
    expected.put("nass_livestock_inventory", 50 + 53 + 1);
    expected.put("nass_farm_operations", 50 + 53);
    expected.put("nass_producer_demographics", 50 + 53);
    // AG LAND and RENT, each requested at COUNTY, STATE and NATIONAL grain.
    expected.put("nass_land_values", 2 * (50 + 53 + 1));

    int checked = 0;
    for (Object t : (List<Object>) schema.get("partitionedTables")) {
      Map<String, Object> table = (Map<String, Object>) t;
      Integer pairs = expected.get(table.get("name"));
      if (pairs == null) {
        continue;
      }
      checked++;
      Map<String, Object> dimensions =
          new LinkedHashMap<String, Object>((Map<String, Object>) table.get("dimensions"));
      dimensions.remove("year");
      List<Map<String, String>> combos = new DimensionIterator()
          .expand(DimensionConfig.fromDimensionsMap(dimensions));
      assertEquals(pairs.intValue(), combos.size(), String.valueOf(table.get("name")));
      for (Map<String, String> combo : combos) {
        String level = combo.get("agg_level_desc");
        String state = combo.get("state_alpha");
        assertEquals("NATIONAL".equals(level), "US".equals(state), level + " x " + state);
        if ("COUNTY".equals(level)) {
          assertTrue(!"EN".equals(state) && !"OT".equals(state) && !"PN".equals(state),
              level + " x " + state);
        }
      }
    }
    assertEquals(expected.size(), checked);
  }
}
