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
package org.apache.calcite.adapter.file.etl;

import org.apache.calcite.adapter.file.storage.StorageProvider;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * A CUSTOM dimension with {@code partitionedExpansion: "false"} is expanded in full, with the
 * earlier dimensions still available to the resolver as context.
 */
@Tag("unit")
public class DimensionIteratorFullExpansionTest {

  /** Resolves no values for table "annual" in 2026, one value otherwise. */
  private static final DimensionResolver RESOLVER = new DimensionResolver() {
    @Override public List<String> resolve(String dimensionName, DimensionConfig config,
        Map<String, String> context, StorageProvider storageProvider) {
      if ("annual".equals(context.get("tablename")) && "2026".equals(context.get("year"))) {
        return Collections.emptyList();
      }
      return Collections.singletonList("1");
    }
  };

  @Test void partitionedByDefault() {
    DimensionIterator iterator = new DimensionIterator(RESOLVER, null);

    assertNotNull(iterator.planPartitions(dimensions(new LinkedHashMap<String, String>())));
  }

  @Test void optOutExpandsEveryCombinationTogether() {
    Map<String, String> properties = new LinkedHashMap<String, String>();
    properties.put("partitionedExpansion", "false");
    Map<String, DimensionConfig> dimensions = dimensions(properties);
    DimensionIterator iterator = new DimensionIterator(RESOLVER, null);

    assertNull(iterator.planPartitions(dimensions));
    List<Map<String, String>> combinations = iterator.expand(dimensions);
    assertEquals(3, combinations.size());
    for (Map<String, String> combination : combinations) {
      assertEquals(combination.get("year"), combination.get("effective_year"));
    }
  }

  private static Map<String, DimensionConfig> dimensions(Map<String, String> properties) {
    Map<String, DimensionConfig> dimensions = new LinkedHashMap<String, DimensionConfig>();
    dimensions.put("year", DimensionConfig.builder()
        .name("year")
        .type(DimensionType.YEAR_RANGE)
        .start(2025)
        .end(2026)
        .dataLag(0)
        .build());
    dimensions.put("tablename", DimensionConfig.builder()
        .name("tablename")
        .type(DimensionType.LIST)
        .values(Arrays.asList("annual", "quarterly"))
        .build());
    dimensions.put("line_code", DimensionConfig.builder()
        .name("line_code")
        .type(DimensionType.CUSTOM)
        .properties(properties)
        .build());
    return dimensions;
  }
}
