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
package org.apache.calcite.adapter.govdata.environment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the eGRID subregion and state worksheet parsing. */
@Tag("unit")
class EgridTransformerTest {

  private static void sheet(XSSFWorkbook workbook, String name, List<String> codes,
      List<String> values) {
    Sheet sheet = workbook.createSheet(name);
    Row description = sheet.createRow(0);
    Row code = sheet.createRow(1);
    Row data = sheet.createRow(2);
    for (int i = 0; i < codes.size(); i++) {
      description.createCell(i).setCellValue("description");
      code.createCell(i).setCellValue(codes.get(i));
      data.createCell(i).setCellValue(values.get(i));
    }
  }

  private static List<String> ones(int n) {
    List<String> values = new ArrayList<>();
    for (int i = 0; i < n; i++) {
      values.add("1");
    }
    return values;
  }

  @Test void subregionRowsCarryNonbaseloadRates() throws IOException {
    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
      List<String> codes = new ArrayList<>(new EgridTransformer().requiredCodes());
      List<String> values = ones(codes.size());
      values.set(codes.indexOf("SRNBCO2"), "1077.571");
      values.set(codes.indexOf("SRNBC2E"), "1084.972");
      sheet(workbook, "SRL23", codes, values);
      JsonNode row = new ObjectMapper()
          .readTree(new EgridTransformer().parseWorkbook(workbook, "2023")).get(0);
      assertEquals(1077.571, row.get("nonbaseload_co2_rate_lb_per_mwh").asDouble());
      assertEquals(1084.972, row.get("nonbaseload_co2e_rate_lb_per_mwh").asDouble());
    }
  }

  @Test void stateRowsAcceptThe2018NameplateCode() throws IOException {
    EgridStateTransformer transformer = new EgridStateTransformer();
    List<String> codes = new ArrayList<>(transformer.requiredCodes());
    codes.set(codes.indexOf("STNAMEPCAP"), "NAMEPCAP");
    List<String> values = ones(codes.size());
    values.set(codes.indexOf("FIPSST"), "02");
    values.set(codes.indexOf("PSTATABB"), "AK");
    values.set(codes.indexOf("NAMEPCAP"), "3090.7");
    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
      sheet(workbook, "ST18", codes, values);
      JsonNode row = new ObjectMapper()
          .readTree(transformer.parseWorkbook(workbook, "2018")).get(0);
      assertEquals("02", row.get("state_fips").asText());
      assertEquals(3090.7, row.get("nameplate_capacity_mw").asDouble());
    }
  }

  private static String subregionRow(String year, List<String> codes, List<String> values)
      throws IOException {
    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
      sheet(workbook, "SRL" + year.substring(2), codes, values);
      return new EgridTransformer().parseWorkbook(workbook, year);
    }
  }

  @Test void nonbaseloadTotalIsTheFuelSumWhenNotPublished() throws IOException {
    EgridTransformer transformer = new EgridTransformer();
    List<String> codes = new ArrayList<>(transformer.requiredCodes());
    codes.set(codes.indexOf("SRNAMEPCAP"), "NAMEPCAP");
    List<String> values = ones(codes.size());
    values.set(codes.indexOf("SRNBGNCL"), "10.5");
    values.set(codes.indexOf("NAMEPCAP"), "2500");
    JsonNode row = new ObjectMapper().readTree(subregionRow("2018", codes, values)).get(0);
    assertEquals(20.5, row.get("annual_nonbaseload_generation_mwh").asDouble());
    assertEquals(2500, row.get("nameplate_capacity_mw").asDouble());

    values.set(codes.indexOf("SRNBGNOL"), "N/A");
    row = new ObjectMapper().readTree(subregionRow("2018", codes, values)).get(0);
    assertTrue(row.get("annual_nonbaseload_generation_mwh").isNull());
  }

  @Test void publishedNonbaseloadTotalIsUsed() throws IOException {
    List<String> codes = new ArrayList<>(new EgridTransformer().requiredCodes());
    codes.add("SRNGENNB");
    List<String> values = ones(codes.size());
    values.set(codes.indexOf("SRNGENNB"), "99");
    JsonNode row = new ObjectMapper().readTree(subregionRow("2023", codes, values)).get(0);
    assertEquals(99, row.get("annual_nonbaseload_generation_mwh").asDouble());
  }

  @Test void missingRequiredColumnFails() throws IOException {
    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
      sheet(workbook, "SRL23", java.util.Arrays.asList("SUBRGN"),
          java.util.Arrays.asList("AKGD"));
      assertThrows(IllegalStateException.class,
          () -> new EgridTransformer().parseWorkbook(workbook, "2023"));
    }
  }
}
