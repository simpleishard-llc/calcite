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

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Census Housing Vacancy Survey homeownership rates by state, quarterly and annual, with the
 * published 90 percent margins of error, mapped into {@code hvs_homeownership_by_state}.
 *
 * <p>Three published sources, all discovered from the census.gov index pages because the file
 * names embed the year:
 * <ul>
 * <li>quarterly Table 3 (rate and margin of error per state, 2005 onward);</li>
 * <li>the newest annual Table 15 (rate by state and United States, 1984 onward);</li>
 * <li>one annual Table B-3 per year (margins of error, 2008 onward; earlier years publish
 * standard errors only and carry no margin here).</li>
 * </ul>
 */
public class HvsHomeownershipByStateDataProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(HvsHomeownershipByStateDataProvider.class);

  private static final String RATES_PAGE = "https://www.census.gov/housing/hvs/data/rates.html";
  private static final String ANNUAL_PAGE =
      "https://www.census.gov/housing/hvs/data/prevann.html";

  private static final Pattern TABLE3_LINK =
      Pattern.compile("href=\"([^\"]*/tab3_state05_(\\d{4})_hmr\\.xlsx)\"");
  /** annualYY/annYYt_15.xlsx, annYYt15.xls, annYYt_b3.xls(x), annYYtb3.xls. */
  private static final Pattern ANNUAL_LINK =
      Pattern.compile("href=\"([^\"]*/annual(\\d{2})/ann\\2t_?(15|b3)\\.xlsx?)\"");
  private static final Pattern QUARTER_HEADER =
      Pattern.compile("^(\\*)?\\s*(First|Second|Third|Fourth)\\s+Quarter\\s+(\\d{4})(\\*)?$");
  private static final Pattern YEAR_HEADER =
      Pattern.compile("^(\\d{4})(r\\d+)?(\\*)?$");

  private static final int FIRST_ANNUAL_MOE_YEAR = 2008;
  /** census.gov lists a 2022 Table B-3 whose link answers 404. */
  private static final int BROKEN_MOE_YEAR = 2022;
  private static final int STATE_COUNT = 51;
  private static final String NATIONAL = "United States";
  private static final String ANNUAL = "annual";

  private static final Map<String, String> STATE_FIPS = buildStateFips();

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String ratesHtml = page(RATES_PAGE);
    Matcher t3 = TABLE3_LINK.matcher(ratesHtml);
    if (!t3.find()) {
      throw new IOException("hvs states: no Table 3 link on " + RATES_PAGE);
    }
    String table3Url = resolve(RATES_PAGE, t3.group(1));

    TreeMap<Integer, String> rateUrls = new TreeMap<Integer, String>();
    TreeMap<Integer, String> moeUrls = new TreeMap<Integer, String>();
    Matcher a = ANNUAL_LINK.matcher(page(ANNUAL_PAGE));
    while (a.find()) {
      int yy = Integer.parseInt(a.group(2));
      int year = yy >= 90 ? 1900 + yy : 2000 + yy;
      ("15".equals(a.group(3)) ? rateUrls : moeUrls).put(year, resolve(ANNUAL_PAGE, a.group(1)));
    }
    if (rateUrls.isEmpty()) {
      throw new IOException("hvs states: no annual Table 15 link on " + ANNUAL_PAGE);
    }
    int latestAnnual = rateUrls.lastKey();

    LOGGER.info("HvsHomeownershipByStateDataProvider: Table 3 {} ; Table 15 {}", table3Url,
        rateUrls.get(latestAnnual));
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    rows.addAll(parseQuarterly(HvsDownload.fetch(table3Url)));

    Map<String, Map<String, Object>> annual =
        parseAnnualRates(HvsDownload.fetch(rateUrls.get(latestAnnual)));
    for (int year = FIRST_ANNUAL_MOE_YEAR; year <= latestAnnual; year++) {
      String url = moeUrls.get(year);
      if (url == null) {
        throw new IOException("hvs states: no Table B-3 link for " + year + " on " + ANNUAL_PAGE);
      }
      byte[] body;
      try {
        body = HvsDownload.fetch(url);
      } catch (FileNotFoundException e) {
        if (year != BROKEN_MOE_YEAR) {
          throw e;
        }
        LOGGER.warn("hvs states: {} annual margins of error are not downloadable: {}", year,
            e.getMessage());
        continue;
      }
      for (Map.Entry<String, Double> moe : parseAnnualMargins(body, year).entrySet()) {
        Map<String, Object> row = annual.get(year + "|" + moe.getKey());
        if (row == null) {
          throw new IOException("hvs states: Table B-3 " + year + " has a margin for "
              + moe.getKey() + " with no Table 15 rate");
        }
        row.put("margin_of_error_pct", moe.getValue());
      }
    }
    rows.addAll(annual.values());
    LOGGER.info("HvsHomeownershipByStateDataProvider: {} rows", rows.size());
    return rows.iterator();
  }

  /** Table 3: blocks of four quarters, each a rate column followed by its margin column. */
  static List<Map<String, Object>> parseQuarterly(byte[] body) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Map<String, Integer> statesPerPeriod = new HashMap<String, Integer>();
    try (ByteArrayInputStream is = new ByteArrayInputStream(body);
         Workbook wb = WorkbookFactory.create(is)) {
      Sheet sheet = wb.getSheetAt(0);
      List<int[]> columns = null; // {column, year, quarter, partial}
      for (int i = 0; i <= sheet.getLastRowNum(); i++) {
        Row r = sheet.getRow(i);
        String label = r == null ? null : text(r.getCell(0));
        if (label == null) {
          continue;
        }
        if (label.startsWith("Footnotes")) {
          columns = null;
          continue;
        }
        if ("State".equals(label)) {
          columns = quarterColumns(sheet, i);
          continue;
        }
        if (columns == null || label.startsWith("Table")) {
          continue;
        }
        String state = stateName(label, "Table 3", i);
        for (int[] col : columns) {
          Double rate = number(r.getCell(col[0]), "Table 3", i);
          Double moe = number(r.getCell(col[0] + 1), "Table 3", i);
          if (rate == null && moe == null) {
            continue; // quarter not yet published
          }
          if (rate == null || moe == null) {
            throw new IOException("hvs states Table 3: row " + (i + 1) + " " + state + " "
                + col[1] + " Q" + col[2] + " has rate=" + rate + " moe=" + moe);
          }
          Map<String, Object> row =
              row(state, col[1], "Q" + col[2], col[2], rate, false, col[3] == 1);
          row.put("margin_of_error_pct", moe);
          rows.add(row);
          String period = col[1] + " Q" + col[2];
          Integer n = statesPerPeriod.get(period);
          statesPerPeriod.put(period, n == null ? 1 : n + 1);
        }
      }
    }
    if (rows.isEmpty()) {
      throw new IOException("hvs states Table 3: workbook parsed to zero rows");
    }
    for (Map.Entry<String, Integer> e : statesPerPeriod.entrySet()) {
      if (e.getValue() != STATE_COUNT) {
        throw new IOException("hvs states Table 3: " + e.getKey() + " has " + e.getValue()
            + " states, expected " + STATE_COUNT);
      }
    }
    return rows;
  }

  /** The quarter header is one cell, or three stacked cells, below the "State" row. */
  private static List<int[]> quarterColumns(Sheet sheet, int headerRow) throws IOException {
    List<int[]> columns = new ArrayList<int[]>();
    for (int c = 1; c <= 7; c += 2) {
      StringBuilder header = new StringBuilder();
      for (int i = headerRow; i < headerRow + 4; i++) {
        Row r = sheet.getRow(i);
        String s = r == null ? null : text(r.getCell(c));
        if (s != null) {
          header.append(s).append(' ');
        }
      }
      Matcher m = QUARTER_HEADER.matcher(header.toString().trim());
      String moeHeader = text(sheet.getRow(headerRow).getCell(c + 1));
      if (!m.matches() || moeHeader == null || !moeHeader.startsWith("Margin of Error")) {
        throw new IOException("hvs states Table 3: row " + (headerRow + 1) + " col " + c
            + " unrecognised header '" + header + "' / '" + moeHeader + "'");
      }
      int quarter = "First".equals(m.group(2)) ? 1 : "Second".equals(m.group(2)) ? 2
          : "Third".equals(m.group(2)) ? 3 : 4;
      int partial = m.group(1) != null || m.group(4) != null ? 1 : 0;
      columns.add(new int[] {c, Integer.parseInt(m.group(3)), quarter, partial});
    }
    return columns;
  }

  /** Table 15: blocks of year columns. Keyed "year|state"; revised columns supersede. */
  static Map<String, Map<String, Object>> parseAnnualRates(byte[] body) throws IOException {
    Map<String, Map<String, Object>> rows = new LinkedHashMap<String, Map<String, Object>>();
    try (ByteArrayInputStream is = new ByteArrayInputStream(body);
         Workbook wb = WorkbookFactory.create(is)) {
      Sheet sheet = wb.getSheetAt(0);
      Map<Integer, Matcher> columns = null;
      for (int i = 0; i <= sheet.getLastRowNum(); i++) {
        Row r = sheet.getRow(i);
        if (r == null) {
          continue;
        }
        String label = text(r.getCell(0));
        String first = text(r.getCell(1));
        if (label == null) {
          if (first != null && YEAR_HEADER.matcher(first).matches()) {
            columns = new LinkedHashMap<Integer, Matcher>();
            for (int c = 1; c < r.getLastCellNum(); c++) {
              String h = text(r.getCell(c));
              if (h == null) {
                continue;
              }
              Matcher m = YEAR_HEADER.matcher(h);
              if (!m.matches()) {
                throw new IOException("hvs states Table 15: row " + (i + 1)
                    + " unrecognised year header '" + h + "'");
              }
              columns.put(c, m);
            }
          }
          continue;
        }
        if (label.startsWith("Footnotes")) {
          columns = null;
          continue;
        }
        if (columns == null || label.startsWith("Table")) {
          continue;
        }
        String state = stateName(label, "Table 15", i);
        for (Map.Entry<Integer, Matcher> col : columns.entrySet()) {
          Double rate = number(r.getCell(col.getKey()), "Table 15", i);
          if (rate == null) {
            continue;
          }
          int year = Integer.parseInt(col.getValue().group(1));
          boolean revised = col.getValue().group(2) != null;
          String key = year + "|" + state;
          Map<String, Object> prior = rows.get(key);
          if (prior != null && Boolean.TRUE.equals(prior.get("is_revised")) && !revised) {
            continue;
          }
          rows.put(key,
              row(state, year, ANNUAL, null, rate, revised, col.getValue().group(3) != null));
        }
      }
    }
    if (rows.isEmpty()) {
      throw new IOException("hvs states Table 15: workbook parsed to zero rows");
    }
    return rows;
  }

  /** Table B-3 for one year: state (and, in some years, United States) to margin of error. */
  static Map<String, Double> parseAnnualMargins(byte[] body, int year) throws IOException {
    String table = "Table B-3 " + year;
    Map<String, Double> margins = new LinkedHashMap<String, Double>();
    try (ByteArrayInputStream is = new ByteArrayInputStream(body);
         Workbook wb = WorkbookFactory.create(is)) {
      Sheet sheet = wb.getSheetAt(0);
      // header words are stacked over several rows, some hyphenated ("Home-" / "ownership")
      Map<Integer, String> headers = new TreeMap<Integer, String>();
      int column = -1;
      boolean titled = false;
      for (int i = 0; i <= sheet.getLastRowNum(); i++) {
        Row r = sheet.getRow(i);
        if (r == null) {
          continue;
        }
        String label = text(r.getCell(0));
        if (label == null) {
          for (int c = 1; column < 0 && c < r.getLastCellNum(); c++) {
            appendHeader(headers, c, text(r.getCell(c)));
          }
          continue;
        }
        titled |= label.endsWith(String.valueOf(year));
        if (label.startsWith("Footnotes")) {
          break;
        }
        String name = clean(label);
        if (!NATIONAL.equals(name) && !STATE_FIPS.containsKey(name)) {
          // a "State" header row carries column words beside its label
          for (int c = 1; column < 0 && c < r.getLastCellNum(); c++) {
            appendHeader(headers, c, text(r.getCell(c)));
          }
          continue;
        }
        if (column < 0) {
          column = homeownershipColumn(headers, table);
        }
        Double moe = number(r.getCell(column), table, i);
        if (moe == null) {
          throw new IOException("hvs states " + table + ": no margin for " + name);
        }
        margins.put(name, moe);
      }
      if (!titled) {
        throw new IOException("hvs states " + table + ": title does not name " + year);
      }
    }
    int states = margins.size() - (margins.containsKey(NATIONAL) ? 1 : 0);
    if (states != STATE_COUNT) {
      throw new IOException("hvs states " + table + ": " + states + " states, expected "
          + STATE_COUNT);
    }
    return Collections.unmodifiableMap(margins);
  }

  private static void appendHeader(Map<Integer, String> headers, int column, String word) {
    if (word != null) {
      String prior = headers.get(column);
      String joined = word.replace("-", "").toLowerCase(Locale.ROOT);
      headers.put(column, prior == null ? joined : prior + joined);
    }
  }

  private static int homeownershipColumn(Map<Integer, String> headers, String table)
      throws IOException {
    List<Integer> matches = new ArrayList<Integer>();
    for (Map.Entry<Integer, String> e : headers.entrySet()) {
      if (e.getValue().contains("homeownership")) {
        matches.add(e.getKey());
      }
    }
    if (matches.size() != 1) {
      throw new IOException("hvs states " + table + ": expected one homeownership column, headers "
          + headers);
    }
    return matches.get(0);
  }

  private static Map<String, Object> row(String state, int year, String period, Integer quarter,
      double rate, boolean revised, boolean partial) {
    boolean national = NATIONAL.equals(state);
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("type", "hvs_homeownership_by_state");
    row.put("geo_level", national ? "national" : "state");
    row.put("state_fips", national ? null : STATE_FIPS.get(state));
    row.put("state_name", state);
    row.put("data_year", year);
    row.put("period", period);
    row.put("quarter", quarter);
    row.put("homeownership_rate_pct", rate);
    row.put("margin_of_error_pct", null);
    row.put("is_revised", revised);
    row.put("is_partial_collection", partial);
    return row;
  }

  /** Row label without its dot leaders and the stray apostrophe some labels carry. */
  private static String clean(String label) {
    return label.replaceAll("[.\\u2026'\\s]+$", "");
  }

  private static String stateName(String label, String table, int rowIdx) throws IOException {
    String name = clean(label);
    if (!NATIONAL.equals(name) && !STATE_FIPS.containsKey(name)) {
      throw new IOException("hvs states " + table + ": row " + (rowIdx + 1)
          + " unrecognised label '" + label + "'");
    }
    return name;
  }

  private static String text(Cell c) {
    if (c == null) {
      return null;
    }
    String s;
    if (c.getCellType() == CellType.NUMERIC) {
      double d = c.getNumericCellValue();
      s = d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d);
    } else if (c.getCellType() == CellType.STRING) {
      s = c.getStringCellValue();
    } else {
      return null;
    }
    s = s.trim();
    return s.isEmpty() ? null : s;
  }

  private static Double number(Cell c, String table, int rowIdx) throws IOException {
    if (c == null || c.getCellType() == CellType.BLANK
        || c.getCellType() == CellType.STRING && c.getStringCellValue().trim().isEmpty()) {
      return null;
    }
    if (c.getCellType() == CellType.NUMERIC
        || c.getCellType() == CellType.FORMULA
            && c.getCachedFormulaResultType() == CellType.NUMERIC) {
      return c.getNumericCellValue();
    }
    throw new IOException("hvs states " + table + ": row " + (rowIdx + 1)
        + " non-numeric cell '" + c + "'");
  }

  private static String page(String url) throws IOException {
    return new String(HvsDownload.fetch(url), StandardCharsets.UTF_8);
  }

  private static String resolve(String base, String href) {
    return URI.create(base).resolve(href).toString();
  }

  private static Map<String, String> buildStateFips() {
    String pairs = "Alabama=01,Alaska=02,Arizona=04,Arkansas=05,California=06,Colorado=08,"
        + "Connecticut=09,Delaware=10,District of Columbia=11,Florida=12,Georgia=13,Hawaii=15,"
        + "Idaho=16,Illinois=17,Indiana=18,Iowa=19,Kansas=20,Kentucky=21,Louisiana=22,Maine=23,"
        + "Maryland=24,Massachusetts=25,Michigan=26,Minnesota=27,Mississippi=28,Missouri=29,"
        + "Montana=30,Nebraska=31,Nevada=32,New Hampshire=33,New Jersey=34,New Mexico=35,"
        + "New York=36,North Carolina=37,North Dakota=38,Ohio=39,Oklahoma=40,Oregon=41,"
        + "Pennsylvania=42,Rhode Island=44,South Carolina=45,South Dakota=46,Tennessee=47,"
        + "Texas=48,Utah=49,Vermont=50,Virginia=51,Washington=53,West Virginia=54,"
        + "Wisconsin=55,Wyoming=56";
    Map<String, String> m = new HashMap<String, String>();
    for (String pair : pairs.split(",")) {
      int eq = pair.indexOf('=');
      m.put(pair.substring(0, eq), pair.substring(eq + 1));
    }
    return Collections.unmodifiableMap(m);
  }
}
