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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests the DOE OE-417 and EAGLE-I power outage providers. */
@Tag("unit")
class PowerOutageProvidersTest {

  private static void row(Sheet sheet, int index, String... cells) {
    Row row = sheet.createRow(index);
    for (int i = 0; i < cells.length; i++) {
      if (cells[i] != null) {
        row.createCell(i).setCellValue(cells[i]);
      }
    }
  }

  @Test void joinsContinuationRowsOfTheCombinedRestorationLayout() throws Exception {
    try (Workbook wb = new XSSFWorkbook()) {
      Sheet s = wb.createSheet();
      row(s, 0, "Table B.2.", "Major Disturbances, 2003");
      row(s, 1, "Date", "NERC Region", "Time", "Area Affected", "Type of Disturbance",
          "Loss (megawatts)", "Number of Customers Affected 1", "Restoration");
      row(s, 2, null, null, null, null, null, null, null, "Date/Time");
      row(s, 3, "May");
      row(s, 4, "5/15/03", "SERC", "8:00 p.m.", "Central Georgia,", "Severe Thunderstorms",
          "130", "102,842 (Georgia)", "5/16/03, 8:00 a.m.");
      row(s, 5, null, null, null, "Alabama", null, null, "12,897 (Alabama)");
      row(s, 6, "5/20/03", "ECAR", "Evening", "Akron areas", "Ice Storm", "500-600",
          "1,881,134", "Noon May 22");
      row(s, 7, "1 = Estimated Values.");

      List<Map<String, Object>> events = Doe417DisturbanceProvider.parse(wb, 2003);

      assertEquals(2, events.size());
      Map<String, Object> first = events.get(0);
      assertEquals("2003-05-15", first.get("event_date"));
      assertEquals("20:00", first.get("event_time"));
      assertEquals("2003-05-16", first.get("restoration_date"));
      assertEquals("08:00", first.get("restoration_time"));
      assertEquals("Central Georgia, Alabama", first.get("area_affected"));
      assertEquals("AL,GA", first.get("state_abbrs"));
      assertEquals("102,842 (Georgia) 12,897 (Alabama)", first.get("customers_affected_text"));
      assertNull(first.get("customers_affected"));
      Map<String, Object> second = events.get(1);
      assertEquals(2, second.get("event_seq"));
      assertEquals("Evening", second.get("event_time"));
      assertEquals(Long.valueOf(1881134L), second.get("customers_affected"));
      assertNull(second.get("demand_loss_mw"));
      // a month and day with no year takes the event's year
      assertEquals("2003-05-22", second.get("restoration_date"));
      assertNull(second.get("restoration_time"));
      assertEquals("Noon May 22", second.get("restoration_text"));
      assertNull(second.get("state_abbrs"));
    }
  }

  @Test void readsTheCurrentLayout() throws Exception {
    try (Workbook wb = new XSSFWorkbook()) {
      Sheet s = wb.createSheet("Annual Summary");
      row(s, 0, "DOE-417 Annual Summary");
      row(s, 4, "Event Month", "Date Began", "Time Began", "Date Restored", "Time Restored",
          "Area Affected", "Alert Criteria", "Event Type", "Demand Loss (MW)",
          "Customers Affected");
      row(s, 5, "December", "12/29/2024", "04:40 AM", "N/A", "N/A", "Alabama; Georgia",
          "Loss of electric service", "Weather or natural disaster", "385", "53,878");
      row(s, 6, "End of report - 1 total incident(s) for 2024");

      List<Map<String, Object>> events = Doe417DisturbanceProvider.parse(wb, 2024);

      assertEquals(1, events.size());
      Map<String, Object> e = events.get(0);
      assertEquals("04:40", e.get("event_time"));
      assertNull(e.get("restoration_date"));
      assertNull(e.get("restoration_time"));
      assertNull(e.get("nerc_region"));
      assertEquals(Double.valueOf(385), e.get("demand_loss_mw"));
      assertEquals(Long.valueOf(53878L), e.get("customers_affected"));
      assertEquals("AL,GA", e.get("state_abbrs"));
    }
  }

