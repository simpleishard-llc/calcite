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

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests the reglink workbook parsing of {@link ErsFarmResourceRegionProvider}. */
@Tag("unit")
class ErsFarmResourceRegionProviderTest {

  private static final String[] KEY = {"1=Heartland", "2=Northern Crescent",
      "3=Northern Great Plains", "4=Prairie Gateway", "5=Eastern Uplands",
      "6=Southern Seaboard", "7=Fruitful Rim", "8=Basin and Range", "9=Mississippi Portal"};

  /** Builds the workbook shape of reglink.xls; each county is {fips, region}. */
  private static byte[] workbook(String[]... counties) throws IOException {
    Workbook wb = new HSSFWorkbook();
    Sheet s = wb.createSheet("reglink");
    s.createRow(0).createCell(0).setCellValue("Aggregating counties to ERS resource regions.");
    Row h = s.createRow(2);
    h.createCell(0).setCellValue("Fips");
    h.createCell(1).setCellValue("ERS resource region");
    h.createCell(6).setCellValue("Key to ERS regions:");
    int n = Math.max(counties.length, KEY.length);
    for (int i = 0; i < n; i++) {
      Row row = s.createRow(3 + i);
      if (i < counties.length) {
        row.createCell(0).setCellValue(Double.parseDouble(counties[i][0]));
        row.createCell(1).setCellValue(Double.parseDouble(counties[i][1]));
      }
      if (i < KEY.length) {
        row.createCell(6).setCellValue(KEY[i]);
      }
    }
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    wb.write(out);
    wb.close();
    return out.toByteArray();
  }

  @Test void padsFipsAndNamesRegions() throws Exception {
    byte[] xls = workbook(new String[][] {{"1001", "6"}, {"19169", "1"}, {"6037", "7"},
        {"1003", "6"}, {"1005", "6"}, {"1007", "5"}, {"1009", "5"}, {"1011", "6"},
        {"1013", "6"}, {"1015", "5"}});
    List<Map<String, Object>> rows = ErsFarmResourceRegionProvider.parse(
        new ByteArrayInputStream(xls));
    assertEquals(10, rows.size());
    assertEquals("01001", rows.get(0).get("county_fips"));
    assertEquals("01", rows.get(0).get("state_fips"));
    assertEquals(6, rows.get(0).get("region_code"));
    assertEquals("Southern Seaboard", rows.get(0).get("region_name"));
    assertEquals("Heartland", rows.get(1).get("region_name"));
    assertEquals("06037", rows.get(2).get("county_fips"));
    assertEquals("Fruitful Rim", rows.get(2).get("region_name"));
  }

  @Test void rejectsDuplicateCounty() throws Exception {
    byte[] xls = workbook(new String[][] {{"1001", "6"}, {"1001", "5"}});
    IOException e = assertThrows(IOException.class,
        () -> ErsFarmResourceRegionProvider.parse(new ByteArrayInputStream(xls)));
    assertEquals("ERS farm resource regions row 5: county 01001 appears twice", e.getMessage());
  }

  @Test void rejectsRegionOutsideKey() throws Exception {
    byte[] xls = workbook(new String[][] {{"1001", "0"}});
    assertThrows(IOException.class,
        () -> ErsFarmResourceRegionProvider.parse(new ByteArrayInputStream(xls)));
  }
}
