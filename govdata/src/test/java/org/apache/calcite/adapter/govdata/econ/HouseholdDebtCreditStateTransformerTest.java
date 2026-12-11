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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class HouseholdDebtCreditStateTransformerTest {

  private static void row(Sheet sheet, int r, Object... values) {
    Row row = sheet.createRow(r);
    for (int c = 0; c < values.length; c++) {
      if (values[c] instanceof Number) {
        row.createCell(c).setCellValue(((Number) values[c]).doubleValue());
      } else if (values[c] != null) {
        row.createCell(c).setCellValue(values[c].toString());
      }
    }
  }

  /** A state sheet laid out like the real one: banner rows, header, states, allUS. */
  private static void stateSheet(XSSFWorkbook wb, String name, double base) {
    Sheet s = wb.createSheet(name);
    row(s, 1, "NEW YORK FED  ECONOMIC RESEARCH");
    row(s, 5, "Citation: State Level Household Debt Statistics 2003-2025");
    row(s, 8, "state", "Q4_2003", "Q4_2025");
    row(s, 9, "AK", base + 1, base + 2);
    // a blank cell (no value for that state and year) yields no row
    row(s, 10, "AL", base + 3, null);
    row(s, 11, "DC", base + 5, base + 6);
    row(s, 12, "allUS", base + 7, base + 8);
  }

  private static File workbook(String... skipSheets) throws Exception {
    XSSFWorkbook wb = new XSSFWorkbook();
    wb.createSheet("Cover Sheet");
    for (HouseholdDebtCreditStateTransformer.SheetSpec spec
        : HouseholdDebtCreditStateTransformer.SHEETS) {
      boolean skip = false;
      for (String k : skipSheets) {
        skip |= k.equals(spec.sheet);
      }
      if (!skip) {
        stateSheet(wb, spec.sheet, "population".equals(spec.sheet) ? 1000 : 10);
      }
    }
    File f = Files.createTempFile("hhdc-state-test-", ".xlsx").toFile();
    f.deleteOnExit();
    try (OutputStream out = new FileOutputStream(f)) {
      wb.write(out);
    }
    wb.close();
    return f;
  }

  private static List<Map<String, Object>> collect(File wb, int year) throws Exception {
    List<Map<String, Object>> all = new ArrayList<Map<String, Object>>();
    for (HouseholdDebtCreditStateTransformer.SheetSpec spec
        : HouseholdDebtCreditStateTransformer.SHEETS) {
      HouseholdDebtCreditStateTransformer.SheetCollector c =
          new HouseholdDebtCreditStateTransformer.SheetCollector(spec, year);
      HouseholdDebtCreditTransformer.readRows(wb, spec.sheet, c::accept);
      c.finish();
      all.addAll(c.rows);
    }
    return all;
  }

  private static Map<String, Object> find(List<Map<String, Object>> rows, String state,
      String metric, String loanType) {
    for (Map<String, Object> r : rows) {
      if (state.equals(r.get("state")) && metric.equals(r.get("metric"))
          && loanType.equals(r.get("loan_type"))) {
        return r;
      }
    }
    return null;
  }

  @Test void mapsSheetsToMetricsAndSkipsNationalRowAndBlankCells() throws Exception {
    List<Map<String, Object>> rows = collect(workbook(), 2025);
    // 10 sheets x (AK, DC) with AL blank and allUS dropped
    assertEquals(20, rows.size());
    Map<String, Object> cc = find(rows, "DC", "balance_per_capita", "credit_card");
    assertNotNull(cc);
    assertEquals(16.0, ((Double) cc.get("value")).doubleValue(), 0.0);
    assertEquals("usd", cc.get("unit"));
    assertEquals(Integer.valueOf(2025), cc.get("year"));
    Map<String, Object> sl = find(rows, "AK", "pct_balance_90plus_delinquent", "student_loan");
    assertNotNull(sl);
    assertEquals("percent", sl.get("unit"));
    Map<String, Object> pop = find(rows, "AK", "panel_consumers", "total");
    assertNotNull(pop);
    assertEquals("consumers", pop.get("unit"));
    assertNull(find(rows, "AL", "balance_per_capita", "auto"));
    assertNull(find(rows, "allUS", "balance_per_capita", "auto"));
  }

  @Test void yearSelectsItsOwnColumn() throws Exception {
    List<Map<String, Object>> rows = collect(workbook(), 2003);
    assertEquals(30, rows.size());
    Map<String, Object> al = find(rows, "AL", "balance_per_capita", "auto");
    assertNotNull(al);
    assertEquals(13.0, ((Double) al.get("value")).doubleValue(), 0.0);
  }

  @Test void yearAbsentFromWorkbookEmitsNothingOnEverySheet() throws Exception {
    assertTrue(collect(workbook(), 2026).isEmpty());
  }

  @Test void missingSheetIsAnError() throws Exception {
    File wb = workbook("auto_delinq");
    assertThrows(java.io.IOException.class, () -> collect(wb, 2025));
  }
}
