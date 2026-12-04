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

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests unpivoting the Census STC historical workbook. */
@Tag("unit")
class StateTaxCollectionsProviderTest {

  private static final String[] CODES =
      {"Year", "State", "Name", "FY Ending Date", "C105", "T01", "T40", "T41"};
  private static final String[] LABELS =
      {"", "", "", "", "Total Taxes", "Property Tax (T01)", "Individual Income Tax (T40)",
          "Corp Net Income Tax (T41)"};

  private static void put(Sheet sheet, int index, Object... values) {
    Row row = sheet.createRow(index);
    for (int i = 0; i < values.length; i++) {
      if (values[i] instanceof Number) {
        row.createCell(i).setCellValue(((Number) values[i]).doubleValue());
      } else {
        row.createCell(i).setCellValue((String) values[i]);
      }
    }
  }

  private static List<Map<String, Object>> parse(Object... stateRow) throws IOException {
    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
      Sheet sheet = workbook.createSheet();
      put(sheet, 0, (Object[]) CODES);
      put(sheet, 1, (Object[]) LABELS);
      put(sheet, 2, 2025, 0, "US STATE GOVTS", "N/A", 9, 1, 2, 3);
      put(sheet, 3, stateRow);
      return StateTaxCollectionsProvider.parse(sheet);
    }
  }

  @Test void unpivotsItemColumnsAndSkipsTotals() throws IOException {
    List<Map<String, Object>> rows =
        parse(2025, 33, "NY STATE GOVT", 33125, 61201732, "X", 61201732, -11111);

    assertEquals(3, rows.size());
    assertEquals("36", rows.get(1).get("state_fips"));
    assertEquals("2025-03-31", rows.get(1).get("fiscal_year_end"));
    assertEquals("Individual Income Tax", rows.get(1).get("item_name"));
    assertEquals("INCOME", rows.get(1).get("tax_category"));
    assertEquals(Long.valueOf(61201732L), rows.get(1).get("amount_thousands"));
    assertEquals("NOT_APPLICABLE", rows.get(0).get("value_status"));
    assertNull(rows.get(0).get("amount_thousands"));
    assertEquals("NOT_PUBLISHED", rows.get(2).get("value_status"));
    assertNull(rows.get(2).get("amount_thousands"));
  }

  @Test void unreadableAmountFails() {
    assertThrows(IOException.class,
        () -> parse(2025, 33, "NY STATE GOVT", 33125, 1, "n.a.", 2, 3));
  }

  @Test void unknownStateFails() {
    assertThrows(IOException.class,
        () -> parse(2025, 9, "ZZ STATE GOVT", 63025, 1, 1, 2, 3));
  }

  @Test void fiscalYearEndMustMatchTheYear() throws IOException {
    assertEquals("1959-09-30", StateTaxCollectionsProvider.fiscalYearEnd("93059", 1959));
    assertEquals("1954-09-30", StateTaxCollectionsProvider.fiscalYearEnd("93054", 1955));
    assertEquals("2024-12-31", StateTaxCollectionsProvider.fiscalYearEnd("123124", 2024));
    assertThrows(IOException.class,
        () -> StateTaxCollectionsProvider.fiscalYearEnd("63023", 2025));
  }
}
