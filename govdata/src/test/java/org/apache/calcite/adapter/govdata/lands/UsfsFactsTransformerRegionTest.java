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
package org.apache.calcite.adapter.govdata.lands;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Unit tests for {@link UsfsFactsTransformer}. */
@Tag("unit")
class UsfsFactsTransformerRegionTest {

  @Test void mapsRegionAlongsideForestNumber() throws IOException {
    Map<String, Object> row = new UsfsFactsTransformer().mapAttributes(
        new ObjectMapper().readTree(
            "{\"admin_region_code\":\"06\",\"admin_forest_code\":\"18\"}"));
    assertEquals("06", row.get("region"));
    assertEquals("18", row.get("forest_code"));
  }
}
