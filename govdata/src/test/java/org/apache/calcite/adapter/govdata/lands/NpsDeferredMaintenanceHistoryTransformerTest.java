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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class NpsDeferredMaintenanceHistoryTransformerTest {

  private static final String HEADING = "Table 2. NPS Deferred Maintenance Estimates, FY2023-FY2025\n"
      + "($ in billions; nominal and inflation-adjusted 2025 dollars)\n";

  private static final String TEXT =
      "Table 2. NPS Deferred Maintenance Estimates, FY2023-FY2025 ........ 3\n"
      + "Intro text\n" + HEADING
      + " Nominal $ Inflation-Adjusted $ \n"
      + "FY2023 23.258 24.170 \nFY2024 22.988 23.570 \nFY2025 24.237 24.237 \n"
      + "Change, FY2023-FY2025 +0.979 +0.067\n";

  @Test void parsesRowsAndSkipsTableOfContentsEntry() {
    ArrayNode rows = NpsDeferredMaintenanceHistoryTransformer.parseTable(TEXT, "u");
    assertEquals(3, rows.size());
    JsonNode fy23 = rows.get(0);
    assertEquals(2023, fy23.get("fiscal_year").asInt());
    assertEquals(23258000000L, fy23.get("dmr_nominal_usd").asLong());
    assertEquals(24170000000L, fy23.get("dmr_real_usd").asLong());
    assertEquals(2025, fy23.get("real_dollar_year").asInt());
    assertTrue(fy23.get("method_changed").asBoolean());
    assertFalse(rows.get(1).get("method_changed").asBoolean());
    assertTrue(rows.get(1).get("method_change_note").isNull());
  }

  @Test void missingFiscalYearThrows() {
    String gap = TEXT.replace("FY2024 22.988 23.570 \n", "");
    assertThrows(IllegalStateException.class,
        () -> NpsDeferredMaintenanceHistoryTransformer.parseTable(gap, "u"));
  }

  @Test void noTableThrows() {
    assertThrows(IllegalStateException.class,
        () -> NpsDeferredMaintenanceHistoryTransformer.parseTable("nothing here", "u"));
  }
}
