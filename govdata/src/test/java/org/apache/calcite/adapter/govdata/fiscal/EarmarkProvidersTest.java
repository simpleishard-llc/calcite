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

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for the community project funding (earmark) providers. */
@Tag("unit")
class EarmarkProvidersTest {

  private static final String GAO_HEADER = "﻿,OV_GAO_ID,Fiscal Year of Appropriation,"
      + "Period of Availability,Appropriations Subcommittee of Jurisdiction,Agency,Subunit,"
      + "Amount,Project/Recipient,Location,Budget Account Name,Budget Account Number,"
      + "Budget Function,Requesting Member Info\n";

  private static List<Map<String, Object>> gao(String body) throws IOException {
    return GaoEarmarkProvider.parseCsv(
        new BufferedReader(new StringReader(GAO_HEADER + body)));
  }

  @Test void gaoRowIsTyped() throws IOException {
    List<Map<String, Object>> rows = gao("0,2022_0,2022,no-year,Agriculture,USDA,,4000000,"
        + "\"Center, University of Missouri\",MO,Buildings,012–1401–0–1–352,"
        + "Agriculture,Representative Blaine Luetkemeyer MO\n"
        + "1,2022_1,2022,no-year,Agriculture,USDA,ARS,0,Project,\"WA, OR\",Buildings,"
        + "012-1401,Agriculture,Senator A\n");
    Map<String, Object> r = rows.get(0);
    assertEquals(Integer.valueOf(2022), r.get("fiscal_year"));
    assertEquals(Double.valueOf(4000000), r.get("amount_usd"));
    assertEquals("Center, University of Missouri", r.get("project_recipient"));
    assertEquals("MO", r.get("state_abbr"));
    assertEquals("012-1401-0-1-352", r.get("budget_account_number"));
    assertNull(r.get("subunit"));
    assertNull(rows.get(1).get("state_abbr"));
    assertEquals("WA, OR", rows.get(1).get("location"));
  }

  @Test void gaoRepeatedIdFails() {
    String line = "0,2022_0,2022,a,b,c,d,1,e,MO,f,g,h,i\n";
    assertThrows(IOException.class, () -> gao(line + line));
  }

  private static byte[] xlsx(List<String> header, Object... cells) throws IOException {
    try (XSSFWorkbook wb = new XSSFWorkbook()) {
      Sheet sheet = wb.createSheet("s");
      Row h = sheet.createRow(0);
      for (int i = 0; i < header.size(); i++) {
        h.createCell(i).setCellValue(header.get(i));
      }
      Row r = sheet.createRow(1);
      for (int i = 0; i < cells.length; i++) {
        if (cells[i] instanceof Number) {
          r.createCell(i).setCellValue(((Number) cells[i]).doubleValue());
        } else if (cells[i] != null) {
          r.createCell(i).setCellValue((String) cells[i]);
        }
      }
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      wb.write(out);
      return out.toByteArray();
    }
  }

  @Test void requestRowSplitsDistrict() throws IOException {
    HouseEarmarkRequestsProvider.Workbook wb = HouseEarmarkRequestsProvider.WORKBOOKS.get(0);
    byte[] bytes = xlsx(wb.header, "Radewagen", "Amata", "AQ00", "R", "Agriculture", null,
        " A   project ", null, 1936170, "https://example.house.gov ");
    Map<String, Object> r = HouseEarmarkRequestsProvider.parse(bytes, wb).get(0);
    assertEquals("AS", r.get("state_abbr"));
    assertEquals(Integer.valueOf(0), r.get("district_number"));
    assertEquals(Integer.valueOf(2), r.get("source_row_number"));
    assertEquals("A project", r.get("project_description"));
    assertEquals(Double.valueOf(1936170), r.get("amount_requested_usd"));
    assertNull(r.get("recipient"));
  }

  @Test void changedHeaderFails() throws IOException {
    byte[] bytes = xlsx(Arrays.asList("Something else"), "x");
    assertThrows(IOException.class, () -> HouseEarmarkBillProjectsProvider.parse(bytes));
  }

  @Test void billRowReadsState() throws IOException {
    byte[] bytes = xlsx(HouseEarmarkBillProjectsProvider.HEADER, "Agriculture", "ARS", "B",
        "Lincoln, NE", "Center", "USDA", 5000000, "Flood", "R");
    Map<String, Object> r = HouseEarmarkBillProjectsProvider.parse(bytes).get(0);
    assertEquals("NE", r.get("state_abbr"));
    assertEquals(Double.valueOf(5000000), r.get("house_amount_usd"));
    assertEquals("CA", HouseEarmarkBillProjectsProvider.stateOf("CA"));
    assertNull(HouseEarmarkBillProjectsProvider.stateOf("Statewide"));
  }

  @Test void formulaCellReadsStoredResult() throws IOException {
    byte[] bytes;
    try (XSSFWorkbook wb = new XSSFWorkbook()) {
      Sheet sheet = wb.createSheet("s");
      Row h = sheet.createRow(0);
      Row r = sheet.createRow(1);
      List<String> header = HouseEarmarkBillProjectsProvider.HEADER;
      for (int i = 0; i < header.size(); i++) {
        h.createCell(i).setCellValue(header.get(i));
        r.createCell(i).setCellValue("x");
      }
      r.getCell(6).setCellFormula("26515000+1710000");
      wb.getCreationHelper().createFormulaEvaluator().evaluateFormulaCell(r.getCell(6));
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      wb.write(out);
      bytes = out.toByteArray();
    }
    assertEquals(Double.valueOf(28225000),
        HouseEarmarkBillProjectsProvider.parse(bytes).get(0).get("house_amount_usd"));
  }

  @Test void blankAmountFails() throws IOException {
    byte[] bytes = xlsx(HouseEarmarkBillProjectsProvider.HEADER, "Agriculture", "ARS", "B",
        "NE", "Center", "USDA", null, "Flood", "R");
    assertThrows(IOException.class, () -> HouseEarmarkBillProjectsProvider.parse(bytes));
  }
}
