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

package org.apache.calcite.adapter.govdata.crime;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The OHSS enforcement sheets are found by title, because the Yearbook renumbers its tables. */
@Tag("unit")
class OhssSheetTitleLookupTest {

  private static void row(XSSFSheet sheet, Object... values) {
    XSSFRow row = sheet.createRow(sheet.getPhysicalNumberOfRows());
    for (int i = 0; i < values.length; i++) {
      if (values[i] instanceof Number) {
        row.createCell(i).setCellValue(((Number) values[i]).doubleValue());
      } else if (values[i] != null) {
        row.createCell(i).setCellValue((String) values[i]);
      }
    }
  }

  private static XSSFWorkbook workbook() {
    XSSFWorkbook workbook = new XSSFWorkbook();
    XSSFSheet returns = workbook.createSheet("Table 42");
    row(returns, "Return to Table of Contents");
    row(returns);
    row(returns, "Table 42.");
    row(returns, "DHS ENFORCEMENT RETURNS BY REGION AND COUNTRY OF NATIONALITY: FISCAL YEARS 2015 TO 2024");
    row(returns, "Region and country of nationality", 2015);
    row(returns, "REGION");
    row(returns, "Total", 86330);
    XSSFSheet removals = workbook.createSheet("Table 43");
    row(removals, "Return to Table of Contents");
    row(removals);
    row(removals, "Table 43.");
    row(removals, "DHS REMOVALS BY KNOWN CRIMINAL STATUS AND REGION AND COUNTRY OF NATIONALITY: "
        + "FISCAL YEARS 2015 TO 2024");
    row(removals, "Region and country of nationality", 2015, null, null);
    row(removals, null, "Total", "Criminal", "Non-Criminal");
    row(removals, "REGION");
    row(removals, "Total", 323860, 137470, 186390);
    row(removals, "Africa", 1370, 380, 990);
    return workbook;
  }

  @Test void removalsAreReadFromTheSheetTitledRemovals() throws IOException {
    try (XSSFWorkbook workbook = workbook()) {
      String json = new DhsRemovalsByCriminalStatusTransformer().parseWorkbook(workbook);
      JsonNode rows = new ObjectMapper().readTree(json);
      assertEquals(2, rows.size());
      assertEquals("total", rows.get(0).get("geo_level").asText());
      assertEquals(323860, rows.get(0).get("removals_total").asLong());
      assertEquals(137470, rows.get(0).get("removals_criminal").asLong());
      assertEquals(186390, rows.get(0).get("removals_non_criminal").asLong());
    }
  }

  @Test void fy2014IsCarriedFromThePreviousEditionAndEveryRowNamesItsEdition() throws Exception {
    try (XSSFWorkbook workbook = workbook()) {
      String url = "https://ohss.dhs.gov/sites/default/files/2026-12/"
          + "2026_1223_ohss_yearbook_enforcement_fy2024.xlsx";
      JsonNode rows = new ObjectMapper().readTree(
          new DhsRemovalsByCriminalStatusTransformer().parseWorkbook(workbook, url));
      int carried = 0;
      for (JsonNode row : rows) {
        if (row.get("fiscal_year").asInt() == 2014) {
          carried++;
          assertEquals(DhsRemovalsByCriminalStatusTransformer.CARRIED_EDITION,
              row.get("source_edition").asText());
        } else {
          assertEquals("2026_1223_ohss_yearbook_enforcement_fy2024.xlsx",
              row.get("source_edition").asText());
        }
      }
      assertEquals(162, carried);
      assertEquals(2 + 162, rows.size());
    }
  }

  @Test void carriedYearIsNotDuplicatedWhenTheWorkbookHasIt() throws Exception {
    try (XSSFWorkbook workbook = workbook()) {
      JsonNode rows = new ObjectMapper().readTree(
          new DhsRemovalsByCriminalStatusTransformer().parseWorkbook(workbook, "x/e.xlsx"));
      int fy2015 = 0;
      for (JsonNode row : rows) {
        fy2015 += row.get("fiscal_year").asInt() == 2015 ? 1 : 0;
      }
      assertEquals(2, fy2015);
    }
  }

  @Test void missingTitleFailsInsteadOfReadingAnotherSheet() throws IOException {
    try (XSSFWorkbook workbook = workbook()) {
      assertThrows(IllegalStateException.class,
          () -> new DhsRepatriationsByYearTransformer().parseWorkbook(workbook));
    }
  }
}
