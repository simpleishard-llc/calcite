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

import org.apache.calcite.adapter.file.etl.RowContext;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for {@link AcsYearBuiltBinTransformer}. */
@Tag("unit")
class AcsYearBuiltBinTransformerTest {

  private static Map<String, Object> row(String e2, String m2, String e3, String m3) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("B25034_002E", e2);
    row.put("B25034_002M", m2);
    row.put("B25034_003E", e3);
    row.put("B25034_003M", m3);
    row.put("B25034_004E", "900");
    return row;
  }

  private static Map<String, Object> transform(Map<String, Object> row, String vintage) {
    Map<String, String> dimensions = new LinkedHashMap<String, String>();
    dimensions.put("effective_year", vintage);
    RowContext context = RowContext.builder().dimensionValues(dimensions).build();
    return new AcsYearBuiltBinTransformer().transform(row, context).get(0);
  }

  @Test void sumsNewestBinsThrough2019() {
    Map<String, Object> out = transform(row("100", "30", "250", "40"), "2019");
    assertNull(out.get("B25034_002E"));
    assertNull(out.get("B25034_002M"));
    assertEquals("350", out.get("B25034_003E"));
    assertEquals("50", out.get("B25034_003M"));
    assertEquals("900", out.get("B25034_004E"));
  }

  @Test void nullsMarginWhenEitherMarginIsSentinel() {
    Map<String, Object> out = transform(row("100", "-555555555", "250", "40"), "2015");
    assertEquals("350", out.get("B25034_003E"));
    assertNull(out.get("B25034_003M"));
  }

  @Test void nullsBothBinsFor2020() {
    Map<String, Object> out = transform(row("100", "30", "250", "40"), "2020");
    assertNull(out.get("B25034_002E"));
    assertNull(out.get("B25034_002M"));
    assertNull(out.get("B25034_003E"));
    assertNull(out.get("B25034_003M"));
  }

  @Test void passesThroughFrom2021() {
    Map<String, Object> out = transform(row("100", "30", "250", "40"), "2021");
    assertEquals("100", out.get("B25034_002E"));
    assertEquals("250", out.get("B25034_003E"));
  }

  @Test void failsWithoutVintage() {
    assertThrows(IllegalStateException.class,
        () -> transform(row("100", "30", "250", "40"), null));
  }

  @Test void failsWhenAnExpectedVariableIsMissing() {
    Map<String, Object> row = row("100", "30", "250", "40");
    row.remove("B25034_003E");
    assertThrows(IllegalStateException.class, () -> transform(row, "2018"));
  }
}
