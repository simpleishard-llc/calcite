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

import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link UscisN400Transformer} and {@link UscisAllFormsTransformer}. */
@Tag("unit")
class UscisN400AllFormsTransformerTest {

  private static Map<String, Object> find(List<Map<String, Object>> rows, String key,
      String value, String category) {
    for (Map<String, Object> r : rows) {
      if (value.equals(r.get(key)) && category.equals(r.get("category"))) {
        return r;
      }
    }
    throw new AssertionError("no row with " + key + "=" + value + " category=" + category);
  }

  @Test void stripsFootnoteDigitsFromFormNumbers() {
    assertEquals("N-400", UscisAllFormsTransformer.formNumber("N-40020"));
    assertEquals("I-526", UscisAllFormsTransformer.formNumber("I-5269"));
    assertEquals("I-600", UscisAllFormsTransformer.formNumber("I-6007"));
    assertEquals("DS-230 (IV)", UscisAllFormsTransformer.formNumber("DS-230 (IV)24"));
    assertEquals("Legalization", UscisAllFormsTransformer.formNumber("Legalization13"));
    assertEquals("I-90", UscisAllFormsTransformer.formNumber("I-90"));
    assertEquals("I-130", UscisAllFormsTransformer.formNumber("I-130"));
  }

  @Test void parsesN400FieldOffices() throws Exception {
    List<Map<String, Object>> rows = new ArrayList<>();
    try (InputStream in = getClass().getResourceAsStream(
            "/census/n400_performance_data_fy2026_q4_v1.xlsx");
         XSSFWorkbook wb = new XSSFWorkbook(in)) {
      UscisN400Transformer.parseSheet(wb.getSheetAt(0), 2026, 4, rows);
    }
    assertTrue(rows.size() > 100 && rows.size() % 3 == 0, "rows: " + rows.size());
    Map<String, Object> mga = find(rows, "field_office_code", "MGA", "Naturalization");
    assertEquals("Alabama", mga.get("state"));
    assertEquals("Montgomery", mga.get("field_office"));
    assertEquals(1028L, mga.get("receipts"));
    assertEquals(233L, mga.get("approvals"));
    assertEquals(4551L, mga.get("pending"));
    Map<String, Object> military = find(rows, "field_office_code", "MGA",
        "Naturalization (Military)");
    assertNull(military.get("denials"), "suppressed 'D' cell is null");
    assertEquals(533L, find(rows, "field_office_code", "MGA", "Total").get("approvals"));
    assertEquals("Alaska", find(rows, "field_office_code", "ANC", "Total").get("state"));
    assertEquals("Anchorage", find(rows, "field_office_code", "ANC", "Total").get("field_office"));
  }

  @Test void parsesAllFormsWithCategories() throws Exception {
    List<Map<String, Object>> rows = new ArrayList<>();
    try (InputStream in = getClass().getResourceAsStream(
            "/census/quarterly_all_forms_fy2024_q1.xlsx");
         XSSFWorkbook wb = new XSSFWorkbook(in)) {
      UscisAllFormsTransformer.parseSheet(wb.getSheetAt(0), 2024, 1, rows);
    }
    assertTrue(rows.size() > 50, "rows: " + rows.size());
    boolean sawN400 = false;
    for (Map<String, Object> r : rows) {
      assertTrue(r.get("category") != null && r.get("form_number") != null);
      assertTrue(!"TOTAL".equalsIgnoreCase((String) r.get("form_number")));
      if ("N-400".equals(r.get("form_number"))) {
        sawN400 = true;
        assertTrue((Long) r.get("forms_received") > 0);
      }
    }
    assertTrue(sawN400, "N-400 row present");
  }
}
