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

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.InputStream;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loads one EIA-860M monthly generator inventory per year: the December file, or the newest month
 * the landing page links for a year that has no December file yet.
 */
public class Eia860MCapacityChangesProvider extends EiaArchiveProvider {

  /** A link to a monthly inventory workbook; group 2 is the year. */
  private static final Pattern FILE_LINK = Pattern.compile(
      "href=\"([^\"]*/(?:january|february|march|april|may|june|july|august|september|october"
          + "|november|december)_generator(\\d{4})\\.xlsx)\"");

  private static final Pattern FILE_MONTH = Pattern.compile("([a-z]+)_generator\\d{4}\\.xlsx$");

  /** The title row of each sheet, for example "... as of November 2026". */
  private static final Pattern TITLE_PERIOD = Pattern.compile("as of ([A-Za-z]+) (\\d{4})");

  /** One sheet of the workbook and the headers that date its rows; null when it has no date. */
  private enum SheetKind {
    OPERATING("Operating", "Addition", "Operating Year", "Operating Month"),
    RETIRED("Retired", "Retirement", "Retirement Year", "Retirement Month"),
    PLANNED("Planned", "Planned Addition", "Planned Operation Year", "Planned Operation Month"),
    CANCELED("Canceled or Postponed", "Cancellation", null, null);

    private final String sheetName;
    private final String changeType;
    private final String yearHeader;
    private final String monthHeader;

    SheetKind(String sheetName, String changeType, String yearHeader, String monthHeader) {
      this.sheetName = sheetName;
      this.changeType = changeType;
      this.yearHeader = yearHeader;
      this.monthHeader = monthHeader;
    }
  }

  /** Headers every sheet carries in every year since 2015, mapped to the column each fills. */
  private static final String[][] TEXT_COLUMNS = {
      {"Plant ID", "plant_id"},
      {"Plant Name", "plant_name"},
      {"Entity ID", "entity_id"},
      {"Entity Name", "entity_name"},
      {"Plant State", "state_abbr"},
      {"County", "county_name"},
      {"Sector", "sector"},
      {"Generator ID", "generator_id"},
      {"Technology", "technology"},
      {"Energy Source Code", "energy_source_code"},
      {"Prime Mover Code", "prime_mover_code"}};

  private static final String SUMMER_HEADER = "Net Summer Capacity (MW)";

  @Override protected String formName() {
    return "EIA-860M";
  }

  @Override protected Pattern archiveLinkPattern() {
    return FILE_LINK;
  }

  @Override protected int linkRank(String link) {
    Matcher m = FILE_MONTH.matcher(link);
    if (!m.find()) {
      throw new IllegalArgumentException("EIA-860M: not a monthly file link: " + link);
    }
    return Month.valueOf(m.group(1).toUpperCase(Locale.ROOT)).getValue();
  }

  @Override protected String parseArchive(InputStream archive, int year) throws Exception {
    XSSFWorkbook workbook = new XSSFWorkbook(archive);
    try {
      ArrayNode result = MAPPER.createArrayNode();
      for (SheetKind kind : SheetKind.values()) {
        parseSheet(workbook, kind, year, result);
      }
      return result.toString();
    } finally {
      workbook.close();
    }
  }