  @Test void refusesAnEventRowWithAnUnreadableDate() throws Exception {
    try (Workbook wb = new XSSFWorkbook()) {
      Sheet s = wb.createSheet();
      row(s, 0, "Date Began", "Time Began", "Area Affected", "Event Type", "Demand Loss (MW)",
          "Customers Affected");
      row(s, 1, "29 December", "04:40 AM", "Alabama", "Weather", "385", "53,878");

      assertThrows(IOException.class, () -> Doe417DisturbanceProvider.parse(wb, 2024));
    }
  }

  @Test void datesAYearlessRestorationOnOrAfterTheEvent() {
    assertEquals(java.time.LocalDate.of(2008, 1, 14), Doe417DisturbanceProvider.monthDayIn(
        "5:00 p.m. January 14", java.time.LocalDate.of(2008, 1, 4)));
    assertEquals(java.time.LocalDate.of(2009, 1, 2), Doe417DisturbanceProvider.monthDayIn(
        "6:00a.m. January 02", java.time.LocalDate.of(2008, 12, 30)));
    assertNull(Doe417DisturbanceProvider.monthDayIn("Ongoing",
        java.time.LocalDate.of(2008, 1, 4)));
  }

  @Test void namesStatesNotCounties() {
    assertEquals("MN", OutageStates.statesIn("Minnesota: Ramsey County, Washington County;"));
    assertEquals("AZ,CA,UT",
        OutageStates.statesIn("Utah: California: Harney County; Arizona: Mohave County"));
    assertEquals("OR", OutageStates.statesIn("Washington County, Oregon"));
    assertEquals("AR", OutageStates.statesIn("GarlandCounty, Arkansas"));
    assertEquals("PR", OutageStates.statesIn("PuertoRico"));
    assertEquals("VA,WV",
        OutageStates.statesIn("Southwest Virginia, Southern West Virginia"));
    assertEquals("DC", OutageStates.statesIn("Washington, D.C."));
    assertNull(OutageStates.statesIn("ISO New Brunswick"));
  }

  @Test void parsesEagleiRowsInBothColumnNamings() throws Exception {
    EagleiCountyOutageProvider.CsvRows rows = new EagleiCountyOutageProvider.CsvRows(
        new BufferedReader(new StringReader("fips_code,county,state,sum,run_start_time\n"
            + "1001,Autauga,Alabama,,2023-01-01 00:15:00\n")), 2023);
    Map<String, Object> r = rows.next();
    assertEquals("01001", r.get("county_fips"));
    assertEquals("AL", r.get("state_abbr"));
    assertEquals("2023-01-01", r.get("outage_date"));
    assertNull(r.get("customers_out"));
    assertNull(r.get("total_customers"));
    assertFalse(rows.hasNext());

    rows = new EagleiCountyOutageProvider.CsvRows(new BufferedReader(new StringReader(
        "fips_code,county,state,customers_out,run_start_time,total_customers\n"
            + "48201,Harris,Texas,12.0,2024-07-08 12:00:00,100\n"
            + "48201,Harris,Texas,12\n")), 2024);
    r = rows.next();
    assertEquals(Long.valueOf(12L), r.get("customers_out"));
    assertEquals(Long.valueOf(100L), r.get("total_customers"));
    EagleiCountyOutageProvider.CsvRows truncated = rows;
    assertThrows(IllegalStateException.class, truncated::next);
  }

  @Test void findsEachYearsFileInTheArticle() throws Exception {
    JsonNode article = new ObjectMapper().readTree("{\"files\":["
        + "{\"name\":\"MCC.csv\"},{\"name\":\"eaglei_outages_2024.csv\",\"size\":5},"
        + "{\"name\":\"eaglei_outages_2022.csv\"}]}");
    assertEquals(5, EagleiCountyOutageProvider.dataFile(article, 2024).path("size").asInt());
    assertThrows(SkippedBatchException.class,
        () -> EagleiCountyOutageProvider.dataFile(article, 2025));
    IOException gap = assertThrows(IOException.class,
        () -> EagleiCountyOutageProvider.dataFile(article, 2023));
    assertFalse(gap instanceof SkippedBatchException);
  }
}
