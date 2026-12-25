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

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link FdaNovelDrugApprovalsTransformer}. */
@Tag("unit")
class FdaNovelDrugApprovalsTransformerTest {

  private static final String[] HEADERS = {
      "Proprietary  Name", "Active Ingredient/Moiety", "Applicant", "NDA/BLA",
      " Application Number(1)", " Application Number(2)", " Application Number(3)",
      "Dosage Form(1)", "Route of Administration(1)", "Dosage Form(2)",
      "Route of Administration(2)", "Dosage Form(3)", "Route of Administration(3)",
      "FDA Receipt Date", "FDA Approval Date", "Approval Year", "Abbreviated Indication(s)",
      "Approved Use(s)", "Review Designation", "Orphan Drug Designation", "Accelerated Approval",
      "Breakthrough Therapy Designation", "Fast Track Designation",
      "Qualified Infectious Disease Product", "Issued a Priority Review Voucher",
      "Redeemed a Priority Review Voucher", "Notes"};

  private static XSSFWorkbook workbook(String[] headers, Object[]... rows) {
    XSSFWorkbook wb = new XSSFWorkbook();
    Sheet sheet = wb.createSheet("2025 Compilation");
    Row h = sheet.createRow(0);
    for (int i = 0; i < headers.length; i++) {
      h.createCell(i).setCellValue(headers[i]);
    }
    for (int r = 0; r < rows.length; r++) {
      Row row = sheet.createRow(r + 1);
      for (int i = 0; i < rows[r].length; i++) {
        Object v = rows[r][i];
        if (v instanceof Number) {
          row.createCell(i).setCellValue(((Number) v).doubleValue());
        } else if (v != null) {
          row.createCell(i).setCellValue((String) v);
        }
      }
    }
    return wb;
  }

  private static Object[] drug(String name, String kind, Object app1, Object app2, Object receipt,
      Object approval, int year, String designation) {
    return new Object[] {name, "ingredient", "Sponsor", kind, app1, app2, null, "Tablet", "Oral",
        null, null, null, null, receipt, approval, year, "ind", "uses", designation, "No", "No",
        "N/A", "No", "N/A", "N/A", "N/A", null};
  }

  @Test void numericAndTextDatesAndApplicationNumbers() throws Exception {
    // 38471 = 2005-04-29, 38653 = 2005-10-28
    XSSFWorkbook wb = workbook(HEADERS,
        drug("Arranon", "NDA", 21877, null, 38471, 38653, 2005, "Priority"),
        drug("Andembry", "BLA", 761390, 761391, "10/13/2023", "6/16/2025", 2025,
            "Priority (used priority review voucher)"));
    ArrayNode rows = new FdaNovelDrugApprovalsTransformer().parse(wb.getSheetAt(0));
    wb.close();
    assertEquals(2, rows.size());
    JsonNode a = rows.get(0);
    assertEquals("NDA021877", a.get("application_number").asText());
    assertTrue(a.get("application_number_2").isNull());
    assertEquals("2005-04-29", a.get("receipt_date").asText());
    assertEquals("2005-10-28", a.get("approval_date").asText());
    assertEquals(182, a.get("review_days").asInt());
    assertEquals("PRIORITY", a.get("review_priority").asText());
    JsonNode b = rows.get(1);
    assertEquals("BLA761390", b.get("application_number").asText());
    assertEquals("BLA761391", b.get("application_number_2").asText());
    assertEquals("2023-10-13", b.get("receipt_date").asText());
    assertEquals("Priority (used priority review voucher)",
        b.get("review_designation").asText());
    assertEquals("PRIORITY", b.get("review_priority").asText());
  }

  @Test void standardDesignationIsStandard() throws Exception {
    XSSFWorkbook wb = workbook(HEADERS,
        drug("Renormax", "NDA", 20240, null, 33603, 34697, 1994, "Standard"));
    ArrayNode rows = new FdaNovelDrugApprovalsTransformer().parse(wb.getSheetAt(0));
    wb.close();
    assertEquals("NDA020240", rows.get(0).get("application_number").asText());
    assertEquals("STANDARD", rows.get(0).get("review_priority").asText());
  }

  @Test void missingHeaderFails() throws Exception {
    String[] headers = HEADERS.clone();
    headers[14] = "Approved On";
    XSSFWorkbook wb = workbook(headers,
        drug("Renormax", "NDA", 20240, null, 33603, 34697, 1994, "Standard"));
    assertThrows(IllegalStateException.class,
        () -> new FdaNovelDrugApprovalsTransformer().parse(wb.getSheetAt(0)));
    wb.close();
  }
}
