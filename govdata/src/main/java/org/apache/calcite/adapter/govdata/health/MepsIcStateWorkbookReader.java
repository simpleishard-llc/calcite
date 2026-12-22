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

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the survey-year-2021-onward AHRQ MEPS Insurance Component state workbooks
 * ({@code summ_tables/insr/excel/<year>/<State><year>.xlsx}) into the same rows the HTML state
 * tables produce for 2008-2020.
 *
 * <p>AHRQ closed the HTML series after 2020. Each workbook carries one geography; its
 * {@code Table II} sheet has one row per AHRQ table number ({@code II.A.2}, {@code II.C.1}, ...)
 * with eight estimate columns followed by eight {@code Std. Err.} columns, one pair per firm-size
 * column. Only the sixteen top-level tables the HTML series loaded are read. A cell AHRQ prints
 * {@code suppressed} loads as NULL; a trailing {@code *} loads as the value with
 * {@code low_reliability} true. Any other non-numeric cell fails the read.
 */
final class MepsIcStateWorkbookReader {

  /** First survey year published only as workbooks. */
  static final int FIRST_WORKBOOK_YEAR = 2021;

  private static final String SHEET = "Table II";
  private static final String STD_ERR = "Std. Err. ";
  private static final int FIRST_COLUMN = 2;
  private static final int WIDTH = 8;
  private static final String[] SIZES = {"Total", "Less than 10 employees", "10-24 employees",
      "25-99 employees", "100-999 employees", "1000 or more employees",
      "Less than 50 employees", "50 or more employees"};

  /** Census divisions as AHRQ labels them in the 2008-2020 tables. */
  private static final Map<String, String> DIVISION = buildDivisions();

  private MepsIcStateWorkbookReader() {
  }

  /** File-name stem AHRQ uses for a geography (state name without spaces). */
  static String fileStem(String geography) {
    return geography.replace(" ", "");
  }

  /**
   * Parses one geography's workbook into rows for the requested tables.
   *
   * @param tableIds map of AHRQ table number to {source_table id, measure, unit}
   */
  static List<Map<String, Object>> read(byte[] xlsx, int year, String geography,
      Map<String, String[]> tableIds, String url) throws IOException {
    boolean national = MepsIcStateTableTransformer.US.equals(geography);
    String abbr = null;
    String division = null;
    if (!national) {
      abbr = MepsIcStateTableTransformer.STATE_ABBR.get(geography);
      division = DIVISION.get(abbr);
      if (abbr == null || division == null) {
        throw new IllegalStateException("MEPS-IC: unknown state '" + geography + "' for " + url);
      }
    }
    DataFormatter fmt = new DataFormatter();
    try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(xlsx))) {
      Sheet sheet = wb.getSheet(SHEET);
      if (sheet == null) {
        throw new IllegalStateException("MEPS-IC: no '" + SHEET + "' sheet in " + url);
      }
      String title = text(fmt, sheet.getRow(0), 0);
      String expected = national ? "State of United States" : "State of " + geography;
      if (!title.contains(expected) || !title.endsWith(String.valueOf(year))) {
        throw new IllegalStateException("MEPS-IC: sheet title '" + title + "' is not "
            + expected + " for " + year + " in " + url);
      }
      checkHeader(fmt, sheet.getRow(1), url);
      Map<String, Row> byId = new HashMap<String, Row>();
      for (int i = 2; i <= sheet.getLastRowNum(); i++) {
        Row r = sheet.getRow(i);
        String id = text(fmt, r, 0);
        if (!id.isEmpty() && byId.put(id, r) != null) {
          throw new IllegalStateException("MEPS-IC: duplicate row '" + id + "' in " + url);
        }
      }
      List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
      for (Map.Entry<String, String[]> t : tableIds.entrySet()) {
        Row r = byId.get(t.getKey());
        if (r == null) {
          throw new IllegalStateException("MEPS-IC: table " + t.getKey() + " missing in " + url);
        }
        String[] meta = t.getValue();
        for (int i = 0; i < WIDTH; i++) {
          String label = t.getKey();
          MepsIcStateTableTransformer.Cell est = MepsIcStateTableTransformer.cell(
              text(fmt, r, FIRST_COLUMN + i), label, url);
          MepsIcStateTableTransformer.Cell se = MepsIcStateTableTransformer.cell(
              text(fmt, r, FIRST_COLUMN + WIDTH + i), label, url);
          Map<String, Object> row = new LinkedHashMap<String, Object>();
          row.put("survey_year", year);
          row.put("source_table", meta[0]);
          row.put("measure", meta[1]);
          row.put("unit", meta[2]);
          row.put("geo_level", national ? "national" : "state");
          row.put("state_name", national ? null : geography);
          row.put("state_abbr", abbr);
          row.put("census_division", division);
          row.put("firm_size", SIZES[i]);
          row.put("estimate", est.value);
          row.put("std_error", se.value);
          row.put("low_reliability", est.lowReliability);
          out.add(row);
        }
      }
      return out;
    }
  }

  private static void checkHeader(DataFormatter fmt, Row header, String url) {
    for (int i = 0; i < WIDTH; i++) {
      String est = text(fmt, header, FIRST_COLUMN + i);
      String se = text(fmt, header, FIRST_COLUMN + WIDTH + i);
      if (!SIZES[i].equals(est) || !(STD_ERR + SIZES[i]).equals(se)) {
        throw new IllegalStateException("MEPS-IC: unexpected firm-size columns "
            + Arrays.asList(est, se) + " at position " + i + " in " + url);
      }
    }
  }

  private static String text(DataFormatter fmt, Row row, int col) {
    if (row == null) {
      return "";
    }
    Cell c = row.getCell(col);
    return c == null ? "" : fmt.formatCellValue(c).replace('\u00a0', ' ').trim();
  }

  private static Map<String, String> buildDivisions() {
    String[][] d = {
        {"New England", "CT", "ME", "MA", "NH", "RI", "VT"},
        {"Middle Atlantic", "NJ", "NY", "PA"},
        {"East North Central", "IL", "IN", "MI", "OH", "WI"},
        {"West North Central", "IA", "KS", "MN", "MO", "NE", "ND", "SD"},
        {"South Atlantic", "DE", "DC", "FL", "GA", "MD", "NC", "SC", "VA", "WV"},
        {"East South Central", "AL", "KY", "MS", "TN"},
        {"West South Central", "AR", "LA", "OK", "TX"},
        {"Mountain", "AZ", "CO", "ID", "MT", "NV", "NM", "UT", "WY"},
        {"Pacific", "AK", "CA", "HI", "OR", "WA"}};
    Map<String, String> m = new HashMap<String, String>();
    for (String[] g : d) {
      for (int i = 1; i < g.length; i++) {
        m.put(g[i], g[0]);
      }
    }
    return m;
  }
}
