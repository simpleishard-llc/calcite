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
package org.apache.calcite.adapter.govdata.energy;

import org.apache.calcite.adapter.file.etl.SkippedBatchException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for the EIA-814 published-month rule and monthly parser. */
@Tag("unit")
class Eia814CrudeImportsProviderTest {

  /** The link forms of the live landing page. */
  private static final String PAGE =
      "<a href=\"/petroleum/imports/companylevel/archive/2026/2026_02/data/import.xlsx\">Feb</a>"
      + "<a href=\"/petroleum/imports/companylevel/archive/2026/2026_01/data/import.xlsx\">Jan</a>"
      + "<a href=\"/petroleum/imports/companylevel/archive/2025/data/impa25d.xlsx\">2025</a>"
      + "<a href=\"/petroleum/imports/companylevel/archive/2015/data/impa15d.xls\">2015</a>"
      + "<!-- <a href=\"/petroleum/imports/companylevel/archive/2026/2026_03/data/import.xlsx\">"
      + "Mar</a> -->";

  private final Eia814CrudeImportsProvider provider = new Eia814CrudeImportsProvider();

  @Test void readsPublishedMonthsFromThePage() throws Exception {
    assertEquals(2, Eia814CrudeImportsProvider.lastPublishedMonth(PAGE, 2026));
    assertEquals(12, Eia814CrudeImportsProvider.lastPublishedMonth(PAGE, 2025));
    assertEquals(12, Eia814CrudeImportsProvider.lastPublishedMonth(PAGE, 2015));
  }

  @Test void skipsAYearNewerThanEveryLinkedYear() {
    assertThrows(SkippedBatchException.class,
        () -> Eia814CrudeImportsProvider.lastPublishedMonth(PAGE, 2027));
  }

  @Test void failsForAnOlderYearThePageDoesNotLink() {
    IOException e = assertThrows(IOException.class,
        () -> Eia814CrudeImportsProvider.lastPublishedMonth(PAGE, 2024));
    assertFalse(e instanceof SkippedBatchException);
  }

  @Test void failsForAPageWithoutImportLinks() {
    IOException e = assertThrows(IOException.class,
        () -> Eia814CrudeImportsProvider.lastPublishedMonth("<html>Access Denied</html>", 2027));
    assertFalse(e instanceof SkippedBatchException);
  }

  @Test void readsOnlyCrudeOilRows() throws Exception {
    ArrayNode rows = new ObjectMapper().createArrayNode();
    provider.parseMonth(workbook(true, "025", "120"), 2026, 2, rows);
    assertEquals(1, rows.size());
    assertEquals(2, rows.get(0).get("import_month").asInt());
    assertEquals("ACME", rows.get(0).get("importer_name").asText());
  }

  @Test void failsForAFileWithoutCrudeOilRows() {
    assertThrows(IOException.class, () -> provider.parseMonth(
        workbook(true, "120"), 2026, 2, new ObjectMapper().createArrayNode()));
  }

  @Test void failsForAFileMissingARequiredColumn() {
    assertThrows(IOException.class, () -> provider.parseMonth(
        workbook(false, "025"), 2026, 2, new ObjectMapper().createArrayNode()));
  }

  private static InputStream workbook(boolean withVolume, String... prodCodes) throws IOException {
    String[] header = {"RPT_PERIOD", "R_S_NAME", "PROD_CODE", "GCTRY_CODE",
        withVolume ? "QUANTITY" : "OTHER"};
    try (XSSFWorkbook wb = new XSSFWorkbook()) {
      Sheet sheet = wb.createSheet("Sheet1");
      Row head = sheet.createRow(0);
      for (int c = 0; c < header.length; c++) {
        head.createCell(c).setCellValue(header[c]);
      }
      int r = 1;
      for (String prodCode : prodCodes) {
        Row row = sheet.createRow(r++);
        row.createCell(0).setCellValue("202602");
        row.createCell(1).setCellValue("ACME");
        row.createCell(2).setCellValue(prodCode);
        row.createCell(3).setCellValue(520);
        row.createCell(4).setCellValue(100);
      }
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      wb.write(out);
      return new ByteArrayInputStream(out.toByteArray());
    }
  }
}
