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
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests which EIA-860M file {@link Eia860MCapacityChangesProvider} reads and how it parses it. */
@Tag("unit")
class Eia860MCapacityChangesProviderTest {

  private static final String DIR = "/electricity/data/eia860m/";

  /** The link forms of the live landing page, newest first, December commented out. */
  private static final String PAGE =
      "<!--<a href=\"" + DIR + "xls/december_generator2026.xlsx\">XLSX</a>-->"
      + "<a href=\"" + DIR + "xls/november_generator2026.xlsx\">XLSX</a>"
      + "<a href=\"" + DIR + "archive/xls/october_generator2026.xlsx\">XLSX</a>"
      + "<a href=\"" + DIR + "archive/xls/january_generator2026.xlsx\">XLSX</a>"
      + "<a href=\"" + DIR + "archive/xls/december_generator2025.xlsx\">XLSX</a>"
      + "<a href=\"" + DIR + "archive/xls/november_generator2025.xlsx\">XLSX</a>";

  private static final String[] COMMON = {"Entity ID", "Entity Name", "Plant ID", "Plant Name",
      "Plant State", "County", "Sector", "Generator ID", "Nameplate Capacity (MW)",
      "\n \nNet Summer Capacity (MW)", "Technology", "Energy Source Code", "Prime Mover Code"};

  private static final String[] VALUES = {"7", "Acme", "10", "Big Plant", "ME", "York", "IPP",
      "PV1", "5", "4.5", "Solar Photovoltaic", "SUN", "PV"};

  private final Eia860MCapacityChangesProvider provider = new Eia860MCapacityChangesProvider();

  @Test void readsTheNewestMonthOfAnOpenYearAndDecemberOfAClosedOne() throws Exception {
    assertEquals(DIR + "xls/november_generator2026.xlsx", provider.archiveLink(PAGE, 2026));
    assertEquals(DIR + "archive/xls/december_generator2025.xlsx",
        provider.archiveLink(PAGE, 2025));
  }

  @Test void skipsAYearWithNoPostedFile() {
    assertThrows(SkippedBatchException.class, () -> provider.archiveLink(PAGE, 2027));
  }

  @Test void datesEachSheetByItsOwnColumns() throws Exception {
    JsonNode rows = parse(2026, "November 2026", "Retirement Year");

    assertEquals(4, rows.size());
    JsonNode addition = rows.get(0);
    assertEquals("Addition", addition.get("change_type").asText());
    assertEquals(2026, addition.get("snapshot_year").asInt());
    assertEquals(11, addition.get("snapshot_month").asInt());
    assertEquals(2026, addition.get("change_year").asInt());
    assertEquals("SUN", addition.get("energy_source_code").asText());
    assertEquals("PV", addition.get("prime_mover_code").asText());
    assertEquals("IPP", addition.get("sector").asText());
    assertEquals("7", addition.get("entity_id").asText());
    assertEquals(4.5, addition.get("net_summer_capacity_mw").asDouble(), 0.0);
    assertTrue(addition.get("net_winter_capacity_mw").isNull());

    JsonNode retirement = rows.get(1);
    assertEquals("Retirement", retirement.get("change_type").asText());
    assertEquals(2025, retirement.get("change_year").asInt());
    assertTrue(rows.get(3).get("change_year").isNull());
  }

  @Test void failsOnAMissingColumn() {
    IOException e = assertThrows(IOException.class,
        () -> parse(2026, "November 2026", "Year Retired"));
    assertTrue(e.getMessage().contains("'Retirement Year'"), e.getMessage());
  }

  @Test void failsWhenTheFileIsForAnotherYear() {
    assertThrows(IOException.class, () -> parse(2026, "December 2025", "Retirement Year"));
  }

  private JsonNode parse(int year, String period, String retirementYearHeader) throws Exception {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (XSSFWorkbook wb = new XSSFWorkbook()) {
      sheet(wb, "Operating", period, new String[] {"Operating Year", "Operating Month"},
          new String[] {"2026", "3"});
      // A retired generator carries the year it started as well as the year it retired
      sheet(wb, "Retired", period,
          new String[] {retirementYearHeader, "Retirement Month", "Operating Year"},
          new String[] {"2025", "6", "1973"});
      sheet(wb, "Planned", period,
          new String[] {"Planned Operation Year", "Planned Operation Month"},
          new String[] {"2027", "1"});
      sheet(wb, "Canceled or Postponed", period, new String[0], new String[0]);
      wb.write(bytes);
    }
    return new ObjectMapper().readTree(
        provider.parseArchive(new ByteArrayInputStream(bytes.toByteArray()), year));
  }

  private static void sheet(XSSFWorkbook wb, String name, String period, String[] dateHeaders,
      String[] dates) {
    Sheet sheet = wb.createSheet(name);
    sheet.createRow(0).createCell(0).setCellValue("Inventory as of " + period);
    fill(sheet.createRow(2), 0, COMMON);
    fill(sheet.getRow(2), COMMON.length, dateHeaders);
    fill(sheet.createRow(3), 0, VALUES);
    fill(sheet.getRow(3), VALUES.length, dates);
    // A note under the table
    sheet.createRow(4).createCell(0).setCellValue("NOTES:");
  }

  private static void fill(Row row, int from, String[] values) {
    for (int c = 0; c < values.length; c++) {
      row.createCell(from + c).setCellValue(values[c]);
    }
  }
}
