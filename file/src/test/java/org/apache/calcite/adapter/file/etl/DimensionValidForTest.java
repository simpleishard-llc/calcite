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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for a dimension's {@code validFor} restriction and {@code publicationLagMonths}. */
@Tag("unit")
class DimensionValidForTest {

  private static Map<String, Object> list(String... values) {
    Map<String, Object> map = new LinkedHashMap<String, Object>();
    map.put("type", "list");
    map.put("values", Arrays.asList(values));
    return map;
  }

  private static Map<String, DimensionConfig> dimensions(Object validForValues) {
    Map<String, Object> child = list("x", "y", "us");
    Map<String, Object> validFor = new LinkedHashMap<String, Object>();
    validFor.put("dimension", "level");
    validFor.put("values", validForValues);
    child.put("validFor", validFor);
    Map<String, Object> dimensions = new LinkedHashMap<String, Object>();
    dimensions.put("level", list("state", "national"));
    dimensions.put("area", child);
    return DimensionConfig.fromDimensionsMap(dimensions);
  }

  @Test void expandsOnlyTheAllowedPairs() {
    Map<String, Object> allowed = new LinkedHashMap<String, Object>();
    allowed.put("state", Arrays.asList("x", "y"));
    allowed.put("national", Collections.singletonList("us"));

    List<Map<String, String>> combos = new DimensionIterator().expand(dimensions(allowed));

    assertEquals(
        "[{level=state, area=x}, {level=state, area=y}, {level=national, area=us}]",
        combos.toString());
  }

  @Test void failsWhenAParentValueIsNotListed() {
    Map<String, Object> allowed = new LinkedHashMap<String, Object>();
    allowed.put("state", Arrays.asList("x", "y"));

    assertThrows(IllegalStateException.class,
        () -> new DimensionIterator().expand(dimensions(allowed)));
  }

  @Test void rejectsAMalformedDeclaration() {
    assertThrows(IllegalArgumentException.class, () -> dimensions("x"));
  }

  @Test void rejectsANegativePublicationLag() {
    Map<String, Object> year = new LinkedHashMap<String, Object>();
    year.put("type", "yearRange");
    year.put("publicationLagMonths", -1);

    assertThrows(IllegalArgumentException.class,
        () -> DimensionConfig.fromMap("year", year));
  }
}
