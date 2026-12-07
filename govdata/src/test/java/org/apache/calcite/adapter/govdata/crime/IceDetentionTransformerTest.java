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
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for the ICE detention death and facility population parsing. */
@Tag("unit")
class IceDetentionTransformerTest {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static ObjectNode demographics(String text) {
    ObjectNode row = MAPPER.createObjectNode();
    IceDetentionDeathsTransformer.putDemographics(row, text);
    return row;
  }

  @Test void readsLabelledDemographics() {
    ObjectNode row = demographics("• Date of Death: June 23, 2023 • Age: 42 • Gender: Male "
        + "• Country of Citizenship: Nicaragua` • Marital Status: N/A");
    assertEquals(42, row.get("age").asInt());
    assertEquals("Male", row.get("sex").asText());
    assertEquals("Nicaragua", row.get("country_of_citizenship").asText());
  }

  @Test void readsNarrativeDemographics() {
    ObjectNode row = demographics("Mr. X, a 38- year-old male citizen of Mexico, was arrested");
    assertEquals(38, row.get("age").asInt());
    assertEquals("Male", row.get("sex").asText());
    assertEquals("Mexico", row.get("country_of_citizenship").asText());
  }

  @Test void leavesUnstatedDemographicsNull() {
    ObjectNode row = demographics("Medical staff completed an intake screening.");
    assertTrue(row.get("age").isNull());
    assertTrue(row.get("sex").isNull());
    assertTrue(row.get("country_of_citizenship").isNull());
  }

  @Test void fiscalYearStartsInOctober() {
    ObjectNode row = MAPPER.createObjectNode();
    IceDetentionDeathsTransformer.putDate(row, LocalDate.of(2025, 10, 4));
    assertEquals(2026, row.get("fiscal_year").asInt());
    IceDetentionDeathsTransformer.putDate(row, LocalDate.of(2025, 9, 30));
    assertEquals(2025, row.get("fiscal_year").asInt());
  }

  @Test void facilityKeyIgnoresRenamesAndKnownAddressVariants() {
    assertEquals("ms-391-20",
        IceSources.facilityKey("MS", "39120", "20 HOBO FORK RD."));
    assertEquals(IceSources.facilityKey("AZ", "85132", "1100 BOWLING ROAD"),
        IceSources.facilityKey("AZ", "85232", "1100 BOWLING ROAD"));
    assertEquals(IceSources.facilityKey("TX", "78118", "409 FM 1144"),
        IceSources.facilityKey("TX", "78118", "FM 1144 AT US HIGHWAY 181"));
  }

  @Test void reviewedFacilityEntriesAreWellFormed() throws Exception {
    JsonNode reports = IceDetentionDeathsTransformer.loadFacilities();
    assertTrue(reports.size() >= 124);
    for (Iterator<JsonNode> it = reports.elements(); it.hasNext();) {
      JsonNode e = it.next();
      String status = e.get("status").asText();
      assertTrue(status.equals("detention_facility") || status.equals("ice_hold_room")
          || status.equals("not_in_facility") || status.equals("not_named_in_report"), status);
      assertEquals(status.equals("detention_facility") || status.equals("ice_hold_room"),
          e.has("name"), e.toString());
    }
  }

  @Test void parsesFacilitySheet() throws Exception {
    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
      Sheet sheet = workbook.createSheet("Facilities FY19");
      sheet.createRow(0).createCell(0)
          .setCellValue("Source: ICE Integrated Decision Support (IIDS), 10/07/2019");
      String[] header = {"Name", "Address", "City", "State", "Zip", "AOR", "Type Detailed",
          "Male/Female", "FY19 ALOS", "Level A", "Level B", "Level C", "Level D"};
      Row head = sheet.createRow(1);
      for (int i = 0; i < header.length; i++) {
        head.createCell(i).setCellValue(header[i]);
      }
      Row row = sheet.createRow(2);
      String[] text = {"STEWART DETENTION CENTER", "146 CCA ROAD", "LUMPKIN", "GA"};
      for (int i = 0; i < text.length; i++) {
        row.createCell(i).setCellValue(text[i]);
      }
      row.createCell(4).setCellValue(31815);
      for (int i = 9; i <= 12; i++) {
        row.createCell(i).setCellValue(10.5);
      }
      sheet.createRow(3).createCell(0).setCellValue("(*) a footnote");

      IceDetentionFacilityPopulationTransformer.YearSheet parsed =
          IceDetentionFacilityPopulationTransformer.parseWorkbook(workbook, "u");
      assertEquals(2019, parsed.fiscalYear);
      assertEquals(1, parsed.rows.size());
      JsonNode out = parsed.rows.get(0);
      assertEquals("ga-318-146", out.get("facility_key").asText());
      assertEquals(42.0, out.get("average_daily_population").asDouble(), 0.001);
      assertEquals("2019-10-07", out.get("data_as_of").asText());
    }
  }
}
