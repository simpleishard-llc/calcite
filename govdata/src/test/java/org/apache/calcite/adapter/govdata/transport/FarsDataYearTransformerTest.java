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
package org.apache.calcite.adapter.govdata.transport;

import org.apache.calcite.adapter.file.etl.RowContext;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests {@link FarsDataYearTransformer}. */
@Tag("unit")
class FarsDataYearTransformerTest {

  @Test void addsEffectiveYear() {
    Map<String, String> dimensions = new HashMap<String, String>();
    dimensions.put("year", "2026");
    dimensions.put("effective_year", "2009");
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("TRAV_SP", "98");
    Map<String, Object> out = new FarsDataYearTransformer()
        .transform(row, RowContext.builder().dimensionValues(dimensions).build()).get(0);
    assertEquals("2009", out.get("DATA_YEAR"));
    assertEquals("98", out.get("TRAV_SP"));
  }

  @Test void failsWithoutEffectiveYear() {
    assertThrows(IllegalStateException.class,
        () -> new FarsDataYearTransformer()
            .transform(new LinkedHashMap<String, Object>(), RowContext.builder().build()));
  }
}
