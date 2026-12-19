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
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests how {@link Eia860PowerPlantsProvider} locates and parses a year's EIA-860 archive. */
@Tag("unit")
class Eia860PowerPlantsProviderTest {

  /** The link forms of the live landing page, including its commented-out early release. */
  private static final String PAGE = "<a href=\"xls/eia8602025.zip\">ZIP</a>"
      + "<!--<a href=\"xls/eia8602026.zip\">ZIP</a>\n-->"
      + "<a href=\"xls/eia8602025ER.zip\">Early release</a>"
      + "<a href=\"archive/xls/eia8602024.zip\">ZIP</a>";

  private final Eia860PowerPlantsProvider provider = new Eia860PowerPlantsProvider();

  @Test void readsEachYearsLocationFromThePage() throws Exception {
    assertEquals("xls/eia8602025.zip", provider.archiveLink(PAGE, 2025));
    assertEquals("archive/xls/eia8602024.zip", provider.archiveLink(PAGE, 2024));
  }

  @Test void skipsAYearThatIsOnlyLinkedInAComment() {
    assertThrows(SkippedBatchException.class, () -> provider.archiveLink(PAGE, 2026));
  }

  @Test void failsOnAPageWithoutArchiveLinks() {
    IOException e = assertThrows(IOException.class,
        () -> provider.archiveLink("<html>moved</html>", 2025));
    assertFalse(e instanceof SkippedBatchException);
  }

  private static final String[] PLANT = {"Utility ID", "Plant Code", "Plant Name", "City",
      "County", "State", "Latitude", "Longitude", "NERC Region", "Primary Purpose (NAICS Code)",
      "Regulatory Status", "Sector", "Sector Name"};

  private static final String[] GENERATOR = {"Utility Name", "Plant Code", "Generator ID",
      "Prime Mover", "Energy Source 1", "Nameplate Capacity (MW)", "Status"};

  @Test void mapsPlantAttributesAndFlagsStorageGeneratorsPerGenerator() throws Exception {
    JsonNode rows = parse(2016, PLANT, true);

    JsonNode battery = rows.get(0);
    assertEquals("22", battery.get("primary_purpose_naics").asText());
    assertEquals("2", battery.get("sector_code").asText());
    assertEquals("Springfield", battery.get("city").asText());
    assertEquals("Acme Power", battery.get("utility_name").asText());
    assertTrue(battery.get("energy_storage_flag").isBoolean());
    assertTrue(battery.get("energy_storage_flag").asBoolean());
    assertFalse(rows.get(1).get("energy_storage_flag").asBoolean());
    assertTrue(rows.get(1).get("energy_storage_flag").isBoolean());
  }

  @Test void leavesTheStorageFlagNullBeforeTheScheduleExists() throws Exception {
    assertTrue(parse(2015, PLANT, false).get(0).get("energy_storage_flag").isNull());
  }

  @Test void failsWhenAStorageYearHasNoStorageFile() {
    assertThrows(IOException.class, () -> parse(2016, PLANT, false));
  }

  @Test void failsOnAPlantSheetWithoutAnExpectedColumn() {
    String[] renamed = PLANT.clone();
    renamed[11] = "Sector Number";
    IOException e = assertThrows(IOException.class, () -> parse(2016, renamed, true));
    assertTrue(e.getMessage().contains("'Sector'"), e.getMessage());
  }

  private JsonNode parse(int year, String[] plantHeaders, boolean withStorage) throws Exception {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
      try (XSSFWorkbook wb = new XSSFWorkbook()) {
        sheet(wb, "Plant", plantHeaders, new String[] {"1", "10", "Big Plant", "Springfield",
            "Sangamon", "IL", "39.8", "-89.6", "SERC", "22", "NR", "2", "IPP Non-CHP"});
        add(zip, "2___Plant_Y" + year + ".xlsx", wb);
      }
      try (XSSFWorkbook wb = new XSSFWorkbook()) {
        sheet(wb, "Operable", GENERATOR,
            new String[] {"Acme Power", "10", "BA1", "BA", "MWH", "5", "OP"},
            new String[] {"Acme Power", "10", "GT1", "GT", "NG", "50", "OP"});
        add(zip, "3_1_Generator_Y" + year + ".xlsx", wb);
      }
      if (withStorage) {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
          String[] headers = {"Plant Code", "Generator ID"};
          sheet(wb, "Operable", headers, new String[] {"10", "BA1"});
          sheet(wb, "Retired and Canceled", headers);
          add(zip, "3_4_Energy_Storage_Y" + year + ".xlsx", wb);
        }
      }
    }
    return new ObjectMapper().readTree(
        provider.parseArchive(new ByteArrayInputStream(bytes.toByteArray()), year));
  }

  private static void sheet(XSSFWorkbook wb, String name, String[] headers, String[]... rows) {
    Sheet sheet = wb.createSheet(name);
    fill(sheet.createRow(1), headers);
    for (int i = 0; i < rows.length; i++) {
      fill(sheet.createRow(i + 2), rows[i]);
    }
  }

  private static void fill(Row row, String[] values) {
    for (int c = 0; c < values.length; c++) {
      row.createCell(c).setCellValue(values[c]);
    }
  }

  private static void add(ZipOutputStream zip, String name, XSSFWorkbook wb) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    wb.write(bytes);
    zip.putNextEntry(new ZipEntry(name));
    zip.write(bytes.toByteArray());
    zip.closeEntry();
  }
}
