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

import org.apache.calcite.adapter.govdata.geo.CountyFipsByNameLookup;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class Eia860PowerPlantsProvider extends EiaArchiveProvider {

  /** A link to a final annual archive; the early-release file ({@code ...ER.zip}) is excluded. */
  private static final java.util.regex.Pattern ARCHIVE_LINK =
      java.util.regex.Pattern.compile("href=\"((?:archive/)?xls/eia860(\\d{4})\\.zip)\"");

  @Override protected String formName() {
    return "EIA-860";
  }

  @Override protected java.util.regex.Pattern archiveLinkPattern() {
    return ARCHIVE_LINK;
  }

  // EIA's archive naming has changed almost every year across 2008-2012 before settling on the
  // modern "2___Plant_Y2015.xlsx" / "3_1_Generator_Y2015.xlsx" scheme, observed live: PlantY08.xls
  // + GenY08.xls (2008, generator ABBREVIATED), PlantY09.xls + GeneratorY09.xls (2009),
  // PlantY2010.xls + GeneratorsY2010.xls (2010, PLURAL "Generators"), Plant.xlsx (2011, no year
  // suffix at all) + GeneratorY2011.xlsx, PlantY2012.xlsx + GeneratorY2012.xlsx. Matching by
  // unanchored substring is unsafe: 2008 also ships "PRGenY08.xls" (an unrelated file) which
  // contains "gen" mid-word. These patterns anchor to the START of the basename (after an
  // optional numeric prefix like "3_1_") so "PRGen..." can never match "gen"/"generator".
  private static final java.util.regex.Pattern PLANT_FILE_PATTERN =
      java.util.regex.Pattern.compile("(\\d+_+)?plant(_?y?\\d*)?\\.xlsx?");
  private static final java.util.regex.Pattern GENERATOR_FILE_PATTERN =
      java.util.regex.Pattern.compile("(\\d+_\\d+_+)?(gen|generators?)(_?y?\\d*)?\\.xlsx?");
  private static final java.util.regex.Pattern STORAGE_FILE_PATTERN =
      java.util.regex.Pattern.compile("(\\d+_\\d+_+)?energy_storage(_?y?\\d*)?\\.xlsx?");

  /** First data year whose archive carries the energy storage schedule (3_4_Energy_Storage). */
  private static final int FIRST_STORAGE_SCHEDULE_YEAR = 2016;

  private static final String PURPOSE_HEADER = "Primary Purpose (NAICS Code)";

  private static final String[] PLANT_HEADERS = {"Plant Code", "Plant Name", "Utility ID", "State",
      "City", "County", "Latitude", "Longitude", "NERC Region", PURPOSE_HEADER,
      "Regulatory Status", "Sector", "Sector Name"};

  private static final String[] GENERATOR_HEADERS = {"Plant Code", "Generator ID", "Utility Name",
      "Prime Mover", "Energy Source 1", "Nameplate Capacity (MW)", "Status"};

  @Override protected String parseArchive(InputStream archive, int year) throws Exception {
    return parseEia860Zip(archive, String.valueOf(year));
  }

  private String parseEia860Zip(InputStream archive, String year) throws Exception {
    byte[] plantBytes = null;
    byte[] generatorBytes = null;
    byte[] storageBytes = null;

    ZipInputStream zis = new ZipInputStream(archive);
    try {
      ZipEntry entry;
      while ((entry = zis.getNextEntry()) != null) {
        String name = entry.getName();
        String basename = name.substring(name.lastIndexOf('/') + 1).toLowerCase();
        if (PLANT_FILE_PATTERN.matcher(basename).matches()) {
          plantBytes = readZipEntry(zis);
        } else if (GENERATOR_FILE_PATTERN.matcher(basename).matches()) {
          generatorBytes = readZipEntry(zis);
        } else if (STORAGE_FILE_PATTERN.matcher(basename).matches()) {
          storageBytes = readZipEntry(zis);
        }
        zis.closeEntry();
      }
    } finally {
      zis.close();
    }

    if (plantBytes == null) {
      throw new IOException("EIA-860 archive present but unparseable/missing expected entries: "
          + "plant file (2___plant_y*.xlsx) not found in ZIP for year " + year);
    }
    if (generatorBytes == null) {
      throw new IOException("EIA-860 archive present but unparseable/missing expected entries: "
          + "generator file (3_1_generator_y*.xlsx) not found in ZIP for year " + year);
    }

    Set<String> storageGenerators = null;
    if (Integer.parseInt(year) >= FIRST_STORAGE_SCHEDULE_YEAR) {
      if (storageBytes == null) {
        throw new IOException("EIA-860 archive present but unparseable/missing expected entries: "
            + "storage file (3_4_energy_storage_y*.xlsx) not found in ZIP for year " + year);
      }
      storageGenerators = parseStorageFile(storageBytes);
    }

    Map<String, Map<String, String>> plantData = parsePlantFile(plantBytes);
    return parseGeneratorFile(generatorBytes, plantData, storageGenerators, year);
  }

  private byte[] readZipEntry(ZipInputStream zis) throws Exception {
    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
    byte[] buf = new byte[65536];
    int len;
    while ((len = zis.read(buf)) > 0) {
      baos.write(buf, 0, len);
    }
    return baos.toByteArray();
  }

  private Map<String, Map<String, String>> parsePlantFile(byte[] xlsxBytes) throws Exception {
    Map<String, Map<String, String>> result = new HashMap<>();
    // WorkbookFactory auto-detects legacy .xls (BIFF, pre-2013 archives) vs modern .xlsx (OOXML)
    // — a hardcoded XSSFWorkbook (OOXML-only) throws on the older format.
    Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(xlsxBytes));
    try {
      Sheet sheet = wb.getSheetAt(0);
      if (sheet == null) {
        return result;
      }

      // Skip first row (cover page); header is on row index 1
      Row headerRow = findHeaderRow(sheet, "Plant Code");
      if (headerRow == null) {
        return result;
      }

      Map<String, Integer> colIndex = buildColumnIndex(headerRow);
      requireHeaders(colIndex, PLANT_HEADERS, "plant sheet");
      int startRow = headerRow.getRowNum() + 1;

      for (int r = startRow; r <= sheet.getLastRowNum(); r++) {
        Row row = sheet.getRow(r);
        if (row == null) {
          continue;
        }
        String plantId = colIndex.containsKey("Plant Code")
            ? cellString(row.getCell(colIndex.get("Plant Code"))) : null;
        if (plantId == null || plantId.isEmpty()) {
          continue;
        }
        Map<String, String> data = new HashMap<>();
        for (Map.Entry<String, Integer> entry : colIndex.entrySet()) {
          String val = cellString(row.getCell(entry.getValue()));
          if (val != null) {
            data.put(entry.getKey(), val);
          }
        }
        result.put(plantId.trim(), data);
      }
    } finally {
      wb.close();
    }
    return result;
  }

  /** Keys of the generators the storage schedule lists as operable or retired. */
  private Set<String> parseStorageFile(byte[] xlsxBytes) throws Exception {
    Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(xlsxBytes));
    try {
      Set<String> result = new HashSet<>();
      addStorageGenerators(wb, "Operable", result);
      addStorageGenerators(wb, "Retired and Canceled", result);
      return result;
    } finally {
      wb.close();
    }
  }

  private void addStorageGenerators(Workbook wb, String sheetName, Set<String> result)
      throws IOException {
    Sheet sheet = wb.getSheet(sheetName);
    Row headerRow = sheet == null ? null : findHeaderRow(sheet, "Generator ID");
    if (headerRow == null) {
      throw new IOException("EIA-860: storage file has no '" + sheetName + "' sheet");
    }
    Map<String, Integer> colIndex = buildColumnIndex(headerRow);
    requireHeaders(colIndex, new String[] {"Plant Code", "Generator ID"}, "storage " + sheetName);
    for (int r = headerRow.getRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      String plantId = cellString(row.getCell(colIndex.get("Plant Code")));
      String generatorId = cellString(row.getCell(colIndex.get("Generator ID")));
      if (plantId != null && generatorId != null) {
        result.add(generatorKey(plantId, generatorId));
      }
    }
  }

  private static String generatorKey(String plantId, String generatorId) {
    return plantId.trim() + '\u0000' + generatorId.trim();
  }

  private void requireHeaders(Map<String, Integer> colIndex, String[] headers, String where)
      throws IOException {
    for (String header : headers) {
      if (!colIndex.containsKey(header)) {
        throw new IOException("EIA-860: " + where + " has no '" + header + "' column");
      }
    }
  }

  /**
   * The generator workbook carries a variable set of sheets across vintages — always
   * "Operable", and (2011 onward) "Retired and Canceled" for generators that stopped
   * operating or were cancelled before completion. Reading only sheet 0 ("Operable")
   * meant a retired generator simply vanished from the feed instead of appearing with a
   * retirement date: operating_status for coal technology, for example, took only
   * OP/OS/SB/OA and never RE, and the only retirement field populated was
   * planned_retirement_year — a forecast on a still-operating unit, not an actual
   * retirement record. Both sheets share the same column headers for every field this
   * transformer reads (confirmed against the 2023 archive), so one row-parsing method
   * serves both; only the sheet lookup and the resulting operating_status values differ.
   */
  private String parseGeneratorFile(byte[] xlsxBytes, Map<String, Map<String, String>> plantData,
      Set<String> storageGenerators, String year) throws Exception {
    Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(xlsxBytes));
    try {
      ArrayNode result = MAPPER.createArrayNode();
      Sheet operable = wb.getSheetAt(0);
      if (operable != null) {
        parseGeneratorSheet(operable, plantData, storageGenerators, year, result);
      }
      // Absent on pre-2011 archives (verified: 2008-2010 ship only an operable-equivalent
      // sheet) and on any archive whose retired/cancelled generator count is legitimately
      // zero for that year — both are real "nothing to add" cases, not parse failures.
      Sheet retired = wb.getSheet("Retired and Canceled");
      if (retired != null) {
        parseGeneratorSheet(retired, plantData, storageGenerators, year, result);
      }
      LOGGER.debug("EIA-860: parsed {} generator records for year {}", result.size(), year);
      return result.toString();
    } finally {
      wb.close();
    }
  }

  private void parseGeneratorSheet(Sheet sheet, Map<String, Map<String, String>> plantData,
      Set<String> storageGenerators, String year, ArrayNode result) throws IOException {
    Row headerRow = findHeaderRow(sheet, "Generator ID");
    if (headerRow == null) {
      return;
    }

    Map<String, Integer> colIndex = buildColumnIndex(headerRow);
    requireHeaders(colIndex, GENERATOR_HEADERS, "generator sheet " + sheet.getSheetName());
    int startRow = headerRow.getRowNum() + 1;

    for (int r = startRow; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }

      String plantId = colIndex.containsKey("Plant Code")
          ? cellString(row.getCell(colIndex.get("Plant Code"))) : null;
      if (plantId == null || plantId.isEmpty()) {
        continue;
      }

      ObjectNode out = MAPPER.createObjectNode();
      if (year != null && !year.isEmpty()) {
        try {
          out.put("report_year", Integer.parseInt(year));
        } catch (NumberFormatException e) {
          out.putNull("report_year");
        }
      }

      // Plant attributes (denormalized from plant lookup)
      Map<String, String> plant = plantData.get(plantId.trim());
      if (plant != null) {
        putPlantFields(out, plant);
      } else {
        out.put("plant_id", plantId.trim());
      }

      // Generator attributes
      putStringField(out, "generator_id", row, colIndex, "Generator ID");
      // The generator sheets name the utility in every vintage; the 2012 plant sheet does not.
      putStringField(out, "utility_name", row, colIndex, "Utility Name");
      putStringField(out, "technology", row, colIndex, "Technology");
      putStringField(out, "prime_mover", row, colIndex, "Prime Mover");
      putStringField(out, "energy_source_1", row, colIndex, "Energy Source 1");
      putStringField(out, "energy_source_2", row, colIndex, "Energy Source 2");
      putStringField(out, "energy_source_3", row, colIndex, "Energy Source 3");
      putDoubleField(out, "nameplate_capacity_mw", row, colIndex, "Nameplate Capacity (MW)");
      putDoubleField(out, "net_summer_capacity_mw", row, colIndex, "Summer Capacity (MW)");
      putDoubleField(out, "net_winter_capacity_mw", row, colIndex, "Winter Capacity (MW)");
      putDoubleField(out, "minimum_load_mw", row, colIndex, "Minimum Load (MW)");
      putStringField(out, "ownership_code", row, colIndex, "Ownership");
      putStringField(out, "operating_status", row, colIndex, "Status");
      putIntField(out, "operating_month", row, colIndex, "Operating Month");
      putIntField(out, "operating_year", row, colIndex, "Operating Year");
      putIntField(out, "planned_retirement_month", row, colIndex, "Planned Retirement Month");
      putIntField(out, "planned_retirement_year", row, colIndex, "Planned Retirement Year");
      // Only present on the "Retired and Canceled" sheet; putIntField already emits NULL
      // when the column is absent from the "Operable" sheet's header.
      putIntField(out, "retirement_month", row, colIndex, "Retirement Month");
      putIntField(out, "retirement_year", row, colIndex, "Retirement Year");
      String generatorId = cellString(row.getCell(colIndex.get("Generator ID")));
      if (storageGenerators == null || generatorId == null) {
        out.putNull("energy_storage_flag");
      } else {
        out.put("energy_storage_flag",
            storageGenerators.contains(generatorKey(plantId, generatorId)));
      }

      result.add(out);
    }
  }

  private void putPlantFields(ObjectNode out, Map<String, String> plant) {
    putMapField(out, "plant_id", plant, "Plant Code");
    putMapField(out, "plant_name", plant, "Plant Name");
    putMapField(out, "utility_id", plant, "Utility ID");
    putMapField(out, "state_abbr", plant, "State");
    putMapField(out, "city", plant, "City");
    putMapField(out, "county_name", plant, "County");
    // EIA-860 reports the county as free-text (state abbreviation + county name) and
    // never carries a native FIPS code — derive it via exact match against the
    // Census-sourced crosswalk; a name the crosswalk cannot resolve stays null rather
    // than being guessed.
    String countyFips = CountyFipsByNameLookup.lookup(plant.get("State"), plant.get("County"));
    if (countyFips != null) {
      out.put("county_fips", countyFips);
    } else {
      out.putNull("county_fips");
    }
    putMapField(out, "latitude", plant, "Latitude");
    putMapField(out, "longitude", plant, "Longitude");
    putMapField(out, "nerc_region", plant, "NERC Region");
    putMapField(out, "balancing_authority_code", plant, "Balancing Authority Code");
    putMapField(out, "balancing_authority_name", plant, "Balancing Authority Name");
    putMapField(out, "primary_purpose_naics", plant, PURPOSE_HEADER);
    putMapField(out, "regulatory_status", plant, "Regulatory Status");
    putMapField(out, "sector_code", plant, "Sector");
    putMapField(out, "sector", plant, "Sector Name");
  }

  private void putMapField(ObjectNode out, String targetKey, Map<String, String> map,
      String sourceKey) {
    String val = map.get(sourceKey);
    if (val != null && !val.isEmpty()) {
      out.put(targetKey, val);
    } else {
      out.putNull(targetKey);
    }
  }

  private void putStringField(ObjectNode out, String targetKey, Row row,
      Map<String, Integer> colIndex, String colName) {
    if (!colIndex.containsKey(colName)) {
      out.putNull(targetKey);
      return;
    }
    String val = cellString(row.getCell(colIndex.get(colName)));
    if (val != null && !val.isEmpty()) {
      out.put(targetKey, val);
    } else {
      out.putNull(targetKey);
    }
  }

  private void putDoubleField(ObjectNode out, String targetKey, Row row,
      Map<String, Integer> colIndex, String colName) {
    if (!colIndex.containsKey(colName)) {
      out.putNull(targetKey);
      return;
    }
    Double val = cellDouble(row.getCell(colIndex.get(colName)));
    if (val != null) {
      out.put(targetKey, val);
    } else {
      out.putNull(targetKey);
    }
  }

  private void putIntField(ObjectNode out, String targetKey, Row row,
      Map<String, Integer> colIndex, String colName) {
    if (!colIndex.containsKey(colName)) {
      out.putNull(targetKey);
      return;
    }
    Integer val = cellInt(row.getCell(colIndex.get(colName)));
    if (val != null) {
      out.put(targetKey, val);
    } else {
      out.putNull(targetKey);
    }
  }

  private Row findHeaderRow(Sheet sheet, String keyColumn) {
    for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 10); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      for (int c = 0; c <= row.getLastCellNum(); c++) {
        String val = cellString(row.getCell(c));
        if (keyColumn.equals(val)) {
          return row;
        }
      }
    }
    return null;
  }

  private Map<String, Integer> buildColumnIndex(Row headerRow) {
    Map<String, Integer> index = new HashMap<>();
    for (int c = 0; c <= headerRow.getLastCellNum(); c++) {
      String hdr = cellString(headerRow.getCell(c));
      if (hdr != null && !hdr.trim().isEmpty()) {
        index.put(hdr.trim(), c);
      }
    }
    return index;
  }
}
