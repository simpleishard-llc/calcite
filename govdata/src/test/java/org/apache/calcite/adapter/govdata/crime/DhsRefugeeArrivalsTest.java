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
import com.fasterxml.jackson.databind.node.ArrayNode;

import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests the OHSS refugee arrivals (Table 14) sheet parsing. */
@Tag("unit")
class DhsRefugeeArrivalsTest {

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

  @Test void parsesRegionsAndCountries() throws IOException {
    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
      XSSFSheet sheet = workbook.createSheet("Table 14");
      row(sheet, "REFUGEE ARRIVALS BY REGION AND COUNTRY OF NATIONALITY");
      row(sheet, "Region and country of nationality", 2023, 2024);
      row(sheet, "REGION");
      row(sheet, "Total", 60050, 100060);
      row(sheet, "Africa", 24530, 34100);
      row(sheet, "COUNTRY");
      row(sheet, "Total", 60050, 100060);
      row(sheet, "Somalia", 1410, 4790);
      row(sheet, "Unknown2", 60, 50);
      row(sheet, "1 Includes countries with fewer than 10 refugee arrivals per year.");
      ArrayNode out = DhsRefugeeArrivalsByNationalityTransformer.parse(sheet);
      assertEquals(8, out.size());
      JsonNode somalia = null;
      JsonNode unknown = null;
      for (JsonNode n : out) {
        if ("Somalia".equals(n.get("geography").asText()) && n.get("fiscal_year").asInt() == 2024) {
          somalia = n;
        }
        if ("Unknown".equals(n.get("geography").asText())
            && n.get("geo_level").asText().equals("country")) {
          unknown = n;
        }
      }
      assertEquals(4790, somalia.get("refugee_arrivals").asLong());
      assertEquals("country", somalia.get("geo_level").asText());
      assertEquals("country", unknown.get("geo_level").asText());
    }
  }

  @Test void missingCountryBlockIsAnError() throws IOException {
    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
      XSSFSheet sheet = workbook.createSheet("Table 14");
      row(sheet, "Region and country of nationality", 2024);
      row(sheet, "REGION");
      row(sheet, "Total", 100060);
      assertThrows(IllegalStateException.class,
          () -> DhsRefugeeArrivalsByNationalityTransformer.parse(sheet));
    }
  }
}
