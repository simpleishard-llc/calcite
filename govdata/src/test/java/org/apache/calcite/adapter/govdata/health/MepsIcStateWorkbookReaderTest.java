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

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class MepsIcStateWorkbookReaderTest {

  private static final String[] SIZES = {"Total", "Less than 10 employees", "10-24 employees",
      "25-99 employees", "100-999 employees", "1000 or more employees",
      "Less than 50 employees", "50 or more employees"};

  private static byte[] workbook(String title, String[] single) throws Exception {
    try (XSSFWorkbook wb = new XSSFWorkbook()) {
      Sheet s = wb.createSheet("Table II");
      s.createRow(0).createCell(0).setCellValue(title);
      Row h = s.createRow(1);
      h.createCell(0).setCellValue("Table No.");
      h.createCell(1).setCellValue("Table Description");
      for (int i = 0; i < 8; i++) {
        h.createCell(2 + i).setCellValue(SIZES[i]);
        h.createCell(10 + i).setCellValue("Std. Err. " + SIZES[i]);
      }
      Row r = s.createRow(2);
      r.createCell(0).setCellValue("II.C.1");
      r.createCell(1).setCellValue("Average total single premium");
      for (int i = 0; i < 8; i++) {
        r.createCell(2 + i).setCellValue(single[i] + "\u00a0");
        r.createCell(10 + i).setCellValue(i == 1 ? "suppressed" : "195.47\u00a0");
      }
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      wb.write(out);
      return out.toByteArray();
    }
  }

  private static Map<String, String[]> tables() {
    Map<String, String[]> m = new LinkedHashMap<String, String[]>();
    m.put("II.C.1", new String[] {"tiic1", "single_premium", "dollars"});
    return m;
  }

  @Test void readsStateRowsWithSuppressionAndReliability() throws Exception {
    String[] v = {"7,645", "suppressed", "7,992", "7,490*", "7,782", "7,531", "7,959", "7,578"};
    byte[] xlsx = workbook("Table II. State of Alabama, private-sector data by firm size, 2023", v);
    List<Map<String, Object>> rows =
        MepsIcStateWorkbookReader.read(xlsx, 2023, "Alabama", tables(), "u");
    assertEquals(8, rows.size());
    Map<String, Object> total = rows.get(0);
    assertEquals(2023, total.get("survey_year"));
    assertEquals("tiic1", total.get("source_table"));
    assertEquals("single_premium", total.get("measure"));
    assertEquals("state", total.get("geo_level"));
    assertEquals("AL", total.get("state_abbr"));
    assertEquals("East South Central", total.get("census_division"));
    assertEquals("Total", total.get("firm_size"));
    assertEquals(7645.0, total.get("estimate"));
    assertEquals(195.47, total.get("std_error"));
    assertFalse((Boolean) total.get("low_reliability"));
    assertNull(rows.get(1).get("estimate"));
    assertNull(rows.get(1).get("std_error"));
    assertEquals(7490.0, rows.get(3).get("estimate"));
    assertTrue((Boolean) rows.get(3).get("low_reliability"));
  }

  @Test void nationalFileHasNoState() throws Exception {
    String[] v = {"8,000", "8", "8", "8", "8", "8", "8", "8"};
    byte[] xlsx = workbook(
        "Table II. State of United States, private-sector data by firm size, 2023", v);
    Map<String, Object> r =
        MepsIcStateWorkbookReader.read(xlsx, 2023, "United States", tables(), "u").get(0);
    assertEquals("national", r.get("geo_level"));
    assertNull(r.get("state_name"));
    assertNull(r.get("state_abbr"));
    assertNull(r.get("census_division"));
  }

  @Test void wrongGeographyFails() throws Exception {
    String[] v = {"1", "1", "1", "1", "1", "1", "1", "1"};
    byte[] xlsx = workbook("Table II. State of Alabama, private-sector data by firm size, 2023", v);
    assertThrows(IllegalStateException.class,
        () -> MepsIcStateWorkbookReader.read(xlsx, 2023, "Alaska", tables(), "u"));
  }

  @Test void nonNumericCellFails() throws Exception {
    String[] v = {"n/a", "1", "1", "1", "1", "1", "1", "1"};
    byte[] xlsx = workbook("Table II. State of Alabama, private-sector data by firm size, 2023", v);
    assertThrows(IllegalStateException.class,
        () -> MepsIcStateWorkbookReader.read(xlsx, 2023, "Alabama", tables(), "u"));
  }
}
