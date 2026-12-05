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
package org.apache.calcite.adapter.govdata.geo;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Every boundary table that publishes vintage 2010 must be able to request it. */
@Tag("unit")
class TigerBoundaryYearFloorTest {

  private static final List<String> TABLES =
      Arrays.asList("states", "counties", "places", "census_tracts", "block_groups", "cbsa",
          "school_districts", "state_legislative_lower", "state_legislative_upper",
          "county_subdivisions");

  @SuppressWarnings("unchecked")
  @Test void yearFloorReachesVintage2010() throws IOException {
    LoaderOptions options = new LoaderOptions();
    options.setMaxAliasesForCollections(1000);
    options.setCodePointLimit(10 * 1024 * 1024);
    Map<String, Object> schema;
    try (InputStream in = getClass().getResourceAsStream("/geo/geo-schema.yaml")) {
      assertNotNull(in);
      schema = new Yaml(options).load(in);
    }
    Map<String, Map<String, Object>> years = new HashMap<String, Map<String, Object>>();
    for (Map<String, Object> table
        : (List<Map<String, Object>>) schema.get("partitionedTables")) {
      Map<String, Object> dimensions = (Map<String, Object>) table.get("dimensions");
      if (dimensions != null && dimensions.get("year") instanceof Map) {
        years.put((String) table.get("name"), (Map<String, Object>) dimensions.get("year"));
      }
    }
    for (String name : TABLES) {
      Map<String, Object> year = years.get(name);
      assertNotNull(year, name);
      int dataLag = (Integer) year.get("dataLag");
      assertEquals(2010, (Integer) year.get("minYear") - dataLag, name);
    }
  }
}
