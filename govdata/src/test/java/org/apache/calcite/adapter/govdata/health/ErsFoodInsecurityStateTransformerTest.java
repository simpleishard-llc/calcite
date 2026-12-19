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
package org.apache.calcite.adapter.govdata.health;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link ErsFoodInsecurityStateTransformer}. */
@Tag("unit")
class ErsFoodInsecurityStateTransformerTest {

  private static final String[] STATES = {
      "AL", "AK", "AZ", "AR", "CA", "CO", "CT", "DE", "DC", "FL", "GA", "HI", "ID", "IL", "IN",
      "IA", "KS", "KY", "LA", "ME", "MD", "MA", "MI", "MN", "MS", "MO", "MT", "NE", "NV", "NH",
      "NJ", "NM", "NY", "NC", "ND", "OH", "OK", "OR", "PA", "RI", "SC", "SD", "TN", "TX", "UT",
      "VT", "VA", "WA", "WV", "WI", "WY"};

  private final ErsFoodInsecurityStateTransformer transformer =
      new ErsFoodInsecurityStateTransformer();

  private static void dataRow(Sheet s, String label, boolean yes) {
    Row r = s.createRow(s.getLastRowNum() + 1);
    r.createCell(0).setCellValue(label);
    r.createCell(1).setCellValue(2075000d);
    r.createCell(2).setCellValue(1886d);
    r.createCell(3).setCellValue(12.09);
    r.createCell(4).setCellValue(yes ? "Yes" : "No");
    r.createCell(5).setCellValue(2.2);
    r.createCell(6).setCellValue(4.6);
    r.createCell(7).setCellValue("No");
    r.createCell(8).setCellValue(1.3);
  }

  private static Sheet sheet(String title, String firstHeader, int states) {
    Workbook wb = new HSSFWorkbook();
    Sheet s = wb.createSheet("Map Data");
    s.createRow(0).createCell(0).setCellValue(title);
    String[] h = {firstHeader, "Number of households (average 2022-2024)1", "Number Interviewed",
        "Food insecurity prevalence (percent)", "Statistical significance indicator for food insecurity prevalence",
        "Margin of error2 for food insecurity prevalence (percentage points)",
        "Very low food security prevalence (percent)",
        "Statistical significance indicator for very low food security prevalence",
        "Margin of error2 for very low food security prevalence (percentage points)"};
    Row hr = s.createRow(1);
    for (int c = 0; c < h.length; c++) {
      hr.createCell(c).setCellValue(h[c]);
    }
    dataRow(s, "U.S.", false);
    for (int i = 0; i < states; i++) {
      dataRow(s, STATES[i], i == 0);
    }
    s.createRow(s.getLastRowNum() + 1).createCell(0)
        .setCellValue("1Totals exclude households for which food security status is unknown");
    return s;
  }

  @Test void readsNationalAndStateRowsWithPeriod() {
    Sheet s = sheet("Prevalence ... by State, average 2022\u20132024", "State", STATES.length);
    ArrayNode rows = transformer.parseSheet(s, "test");
    assertEquals(52, rows.size());
    JsonNode us = rows.get(0);
    assertEquals("national", us.get("geo_level").asText());
    assertFalse(us.has("state_fips"));
    assertEquals(2022, us.get("period_start_year").asInt());
    assertEquals(2024, us.get("period_end_year").asInt());
    JsonNode al = rows.get(1);
    assertEquals("01", al.get("state_fips").asText());
    assertTrue(al.get("food_insecurity_significant_vs_us").asBoolean());
    assertEquals(12.09, al.get("food_insecurity_pct").asDouble(), 1e-9);
    assertEquals(2075000L, al.get("households").asLong());
    assertEquals("11", rows.get(9).get("state_fips").asText());
  }

  @Test void failsWhenAJurisdictionIsMissing() {
    Sheet s = sheet("by State, average 2022-2024", "State", STATES.length - 1);
    assertThrows(IllegalStateException.class, () -> transformer.parseSheet(s, "test"));
  }

  @Test void failsWhenHeadersChange() {
    Sheet s = sheet("by State, average 2022-2024", "Area", STATES.length);
    assertThrows(IllegalStateException.class, () -> transformer.parseSheet(s, "test"));
  }

  @Test void failsWhenTitleHasNoPeriod() {
    Sheet s = sheet("by State", "State", STATES.length);
    assertThrows(IllegalStateException.class, () -> transformer.parseSheet(s, "test"));
  }
}
