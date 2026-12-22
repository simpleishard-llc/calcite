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
package org.apache.calcite.adapter.govdata.housing;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the Census "Characteristics of New Housing" parking table
 * ({@code parking_cust.xls}: type of parking facility of new single-family houses completed,
 * 1971 to the latest year) into {@code soc_parking_type}.
 *
 * <p>The workbook has one sheet per house category, each stacking five blocks (United States,
 * Northeast, Midwest, South, West). Every block lists one row per year with the number of
 * houses in thousands and the percent distribution for six parking types. The layout is
 * checked against the expected header and block labels; a change fails the run rather than
 * shifting columns. Not-available, withheld and rounds-to-zero markers become null.
 */
public class SocParkingTypeDataProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(SocParkingTypeDataProvider.class);

  private static final String URL = "https://www.census.gov/construction/chars/xls/parking_cust.xls";
  private static final String REFERER = "https://www.census.gov/construction/chars/";

  private static final String[] SHEETS =
      {"SFTotalParking", "SFForSaleParking", "SFContrParking", "SFOwnerParking"};
  private static final String[] CATEGORIES =
      {"all", "built_for_sale", "contractor_built", "owner_built"};
  private static final String[] REGION_LABELS =
      {"United States", "Northeast", "Midwest", "South", "West"};
  private static final String[] REGIONS =
      {"united_states", "northeast", "midwest", "south", "west"};

  /** Columns 1-6 are counts in thousands, 7-12 the percent distribution (Total first). */
  private static final List<String> HEADER = Arrays.asList("Year", "Total", "1 car", "2 cars",
      "or more", "Carport", "carport", "Total", "1 car", "2 cars", "or more", "Carport",
      "carport");
  private static final String[] COUNT_FIELDS = {"houses_total_thousands",
      "garage_1_car_thousands", "garage_2_car_thousands", "garage_3_car_or_more_thousands",
      "carport_thousands", "no_garage_or_carport_thousands"};
  /** The percent Total column is always 100 and is not kept. */
  private static final String[] PCT_FIELDS = {"pct_garage_1_car", "pct_garage_2_car",
      "pct_garage_3_car_or_more", "pct_carport", "pct_no_garage_or_carport"};

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    LOGGER.info("SocParkingTypeDataProvider: fetching {} from {}", config.getName(), URL);
    File tmp = FhfaDownload.toTempFile(URL, ".xls", REFERER);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    try (Workbook wb = WorkbookFactory.create(tmp)) {
      for (int s = 0; s < SHEETS.length; s++) {
        Sheet sheet = wb.getSheet(SHEETS[s]);
        if (sheet == null) {
          throw new IOException("parking_cust.xls has no sheet " + SHEETS[s]);
        }
        readSheet(sheet, CATEGORIES[s], rows);
      }
    } finally {
      Files.deleteIfExists(tmp.toPath());
    }
    if (rows.isEmpty()) {
      throw new IOException("parking_cust.xls parsed to zero rows");
    }
    return rows.iterator();
  }

  private static void readSheet(Sheet sheet, String category, List<Map<String, Object>> out)
      throws IOException {
    Row head = sheet.getRow(6);
    for (int c = 0; c < HEADER.size(); c++) {
      String h = head == null ? null : text(head.getCell(c));
      // Header cells carry footnote digits ("2 cars2"), so match by prefix.
      if (h == null || !h.startsWith(HEADER.get(c))) {
        throw new IOException(sheet.getSheetName() + ": header column " + c + " is '" + h
            + "', expected '" + HEADER.get(c) + "'");
      }
    }
    int regionIdx = -1;
    for (int i = 7; i <= sheet.getLastRowNum(); i++) {
      Row r = sheet.getRow(i);
      if (r == null) {
        continue;
      }
      String label = text(r.getCell(0));
      if (label == null) {
        String block = text(r.getCell(1));
        if (block != null && text(r.getCell(2)) == null) {
          int idx = Arrays.asList(REGION_LABELS).indexOf(block);
          if (idx != regionIdx + 1) {
            throw new IOException(sheet.getSheetName() + " row " + (i + 1)
                + ": unexpected block '" + block + "' after region index " + regionIdx);
          }
          regionIdx = idx;
        }
        continue;
      }
      if (label.startsWith("Footnotes")) {
        break;
      }
      if (label.startsWith("RSE/SE")) {
        continue;
      }
      if (r.getCell(0).getCellType() != CellType.NUMERIC) {
        throw new IOException(sheet.getSheetName() + " row " + (i + 1) + ": unexpected label '"
            + label + "'");
      }
      if (regionIdx < 0) {
        throw new IOException(sheet.getSheetName() + " row " + (i + 1)
            + ": year row before any region block");
      }
      Map<String, Object> m = new LinkedHashMap<String, Object>();
      m.put("data_year", (int) r.getCell(0).getNumericCellValue());
      m.put("house_category", category);
      m.put("region", REGIONS[regionIdx]);
      for (int k = 0; k < 6; k++) {
        m.put(COUNT_FIELDS[k], number(r.getCell(1 + k), sheet, i));
      }
      for (int k = 0; k < PCT_FIELDS.length; k++) {
        m.put(PCT_FIELDS[k], number(r.getCell(8 + k), sheet, i));
      }
      out.add(m);
    }
    if (regionIdx != REGIONS.length - 1) {
      throw new IOException(sheet.getSheetName() + ": found " + (regionIdx + 1)
          + " region blocks, expected " + REGIONS.length);
    }
  }

  private static String text(Cell c) {
    if (c == null || c.getCellType() == CellType.BLANK) {
      return null;
    }
    String s = c.getCellType() == CellType.NUMERIC
        ? String.valueOf(c.getNumericCellValue()) : c.toString().trim();
    return s.isEmpty() ? null : s;
  }

  /** NA / S / Z markers are the only non-numeric values Census prints in a data cell. */
  private static Double number(Cell c, Sheet sheet, int rowIdx) throws IOException {
    if (c == null || c.getCellType() == CellType.BLANK) {
      return null;
    }
    if (c.getCellType() == CellType.NUMERIC) {
      return c.getNumericCellValue();
    }
    String s = c.toString().trim();
    if ("(NA)".equals(s) || "(S)".equals(s) || "(Z)".equals(s)) {
      return null;
    }
    throw new IOException(sheet.getSheetName() + " row " + (rowIdx + 1)
        + ": non-numeric cell '" + s + "'");
  }
}