  private void parseSheet(XSSFWorkbook workbook, SheetKind kind, int year, ArrayNode result)
      throws IOException {
    Sheet sheet = workbook.getSheet(kind.sheetName);
    if (sheet == null) {
      throw new IOException("EIA-860M: the " + year + " file has no '" + kind.sheetName
          + "' sheet");
    }
    int month = snapshotMonth(sheet, year);
    Row headerRow = findHeaderRow(sheet);
    Map<String, Integer> columns = buildColumnIndex(headerRow);
    for (String[] column : TEXT_COLUMNS) {
      require(columns, column[0], kind, year);
    }
    require(columns, SUMMER_HEADER, kind, year);
    if (kind.yearHeader != null) {
      require(columns, kind.yearHeader, kind, year);
      require(columns, kind.monthHeader, kind, year);
    }

    for (int r = headerRow.getRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      // The notes under the table leave Plant ID empty
      if (row == null || text(row, columns, "Plant ID") == null) {
        continue;
      }
      ObjectNode out = result.addObject();
      out.put("change_type", kind.changeType);
      out.put("snapshot_year", year);
      out.put("snapshot_month", month);
      for (String[] column : TEXT_COLUMNS) {
        out.put(column[1], text(row, columns, column[0]));
      }
      out.put("change_year", integer(row, columns, kind.yearHeader));
      out.put("change_month", integer(row, columns, kind.monthHeader));
      // Nameplate and winter capacity start in 2016, balancing authority in 2016 and storage
      // energy capacity later still, so a file without the header has no value for the column
      out.put("balancing_authority_code", text(row, columns, "Balancing Authority Code"));
      out.put("nameplate_capacity_mw", number(row, columns, "Nameplate Capacity (MW)"));
      out.put("net_summer_capacity_mw", number(row, columns, SUMMER_HEADER));
      out.put("net_winter_capacity_mw", number(row, columns, "Net Winter Capacity (MW)"));
      out.put("nameplate_energy_capacity_mwh",
          number(row, columns, "Nameplate Energy Capacity (MWh)"));
    }
  }

  /** Reads the month from the sheet's title, which must name the requested year. */
  private int snapshotMonth(Sheet sheet, int year) throws IOException {
    Row title = sheet.getRow(0);
    String text = title == null ? null : cellString(title.getCell(0));
    Matcher m = TITLE_PERIOD.matcher(text == null ? "" : text);
    if (!m.find() || Integer.parseInt(m.group(2)) != year) {
      throw new IOException("EIA-860M: sheet '" + sheet.getSheetName() + "' of the " + year
          + " file is titled '" + text + "'");
    }
    for (Month month : Month.values()) {
      if (month.getDisplayName(TextStyle.FULL, Locale.US).equalsIgnoreCase(m.group(1))) {
        return month.getValue();
      }
    }
    throw new IOException("EIA-860M: no month in sheet title '" + text + "'");
  }

  private Row findHeaderRow(Sheet sheet) throws IOException {
    for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 5); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      for (int c = 0; c < row.getLastCellNum(); c++) {
        if ("Plant ID".equals(cellString(row.getCell(c)))) {
          return row;
        }
      }
    }
    throw new IOException("EIA-860M: sheet '" + sheet.getSheetName() + "' has no header row");
  }

  private Map<String, Integer> buildColumnIndex(Row headerRow) {
    Map<String, Integer> index = new HashMap<String, Integer>();
    for (int c = 0; c < headerRow.getLastCellNum(); c++) {
      String header = cellString(headerRow.getCell(c));
      if (header != null && !header.trim().isEmpty()) {
        // Some years wrap header cells onto several lines
        index.put(header.trim(), c);
      }
    }
    return index;
  }

  private static void require(Map<String, Integer> columns, String header, SheetKind kind, int year)
      throws IOException {
    if (!columns.containsKey(header)) {
      throw new IOException("EIA-860M: sheet '" + kind.sheetName + "' of the " + year
          + " file has no '" + header + "' column");
    }
  }

  private String text(Row row, Map<String, Integer> columns, String header) {
    Integer column = columns.get(header);
    String value = column == null ? null : cellString(row.getCell(column));
    return value == null || value.trim().isEmpty() ? null : value.trim();
  }

  private Integer integer(Row row, Map<String, Integer> columns, String header) {
    Integer column = header == null ? null : columns.get(header);
    return column == null ? null : cellInt(row.getCell(column));
  }

  private Double number(Row row, Map<String, Integer> columns, String header) {
    Integer column = columns.get(header);
    return column == null ? null : cellDouble(row.getCell(column));
  }
}
