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
import com.fasterxml.jackson.databind.node.ArrayNode;

import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the OHSS lawful permanent resident sheet parsing. */
@Tag("unit")
class DhsLprTransformerTest {

  /** Adds a row of strings and numbers; a null leaves the cell blank. */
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

  private static XSSFSheet quarterly(XSSFWorkbook workbook) {
    XSSFSheet sheet = workbook.createSheet("Table 1B");
    row(sheet, "PERSONS OBTAINING LAWFUL PERMANENT RESIDENT STATUS: FISCAL YEAR 2026");
    row(sheet, null, "Total", null, "Adjustments of status", null, "New arrivals");
    row(sheet, null, "Total", "Quarter 1", "Total", "Quarter 1", "Total", "Quarter 1");
    return sheet;
  }

  @Test void quarterlyPartialYearWithMarkers() throws IOException {
    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
      XSSFSheet sheet = quarterly(workbook);
      row(sheet, "Total", 30, 30, 20, 20, 10, 10);
      row(sheet, "Employment-based preferences3", 30, 30, 20, 20, 10, 10);
      row(sheet, "Second: Professionals with advanced degrees or aliens4 of exceptional ability",
          "D", "D", "-", "-", 10, 10);
      row(sheet, "1 A footnote.");
      ArrayNode out = new ObjectMapper().createArrayNode();
      assertEquals(2026, DhsLprQuarterlyByClassTransformer.parse(sheet, out));
      assertEquals(9, out.size());
      JsonNode detail = out.get(6);
      assertEquals("employment_second", detail.get("class_code").asText());
      assertEquals("employment_preference", detail.get("major_class_code").asText());
      assertTrue(detail.get("lpr_count").isNull(), "withheld is NULL");
      assertTrue(detail.get("quarter_2_count").isNull(), "unpublished quarter is NULL");
      assertEquals(0L, out.get(7).get("lpr_count").asLong(), "dash is zero");
    }
  }

  @Test void unrecognisedClassAndUnreadableCountFail() throws IOException {
    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
      XSSFSheet sheet = quarterly(workbook);
      row(sheet, "A new category", 1, 1, 1, 1, 0, 0);
      assertThrows(IllegalStateException.class,
          () -> DhsLprQuarterlyByClassTransformer.parse(sheet,
              new ObjectMapper().createArrayNode()));
    }
    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
      XSSFSheet sheet = quarterly(workbook);
      row(sheet, "Total", "n/a", 1, 1, 1, 0, 0);
      assertThrows(IllegalStateException.class,
          () -> DhsLprQuarterlyByClassTransformer.parse(sheet,
              new ObjectMapper().createArrayNode()));
    }
  }

  @Test void byStateAssignsLevelsAndAbbreviations() throws IOException {
    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
      XSSFSheet sheet = workbook.createSheet("Table 4");
      row(sheet, "State or territory of residence", 2024);
      row(sheet, "Total", 30);
      row(sheet, "District of Columbia", 20);
      row(sheet, "Other1", 10);
      row(sheet, "1 Includes American Samoa.");
      ArrayNode out = new DhsLprByStateTransformer().parseWorkbook(workbook);
      assertEquals(3, out.size());
      assertEquals("DC", out.get(1).get("state_abbr").asText());
      assertEquals("other", out.get(2).get("geo_level").asText());
      assertEquals("Other", out.get(2).get("state_name").asText());
    }
  }
}
