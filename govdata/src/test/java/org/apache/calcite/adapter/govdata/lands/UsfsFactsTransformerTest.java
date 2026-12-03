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

/** Tests for {@link UsfsFactsTransformer}. */
@Tag("unit")
class UsfsFactsTransformerTest {

  @Test void keepsActivityControlNumberAlongsideFactsId() throws IOException {
    Map<String, Object> row = new UsfsFactsTransformer().mapAttributes(new ObjectMapper().readTree(
        "{\"activity_cn\":\"5354848010602\",\"facts_id\":\"URARES2016\"}"));
    assertEquals("5354848010602", row.get("activity_cn"));
    assertEquals("URARES2016", row.get("facts_id"));
  }
}
