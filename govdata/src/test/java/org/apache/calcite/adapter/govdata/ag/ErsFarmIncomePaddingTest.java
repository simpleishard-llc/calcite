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
package org.apache.calcite.adapter.govdata.ag;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Field cleanup in {@link ErsFarmIncomeProvider}. */
@Tag("unit")
class ErsFarmIncomePaddingTest {

  @Test void stripsNonBreakingSpacePadding() {
    String[] fields = {"2024", "US", "k", "total", "cat", "sub", "12.5",
        "$1,000     ", "  ", "ERS", "1.0"};
    int[] index = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10};

    Map<String, Object> row = ErsFarmIncomeProvider.toRow(fields, index);

    assertEquals("$1,000", row.get("unit_desc"));
    assertNull(row.get("publication_date"));
    assertEquals(Double.valueOf(12.5), row.get("amount"));
  }
}
