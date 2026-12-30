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

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** {@link FedAgCreditSurveyProvider}: the workbook layout it accepts and the rows it emits. */
@Tag("unit")
public class FedAgCreditSurveyProviderTest {

  private static final String[] TITLES = {
      "Demand for Loans", "Loan Fund Availability", "Loan Repayment Rates",
      "Renewals or Extensions", "Collateral Required", "Farm Income", "Household Spending",
      "Capital Spending", "NonIrrigated***", "Irrigated", "Ranchland", "NonIrrigated", "Irrigated",
      "Ranchland", "Operating", "Intermediate", "Real Estate", "Operating", "Intermediate",
      "Real Estate"
  };

  private static Workbook workbook() {
    Workbook workbook = new XSSFWorkbook();
    for (String district : new String[] {
        "Chicago", "Dallas", "Kansas City", "Minneapolis", "Richmond", "San Francisco",
        "St. Louis"}) {
      Sheet sheet = workbook.createSheet(district);
      Row groups = sheet.createRow(8);
      groups.createCell(10).setCellValue("Farmland Values--Annual Percent Changes");
      groups.createCell(13).setCellValue("Farmland Values--Quarterly Percent Changes");
      groups.createCell(16).setCellValue("Average Fixed Interest Rates on Agricultural Loans");
      groups.createCell(19).setCellValue("Average Variable Interest Rates on Agricultural Loans");
      Row titles = sheet.createRow(13);
      for (int i = 0; i < TITLES.length; i++) {
        titles.createCell(2 + i).setCellValue(TITLES[i]);
      }
      Row data = sheet.createRow(15);
      data.createCell(0).setCellValue(2026);
      data.createCell(1).setCellValue(3);
      data.createCell(4).setCellValue(85.71);
      data.createCell(5).setCellValue("---");
      data.createCell(6).setCellValue("n/a");
      data.createCell(13).setCellValue(-0.5);
      sheet.createRow(17).createCell(0).setCellValue("**Footnote");
    }
    return workbook;
  }

  @Test void emitsOneRowPerPublishedValue() throws IOException {
    List<Map<String, Object>> rows = FedAgCreditSurveyProvider.rows(workbook());
    assertEquals(14, rows.size());
    Map<String, Object> index = rows.get(0);
    assertEquals("Chicago", index.get("district"));
    assertEquals(7, index.get("district_number"));
    assertEquals(2026, index.get("year"));
    assertEquals(3, index.get("quarter"));
    assertEquals("credit_condition", index.get("category"));
    assertEquals("repayment_rates", index.get("indicator"));
    assertEquals(85.71, index.get("value"));
    Map<String, Object> land = rows.get(1);
    assertEquals("farmland_value_change_prior_quarter", land.get("category"));
    assertEquals("nonirrigated", land.get("indicator"));
  }

  @Test void readsAYearWrittenAsAFormula() throws IOException {
    Workbook workbook = workbook();
    Row row = workbook.getSheet("Chicago").createRow(16);
    row.createCell(0).setCellFormula("A16+1");
    row.getCell(0).setCellValue(2027);
    row.createCell(1).setCellValue(1);
    row.createCell(4).setCellValue(90);
    List<Map<String, Object>> rows = FedAgCreditSurveyProvider.rows(workbook);
    assertEquals(15, rows.size());
    assertEquals(2027, rows.get(2).get("year"));
  }

  @Test void rejectsAQuarterWithoutAYear() {
    Workbook workbook = workbook();
    workbook.getSheet("Dallas").createRow(16).createCell(1).setCellValue(4);
    assertThrows(IOException.class, () -> FedAgCreditSurveyProvider.rows(workbook));
  }

  @Test void rejectsAMovedColumn() {
    Workbook workbook = workbook();
    workbook.getSheet("Dallas").getRow(13).getCell(4).setCellValue("Renewals or Extensions");
    assertThrows(IOException.class, () -> FedAgCreditSurveyProvider.rows(workbook));
  }

  @Test void rejectsAnUnknownMarker() {
    Workbook workbook = workbook();
    workbook.getSheet("Dallas").getRow(15).getCell(5).setCellValue("..");
    assertThrows(IOException.class, () -> FedAgCreditSurveyProvider.rows(workbook));
  }

  @Test void readsTheOneWorkbookLink() throws IOException {
    String path = "/documents/7231/FederalReserveDistrictSurveysofAgCreditConditionsTablesQ32026.xlsx";
    String html = "<a href=\"" + path + "\">a</a><a href=\"" + path + "\">b</a>";
    assertEquals("https://www.kansascityfed.org" + path,
        FedAgCreditSurveyProvider.workbookUrl(html, "page"));
    assertThrows(IOException.class,
        () -> FedAgCreditSurveyProvider.workbookUrl("<a href=\"/x.xlsx\">", "page"));
  }
}
