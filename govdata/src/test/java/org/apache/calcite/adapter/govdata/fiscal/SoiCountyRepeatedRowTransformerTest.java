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
package org.apache.calcite.adapter.govdata.fiscal;

import org.apache.calcite.adapter.file.etl.RowContext;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for {@link SoiCountyRepeatedRowTransformer}. */
@Tag("unit")
class SoiCountyRepeatedRowTransformerTest {

  private final SoiCountyRepeatedRowTransformer transformer =
      new SoiCountyRepeatedRowTransformer();
  private final RowContext context = RowContext.builder().build();

  private static Map<String, Object> row(String county, String stub, String n1) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("STATEFIPS", "48");
    row.put("COUNTYFIPS", county);
    row.put("agi_stub", stub);
    row.put("N1", n1);
    return row;
  }

  private int emitted(Map<String, Object> row) {
    return transformer.transform(row, context).size();
  }

  @Test void identicalRepeatIsDropped() {
    assertEquals(1, emitted(row("301", "1", "0.0000")));
    assertEquals(0, emitted(row("301", "1", "0.0000")));
  }

  @Test void otherKeysPass() {
    assertEquals(1, emitted(row("301", "1", "0.0000")));
    assertEquals(1, emitted(row("301", "2", "0.0000")));
    assertEquals(1, emitted(row("303", "1", "0.0000")));
  }

  @Test void conflictingRepeatFails() {
    emitted(row("301", "1", "0.0000"));
    assertThrows(IllegalStateException.class,
        () -> emitted(row("301", "1", "10.0000")));
  }

  @Test void missingKeyFieldFails() {
    Map<String, Object> row = row("301", "1", "0.0000");
    row.remove("COUNTYFIPS");
    assertThrows(IllegalStateException.class, () -> emitted(row));
  }
}
