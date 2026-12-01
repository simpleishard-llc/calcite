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
package org.apache.calcite.adapter.govdata.fec;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests {@link CalAccessFilerRepeatedRowTransformer}. */
@Tag("unit")
class CalAccessFilerRepeatedRowTransformerTest {

  private final CalAccessFilerRepeatedRowTransformer transformer =
      new CalAccessFilerRepeatedRowTransformer();

  private static Map<String, Object> row(String filerId, String name, String city) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("FILER_ID", filerId);
    row.put("NAML", name);
    row.put("CITY", city);
    return row;
  }

  private int emitted(Map<String, Object> row) {
    // The transformer does not read the context.
    return transformer.transform(row, null).size();
  }

  @Test void repeatedRowIsEmittedOnce() {
    assertEquals(1, emitted(row("1", "ACME PAC", "FRESNO")));
    assertEquals(0, emitted(row("1", "ACME PAC", "FRESNO")));
  }

  @Test void rowsDifferingInAnyFieldAreKept() {
    assertEquals(1, emitted(row("1", "ACME PAC", "FRESNO")));
    assertEquals(1, emitted(row("1", "ACME PAC", "HEMET")));
    assertEquals(1, emitted(row("2", "ACME PAC", "FRESNO")));
  }

  @Test void paddingAndBlankFieldsDoNotDistinguishRows() {
    assertEquals(1, emitted(row("1", "ACME PAC", null)));
    assertEquals(0, emitted(row("1", "ACME PAC  ", " ")));
    assertEquals(0, emitted(row("1", "ACME PAC", "     -    ")));
  }

  @Test void valuesDoNotCrossFieldBoundaries() {
    assertEquals(1, emitted(row("1", "AB", "C")));
    assertEquals(1, emitted(row("1", "A", "BC")));
  }
}
