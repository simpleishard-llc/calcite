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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the older NCHS life-table layouts read by {@link NchsLifeTableTransformer}. */
@Tag("unit")
class NchsLifeTableTransformerTest {

  private final NchsLifeTableTransformer transformer = new NchsLifeTableTransformer();

  private static void row(Sheet sheet, String label) {
    Row r = sheet.createRow(sheet.getLastRowNum() + 1);
    r.createCell(0).setCellValue(label);
    for (int c = 1; c <= 6; c++) {
      r.createCell(c).setCellValue(c);
    }
  }

  private static Sheet sheet(Workbook wb, String title) {
    Sheet s = wb.createSheet();
    s.createRow(0).createCell(0).setCellValue(title);
    return s;
  }

  private ArrayNode parse(Workbook wb, String report) {
    ArrayNode out = new ObjectMapper().createArrayNode();
    transformer.parseWorkbookTables(wb, "test", report, out);
    return out;
  }

  @Test void sexNamedBeforePopulationIsNotLoadedAsAGroup() throws Exception {
    Workbook wb = new HSSFWorkbook();
    Sheet s = sheet(wb, "Table 5. Life table for white male population: United States, 2001");
    for (int a = 0; a < 100; a++) {
      row(s, a + "-" + (a + 1));
    }
    row(s, "100 and over");
    ArrayNode out = parse(wb, "52_14");
    assertEquals(101, out.size());
    assertEquals("male", out.get(0).get("sex").asText());
    assertEquals("White", out.get(0).get("population_group").asText());
    assertEquals(2001, out.get(0).get("data_year").asInt());
    assertFalse(out.get(0).has("geo_level"));
    wb.close();
  }

  private String groupOf(String subject) throws Exception {
    Workbook wb = new HSSFWorkbook();
    Sheet s = sheet(wb, "Table 1. Life table for " + subject + ": United States, 2015");
    for (int a = 0; a < 100; a++) {
      row(s, a + "-" + (a + 1));
    }
    row(s, "100 and over");
    String group = parse(wb, "67_07").get(0).get("population_group").asText();
    wb.close();
    return group;
  }

  @Test void everyWordingOfAGroupLoadsAsOneLabel() throws Exception {
    for (String subject : new String[] {"non-Hispanic white males",
        "non\u2013Hispanic white males", "non-Hispanic White males", "White, non-Hispanic males",
        "white, non-Hispanic males"}) {
      assertEquals("White, non-Hispanic", groupOf(subject), subject);
    }
    assertEquals("American Indian and Alaska Native, non-Hispanic",
        groupOf("the non-Hispanic American Indian or Alaska Native population"));
    assertEquals("Black", groupOf("the black population"));
    assertEquals("Total population", groupOf("the total population"));
  }

  @Test void unknownGroupWordingFails() {
    assertThrows(IllegalStateException.class, () -> groupOf("multiracial males"));
  }

  @Test void decennialStateSheetsAreAllReadDespiteSourceTypos() throws Exception {
    Workbook wb = new HSSFWorkbook();
    for (String sex : new String[] {"males", "females"}) {
      Sheet s = sheet(wb, "Table MI-2. Life table for " + sex + ": Michigan 1999-2001");
      for (int a = 0; a < 110; a++) {
        row(s, a == 95 ? "95=96" : a + "-" + (a + 1));
      }
    }
    sheet(wb, "Table MI-10. Standard errors of the probability of dying, Michigan, 1999-2001");
    ArrayNode out = parse(wb, "60_09");
    assertEquals(220, out.size());
    JsonNode first = out.get(0);
    assertEquals("state", first.get("geo_level").asText());
    assertEquals("26", first.get("state_fips").asText());
    assertEquals("Total population", first.get("population_group").asText());
    assertEquals(2000, first.get("data_year").asInt());
    assertEquals(1999, first.get("period_start_year").asInt());
    assertEquals(2001, first.get("period_end_year").asInt());
    wb.close();
  }

  @Test void knownSourceTyposInAgeLabelAndStateNameAreCorrected() throws Exception {
    Workbook wb = new HSSFWorkbook();
    Sheet s = sheet(wb, "Table 5. Life table for white males: United States, 2003");
    for (int a = 0; a < 100; a++) {
      row(s, a == 79 ? "70-80" : a + "-" + (a + 1));
    }
    row(s, "100 and over");
    assertEquals(79, parse(wb, "54_14").get(79).get("age").asInt());
    wb.close();

    Workbook state = new HSSFWorkbook();
    Sheet d = sheet(state, "Table DE-1. Life table for the total population: Delware, 1999-2001");
    for (int a = 0; a < 110; a++) {
      row(d, a + "-" + (a + 1));
    }
    assertEquals("Delaware", parse(state, "60_09").get(0).get("state_name").asText());
    state.close();
  }

  @Test void nationalDecennialDaysBlockIsNotReadAsAges() throws Exception {
    Workbook wb = new HSSFWorkbook();
    Sheet s = sheet(wb, "Table 1. Life table for the total population: United States, 1999-2001");
    row(s, "Days");
    row(s, "0-1");
    row(s, "1-7");
    row(s, "28-365");
    Row marker = s.createRow(s.getLastRowNum() + 1);
    marker.createCell(0).setCellValue("Years");
    for (int a = 0; a < 110; a++) {
      row(s, a + "-" + (a + 1));
    }
    ArrayNode out = parse(wb, "57_01");
    assertEquals(110, out.size());
    assertEquals("national", out.get(0).get("geo_level").asText());
    assertTrue(out.get(0).get("state_fips").isNull());
    wb.close();
  }

  @Test void threeYearTitleInAnAnnualReportFails() throws Exception {
    Workbook wb = new HSSFWorkbook();
    sheet(wb, "Table 1. Life table for the total population: United States, 2009-2011");
    assertThrows(IllegalStateException.class, () -> parse(wb, "63_07"));
    wb.close();
  }

  @Test void onlyTheRevisedFilesAreTakenFromOlderDirectories() {
    assertTrue(NchsLifeTableTransformer.isTableFile("58_21", "/x/Table01_Intercensal.xlsx"));
    assertFalse(NchsLifeTableTransformer.isTableFile("58_21", "/x/Table01.xls"));
    assertTrue(NchsLifeTableTransformer.isTableFile("58_10", "2000TableIX.xls"));
    assertFalse(NchsLifeTableTransformer.isTableFile("58_10", "2001TableI.xls"));
    assertFalse(NchsLifeTableTransformer.isTableFile("58_10", "2005Table01.xls"));
    assertTrue(NchsLifeTableTransformer.isTableFile("75-05", "Table01.xlsx"));
    assertFalse(NchsLifeTableTransformer.isTableFile("75-05", "Table01.xls"));
  }
}
