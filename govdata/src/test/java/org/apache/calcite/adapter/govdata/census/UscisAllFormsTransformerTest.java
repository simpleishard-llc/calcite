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
package org.apache.calcite.adapter.govdata.census;

import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFRichTextString;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link UscisAllFormsTransformer}. */
@Tag("unit")
class UscisAllFormsTransformerTest {

  private static final String[] HEADERS = {"Category and Form Number", "Description",
      "Forms Received", "Approved", "Denied", "Total Completions", "Pending", "Processing Time",
      "Forms Received", "Approved", "Denied", "Total Completions", "Pending"};

  private static XSSFRichTextString footnoted(XSSFWorkbook wb, String text, String marker) {
    XSSFFont plain = wb.createFont();
    XSSFFont sup = wb.createFont();
    sup.setTypeOffset(Font.SS_SUPER);
    XSSFRichTextString s = new XSSFRichTextString();
    s.append(text, plain);
    s.append(marker, sup);
    return s;
  }

  private static void row(Sheet sheet, int r, Object... values) {
    Row row = sheet.createRow(r);
    for (int i = 0; i < values.length; i++) {
      Object v = values[i];
      if (v instanceof Number) {
        row.createCell(i).setCellValue(((Number) v).doubleValue());
      } else if (v instanceof XSSFRichTextString) {
        row.createCell(i).setCellValue((XSSFRichTextString) v);
      } else if (v != null) {
        row.createCell(i).setCellValue((String) v);
      }
    }
  }

  private static Sheet report(XSSFWorkbook wb, Object deniedMarker) {
    Sheet sheet = wb.createSheet("FY24Q1");
    row(sheet, 0, "Number of Service-wide Forms");
    row(sheet, 2, "October 1, 2023 - December 31, 2023");
    Object[] header = Arrays.copyOf(HEADERS, HEADERS.length, Object[].class);
    header[6] = footnoted(wb, "Pending", "5");
    row(sheet, 4, header);
    row(sheet, 5, "TOTAL", null, 3013379, 2475577.752151262, 298221.2478, 2815671, 9341448,
        "N/A", 3013379, 2475577.75, 298221.25, 2815671, 9341448);
    row(sheet, 6, "Humanitarian");
    row(sheet, 7, footnoted(wb, "I-589", "12"), "Application for Asylum", 100, deniedMarker, "H",
        50, 1117565, 14.25, 100, "D", "H", 50, 1117565);
    row(sheet, 8, "Table Key:");
    row(sheet, 9, "N/A Not available");
    return sheet;
  }

  @Test void parsesTotalAndFormLines() throws Exception {
    try (XSSFWorkbook wb = new XSSFWorkbook()) {
      List<Map<String, Object>> rows =
          UscisAllFormsTransformer.parseSheet(report(wb, "D"), 2024, 1);
      assertEquals(2, rows.size());
      Map<String, Object> total = rows.get(0);
      assertEquals("TOTAL", total.get("form_number"));
      assertEquals("TOTAL", total.get("form_category"));
      assertNull(total.get("form_title"));
      assertEquals(2475578L, total.get("approved"));
      assertEquals(9341448L, total.get("pending"));
      assertNull(total.get("processing_time_months"));
      assertEquals("processing_time_months=N/A", total.get("withheld_values"));
      Map<String, Object> asylum = rows.get(1);
      assertEquals("I-589", asylum.get("form_number"));
      assertEquals("Humanitarian", asylum.get("form_category"));
      assertNull(asylum.get("approved"));
      assertNull(asylum.get("denied"));
      assertEquals(14.3, asylum.get("processing_time_months"));
      assertEquals("approved=D;denied=H;ytd_approved=D;ytd_denied=H",
          asylum.get("withheld_values"));
    }
  }

  @Test void rejectsAnUnknownMarker() throws Exception {
    try (XSSFWorkbook wb = new XSSFWorkbook()) {
      Sheet sheet = report(wb, "X");
      IllegalStateException e = assertThrows(IllegalStateException.class,
          () -> UscisAllFormsTransformer.parseSheet(sheet, 2024, 1));
      assertTrue(e.getMessage().contains("unrecognised value 'X'"), e.getMessage());
    }
  }

  @Test void rejectsAWorkbookForAnotherQuarter() throws Exception {
    try (XSSFWorkbook wb = new XSSFWorkbook()) {
      Sheet sheet = report(wb, "D");
      IllegalStateException e = assertThrows(IllegalStateException.class,
          () -> UscisAllFormsTransformer.parseSheet(sheet, 2024, 2));
      assertTrue(e.getMessage().contains("March 31, 2024"), e.getMessage());
    }
  }

  @Test void buildsUrls() {
    assertEquals("https://www.uscis.gov/sites/default/files/document/reports/"
            + "quarterly_all_forms_fy2024_q2.xlsx",
        UscisAllFormsTransformer.workbookUrl("reports", 2024, 2, ""));
  }
}
