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
package org.apache.calcite.adapter.govdata.housing;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the file parsing and code decoding of {@link SocMicrodataDataProvider}. */
@Tag("unit")
class SocMicrodataDataProviderTest {

  @TempDir File dir;

  /** A complete header for a 1999-2008 file, with one house's values. */
  private static Map<String, String> oldHouse() {
    Map<String, String> m = new LinkedHashMap<String, String>();
    String[] cols = {"ACS", "AREA", "AUTH", "BASE", "BEDR", "CAT", "COMP", "CON", "CONPR",
        "DECK", "DET", "DIV", "FINC", "FNBS", "FNSQ", "FPLS", "FUEL", "FULB", "GAR", "HAFB",
        "HEAT", "LOTV", "MFGS", "PATI", "PRCH", "SALE", "SLPR", "SLPR_F", "SQFS", "SQFS_F",
        "STOR", "STRT", "WAL1", "WAL2", "WALS", "WEIGHT", "METRO"};
    for (String c : cols) {
      m.put(c, "0");
    }
    m.put("DIV", "5");
    m.put("CAT", "1");
    m.put("WEIGHT", "53.0");
    m.put("STRT", "199905.0");
    m.put("COMP", "200001.0");
    m.put("HEAT", "01");
    m.put("FUEL", "01");
    m.put("ACS", "1");
    m.put("STOR", "3");
    m.put("FPLS", "0");
    m.put("FULB", "9");
    m.put("WAL1", "03");
    m.put("WAL2", "10");
    m.put("WALS", "2");
    return m;
  }

  @Test void decodesCodesAndNullsNotReported() throws IOException {
    Map<String, Object> row = parse(1999, oldHouse()).get(0);

    assertEquals(1999, row.get("year"));
    assertEquals(1, row.get("record_number"));
    assertEquals("South Atlantic", row.get("census_division"));
    assertEquals("built_for_sale", row.get("house_category"));
    assertEquals(53, row.get("weight"));
    assertEquals(199905, row.get("start_yyyymm"));
    assertEquals(1999, row.get("start_year"));
    assertEquals(2000, row.get("completion_year"));
    assertNull(row.get("sale_year"));
    assertEquals("heat_pump", row.get("heating_system"));
    assertEquals("electricity", row.get("heating_fuel"));
    assertEquals(Boolean.TRUE, row.get("central_air_conditioning"));
    assertEquals("split_level", row.get("stories"));
    assertEquals(0, row.get("fireplaces"));
    assertNull(row.get("full_bathrooms"));
    assertNull(row.get("sales_price_usd"));
    assertNull(row.get("secondary_heating_system"));
    assertEquals("aluminum_siding", row.get("exterior_wall_material"));
    assertNull(row.get("secondary_exterior_wall_material"));
    assertEquals(Boolean.FALSE, row.get("has_secondary_exterior_wall"));
  }

  @Test void rejectsUndocumentedCode() {
    Map<String, String> house = oldHouse();
    house.put("HEAT", "7");

    IOException e = assertThrows(IOException.class, () -> parse(1999, house));
    assertTrue(e.getMessage().contains("HEAT"), e.getMessage());
  }

  @Test void rejectsFileMissingAColumnItsYearShouldHave() {
    IOException e = assertThrows(IOException.class, () -> parse(2009, oldHouse()));
    assertTrue(e.getMessage().contains("HEAT2"), e.getMessage());
  }

  @Test void readsXlsInsideZip() throws IOException {
    File zip = new File(dir, "soc99.zip");
    try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip.toPath()));
         Workbook wb = new HSSFWorkbook()) {
      out.putNextEntry(new ZipEntry("soc99.XLS"));
      fill(wb, oldHouse());
      wb.write(out);
      out.closeEntry();
    }
    SocMicrodataDataProvider.Records records = new SocMicrodataDataProvider.Records(1999);
    SocMicrodataDataProvider.readZippedXls(zip, records);

    assertEquals(1, records.rows.size());
    assertEquals(53, records.rows.get(0).get("weight"));
  }

  @Test void readsXlsx() throws IOException {
    File xlsx = new File(dir, "soc.xlsx");
    try (OutputStream out = Files.newOutputStream(xlsx.toPath());
         Workbook wb = new XSSFWorkbook()) {
      fill(wb, oldHouse());
      wb.write(out);
    }
    SocMicrodataDataProvider.Records records = new SocMicrodataDataProvider.Records(1999);
    SocMicrodataDataProvider.readXlsx(xlsx, records);

    assertEquals(1, records.rows.size());
    assertEquals("heat_pump", records.rows.get(0).get("heating_system"));
  }

  @Test void namesTheFileForEachFormat() {
    assertEquals("soc99.zip", SocMicrodataFileResolver.fileName(1999));
    assertEquals("soc05.zip", SocMicrodataFileResolver.fileName(2005));
    assertEquals("soc19.zip", SocMicrodataFileResolver.fileName(2019));
    assertEquals("soc20.xlsx", SocMicrodataFileResolver.fileName(2020));
  }

  private static void fill(Workbook wb, Map<String, String> house) {
    Sheet sheet = wb.createSheet("soc");
    Row header = sheet.createRow(0);
    Row row = sheet.createRow(1);
    int i = 0;
    for (Map.Entry<String, String> e : house.entrySet()) {
      header.createCell(i).setCellValue(e.getKey());
      row.createCell(i).setCellValue(e.getValue());
      i++;
    }
  }

  private static List<Map<String, Object>> parse(int year, Map<String, String> house)
      throws IOException {
    Map<Integer, String> header = new LinkedHashMap<Integer, String>();
    Map<Integer, String> row = new LinkedHashMap<Integer, String>();
    List<String> names = new ArrayList<String>(house.keySet());
    for (int i = 0; i < names.size(); i++) {
      header.put(i, names.get(i));
      row.put(i, house.get(names.get(i)));
    }
    SocMicrodataDataProvider.Records records = new SocMicrodataDataProvider.Records(year);
    records.add(header);
    records.add(row);
    return records.rows;
  }
}
