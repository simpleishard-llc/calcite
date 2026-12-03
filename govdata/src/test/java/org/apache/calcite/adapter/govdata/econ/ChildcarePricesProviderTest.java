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
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class ChildcarePricesProviderTest {

  @TempDir Path tmp;

  private static Map<String, String> county() {
    Map<String, String> cells = new HashMap<String, String>();
    cells.put("COUNTY_FIPS_CODE", "1001");
    cells.put("STUDYYEAR", "2022");
    cells.put("STATE_ABBREVIATION", "AL");
    cells.put("STATE_NAME", "Alabama");
    cells.put("COUNTY_NAME", "Autauga County");
    cells.put("MCINFANT", "145.80000000000001");
    cells.put("_75CINFANT", "156.22");
    cells.put("MCInfant_flag", "1");
    cells.put("_75CInfant_flag", "2");
    cells.put("MFCCSA", "117.4");
    cells.put("iMFCCSA", "01000");
    return cells;
  }

  @Test void emitsOneRowPerPricedProviderAndAgeGroup() {
    List<Map<String, Object>> rows = ChildcarePricesProvider.toRows(county());
    assertEquals(2, rows.size());

    Map<String, Object> infant = rows.get(0);
    assertEquals("01001", infant.get("county_fips"));
    assertEquals("01", infant.get("state_fips"));
    assertEquals(2022, infant.get("year"));
    assertEquals("center", infant.get("provider_type"));
    assertEquals("infant", infant.get("age_group"));
    assertEquals("summary", infant.get("age_group_level"));
    assertEquals(145.8, (Double) infant.get("median_weekly_price"), 1e-9);
    assertEquals(156.22, (Double) infant.get("p75_weekly_price"), 1e-9);
    assertEquals(1, infant.get("median_aggregation_code"));
    assertEquals(2, infant.get("p75_aggregation_code"));
    assertNull(infant.get("median_imputation_code"));

    Map<String, Object> schoolAge = rows.get(1);
    assertEquals("family", schoolAge.get("provider_type"));
    assertEquals("school_age", schoolAge.get("age_group"));
    assertEquals("01000", schoolAge.get("median_imputation_code"));
    assertNull(schoolAge.get("p75_weekly_price"));
    assertNull(schoolAge.get("median_aggregation_code"));
  }

  @Test void countyWithoutPricesHasNoRows() {
    Map<String, String> cells = county();
    cells.remove("MCINFANT");
    cells.remove("_75CINFANT");
    cells.remove("MFCCSA");
    assertTrue(ChildcarePricesProvider.toRows(cells).isEmpty());
  }

  @Test void streamsWorkbookAndDeletesIt() throws IOException {
    List<String> header = ChildcarePricesProvider.requiredColumns();
    File file = workbook(header, county(), county());
    Iterator<Map<String, Object>> iterator = ChildcarePricesProvider.open(file);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    while (iterator.hasNext()) {
      rows.add(iterator.next());
    }
    assertEquals(4, rows.size());
    assertEquals("Autauga County", rows.get(0).get("county_name"));
    assertEquals(145.8, (Double) rows.get(2).get("median_weekly_price"), 1e-9);
    assertFalse(file.exists());
  }

  @Test void failsWhenAColumnIsMissing() throws IOException {
    List<String> header = ChildcarePricesProvider.requiredColumns();
    header.remove("MFCCSA");
    File file = workbook(header, county());
    IOException e =
        assertThrows(IOException.class, () -> ChildcarePricesProvider.open(file));
    assertTrue(e.getMessage().contains("MFCCSA"), e.getMessage());
  }

  @SafeVarargs
  private final File workbook(List<String> header, Map<String, String>... counties)
      throws IOException {
    File file = tmp.resolve("ndcp.xlsx").toFile();
    try (XSSFWorkbook book = new XSSFWorkbook();
        OutputStream out = new FileOutputStream(file)) {
      Sheet sheet = book.createSheet();
      Row first = sheet.createRow(0);
      for (int i = 0; i < header.size(); i++) {
        first.createCell(i).setCellValue(header.get(i));
      }
      for (int r = 0; r < counties.length; r++) {
        Row row = sheet.createRow(r + 1);
        for (int i = 0; i < header.size(); i++) {
          String value = counties[r].get(header.get(i));
          if (value != null) {
            row.createCell(i).setCellValue(value);
          }
        }
      }
      book.write(out);
    }
    return file;
  }
}
