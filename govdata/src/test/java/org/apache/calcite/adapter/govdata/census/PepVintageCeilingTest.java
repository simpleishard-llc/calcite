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
package org.apache.calcite.adapter.govdata.census;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The PEP tables request no data year beyond the published vintage: the publish-year ceiling is
 * the vintage plus the publication lag, so the two are raised together.
 */
@Tag("unit")
class PepVintageCeilingTest {

  private static JsonNode table(String name) throws Exception {
    try (InputStream in =
        PepVintageCeilingTest.class.getResourceAsStream("/census/census-schema.yaml")) {
      assertNotNull(in, "census-schema.yaml on the classpath");
      JsonNode root = new ObjectMapper(new YAMLFactory()).readTree(in);
      for (JsonNode t : root.get("partitionedTables")) {
        if (name.equals(t.get("name").asText())) {
          return t;
        }
      }
    }
    throw new AssertionError(name + " not declared");
  }

  private static int newestDataYear(JsonNode year) {
    return year.get("maxYear").asInt() - year.get("dataLag").asInt();
  }

  @Test void bulkFileTablesStopAtTheirVintage() throws Exception {
    for (String name : new String[] {"pep_population_estimates", "pep_components_of_change"}) {
      JsonNode dimensions = table(name).get("dimensions");
      assertEquals(dimensions.get("pep_vintage").get("values").get(0).asInt(),
          newestDataYear(dimensions.get("year")), name);
    }
  }

  @Test void apiTableStopsAtTheResolverVintage() throws Exception {
    assertEquals(Integer.parseInt(CensusPepDimensionResolver.CURRENT_VINTAGE),
        newestDataYear(table("pep_population").get("dimensions").get("year")));
  }
}
