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

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionType;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for {@link AcsLanguageGeographyResolver}. */
@Tag("unit")
class AcsLanguageGeographyResolverTest {

  private static List<String> resolve(String type, int publishYear, String geography, int lag) {
    DimensionConfig config = DimensionConfig.builder()
        .name("geo_for")
        .type(DimensionType.CUSTOM)
        .dataLag(lag)
        .build();
    Map<String, String> context = new LinkedHashMap<String, String>();
    context.put("type", type);
    context.put("year", String.valueOf(publishYear));
    context.put("geography", geography);
    return new AcsLanguageGeographyResolver().resolve("geo_for", config, context, null);
  }

  @Test void fiveYearSubStateStopsAfterVintage2015() {
    assertEquals(Collections.singletonList("county"), resolve("acs", 2017, "county", 2));
    assertEquals(Collections.emptyList(), resolve("acs", 2018, "county", 2));
    assertEquals(Collections.emptyList(), resolve("acs", 2018, "metro", 2));
    assertEquals(Collections.singletonList("state"), resolve("acs", 2026, "state", 2));
    assertEquals(Collections.singletonList("us"), resolve("acs", 2026, "us", 2));
  }

  @Test void oneYearRequestsEveryGeography() {
    assertEquals(Collections.singletonList("county"), resolve("acs1", 2026, "county", 1));
    assertEquals(Collections.singletonList(AcsLanguageGeographyResolver.METRO_FOR),
        resolve("acs1", 2026, "metro", 1));
  }

  @Test void missingContextFails() {
    assertThrows(IllegalStateException.class, () ->
        new AcsLanguageGeographyResolver().resolve("geo_for",
            DimensionConfig.builder().name("geo_for").type(DimensionType.CUSTOM).build(),
            Collections.<String, String>emptyMap(), null));
  }
}
