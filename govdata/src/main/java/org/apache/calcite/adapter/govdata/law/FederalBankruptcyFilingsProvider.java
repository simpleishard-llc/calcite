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
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.housing.HmdaLoanLevelAggregateProvider.ResumableHttpStream;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code law.federal_bankruptcy_filings}: the Administrative Office of the U.S.
 * Courts' Table F-2, bankruptcy cases commenced by federal judicial district and Bankruptcy Code
 * chapter, each file covering the twelve months ending on a calendar quarter end.
 *
 * <p>A fetch returns one calendar year: the four quarter ends in it that have been published. Each
 * quarter has a page at a fixed address which links the spreadsheet. Two layouts exist. Through
 * June 2018 one sheet carries chapters 7, 11, 12 and 13; from September 2018 the first sheet
 * carries chapters 7, 11 and 13 and a second sheet chapters 9, 12 and 15.
 *
 * <p>Parsing is strict: the chapter headers must be where the layout says, and the district rows
 * must add up to the file's own national total in every column read, else the fetch fails.
 */
public class FederalBankruptcyFilingsProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(FederalBankruptcyFilingsProvider.class);

  private static final String SITE = "https://www.uscourts.gov";
  private static final String PAGE = SITE + "/data-news/data-tables/%d/%s/bankruptcy-filings/f-2";
  private static final String USER_AGENT = "Apache-Calcite-GovData/1.0";
  private static final int MAX_ATTEMPTS = 3;
  private static final long BACKOFF_MS = 5_000L;
  private static final int TIMEOUT_MS = 60_000;

  /** The first quarter end with a published page. */
  static final LocalDate FIRST_PERIOD = LocalDate.of(2001, 3, 31);
  /** Quarter ends the Courts published as PDF only. */
  static final Set<LocalDate> PDF_ONLY = new HashSet<LocalDate>(
      Arrays.asList(LocalDate.of(2004, 12, 31), LocalDate.of(2005, 3, 31)));
  /**
   * Days after a quarter end within which a missing page means the table is not published yet.
   * The Courts post a quarter's tables about a month after it ends.
   */
  static final int PUBLICATION_LAG_DAYS = 120;

  private static final String[] QUARTER_ENDS = {"03/31", "06/30", "09/30", "12/31"};

  private static final Pattern FILE_LINK =
      Pattern.compile("href=\"(/sites/default/files/[^\"]*f[-_]*2[^\"]*\\.xlsx?)\"",
          Pattern.CASE_INSENSITIVE);
  private static final Pattern HEADER_CHAPTER = Pattern.compile("CHAP[A-Z]*[ .]*(\\d+)");
  private static final Pattern CIRCUIT = Pattern.compile("(\\d{1,2})(ST|ND|RD|TH)");
  private static final Pattern DISTRICT = Pattern.compile("(A[KLRZ]|C[AOT]|D[CE]|FL|GA|GUAM|GU|HI"
      + "|I[ADLN]|K[SY]|LA|M[ADEINOST]|N[CDEHJMVY]|NMI|O[HKR]|P[AR]|RI|S[CD]|T[NX]|UT|V[AIT]"
      + "|W[AIVY])(,[NSEMWC])?");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    int year = Integer.parseInt(variables.get("year"));
    LocalDate today = LocalDate.now(ZoneOffset.UTC);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (String quarterEnd : QUARTER_ENDS) {
      LocalDate period = LocalDate.of(year, Integer.parseInt(quarterEnd.substring(0, 2)),
          Integer.parseInt(quarterEnd.substring(3)));
      if (period.isBefore(FIRST_PERIOD) || PDF_ONLY.contains(period) || !period.isBefore(today)) {
        continue;
      }
      String pageUrl = String.format(Locale.ROOT, PAGE, Integer.valueOf(year), quarterEnd);
      String html = page(pageUrl);
      if (html == null) {
        if (today.isAfter(period.plusDays(PUBLICATION_LAG_DAYS))) {
          throw new IOException("Bankruptcy F-2: no page for the period ending " + period
              + " at " + pageUrl);
        }
        LOGGER.info("Bankruptcy F-2: period ending {} is not published yet", period);
        continue;
      }
      String fileUrl = fileUrl(html, pageUrl);
      byte[] bytes = readThroughCache(rawCache, fileUrl);
      List<Map<String, Object>> quarter = parse(new ByteArrayInputStream(bytes), period);
      LOGGER.info("Bankruptcy F-2 {}: {} district rows from {}", period,
          Integer.valueOf(quarter.size()), fileUrl);
      rows.addAll(quarter);
    }
    return rows.iterator();
  }

  /** The page's HTML, or null when the site has no page there. */
  private static String page(String url) throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      try {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setRequestProperty("User-Agent", USER_AGENT);
        int status = conn.getResponseCode();
        if (status == HttpURLConnection.HTTP_NOT_FOUND) {
          return null;
        }
        if (status != HttpURLConnection.HTTP_OK) {
          throw new IOException("HTTP " + status + " from " + url);
        }
        try (InputStream in = conn.getInputStream()) {
          return new String(readAll(in), StandardCharsets.UTF_8);
        }
      } catch (IOException e) {
        last = e;
        LOGGER.warn("Bankruptcy F-2: attempt {}/{} failed for {}: {}", Integer.valueOf(attempt),
            Integer.valueOf(MAX_ATTEMPTS), url, e.getMessage());
        pause();
      }
    }
    throw last;
  }

  private static void pause() throws IOException {
    try {
      Thread.sleep(BACKOFF_MS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("Interrupted while retrying a U.S. Courts request", e);
    }
  }

  /** The one spreadsheet a Table F-2 page links. */
  static String fileUrl(String html, String pageUrl) throws IOException {
    Set<String> links = new HashSet<String>();
    Matcher m = FILE_LINK.matcher(html);
    while (m.find()) {
      links.add(m.group(1));
    }
    if (links.size() != 1) {
      throw new IOException("Bankruptcy F-2: expected one spreadsheet link on " + pageUrl
          + ", found " + links);
    }
    return SITE + links.iterator().next();
  }

  private static byte[] readThroughCache(RawCache rawCache, String url) throws IOException {
    try (InputStream in = rawCache.openStream(url,
        () -> ResumableHttpStream.open("U.S. Courts Table F-2", USER_AGENT, url, BACKOFF_MS))) {
      return readAll(in);
    }
  }

  private static byte[] readAll(InputStream in) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[1 << 16];
    int n;
    while ((n = in.read(buf)) != -1) {
      out.write(buf, 0, n);
    }
    return out.toByteArray();
  }

  /** Parses one Table F-2 workbook into one row per judicial district. */
  static List<Map<String, Object>> parse(InputStream in, LocalDate period) throws IOException {
    try (Workbook wb = WorkbookFactory.create(in)) {
      Sheet main = wb.getSheetAt(0);
      boolean split = wb.getNumberOfSheets() > 1 && !chapters(wb.getSheetAt(1)).isEmpty();
      List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
      if (!split) {
        requireChapters(main, period, "2=7", "3=11", "4=12", "5=13");
        // columns: total, ch7, ch11, ch12, ch13, business total, nonbusiness total
        for (District d : districts(main, period, 1, 2, 3, 4, 5, 6, 11)) {
          rows.add(row(period, d, d.values[0], d.values[1], null, d.values[2], d.values[3],
              d.values[4], null, d.values[5], d.values[6]));
        }
        return rows;
      }
      requireChapters(main, period, "2=7", "3=11", "4=13");
      Sheet other = wb.getSheetAt(1);
      requireChapters(other, period, "2=9", "3=12", "4=15");
      Map<String, District> rest = new HashMap<String, District>();
      for (District d : districts(other, period, 1, 2, 3, 4)) {
        rest.put(d.code, d);
      }
      // columns: total, ch7, ch11, ch13, business total, nonbusiness total
      for (District d : districts(main, period, 1, 2, 3, 4, 6, 11)) {
        District o = rest.remove(d.code);
        if (o == null || o.values[0] != d.values[0]) {
          throw new IOException("Bankruptcy F-2 " + period + ": district " + d.code
              + " does not match between the two sheets");
        }
        rows.add(row(period, d, d.values[0], d.values[1], Long.valueOf(o.values[1]), d.values[2],
            o.values[2], d.values[3], Long.valueOf(o.values[3]), d.values[4], d.values[5]));
      }
      if (!rest.isEmpty()) {
        throw new IOException("Bankruptcy F-2 " + period + ": districts only on the second sheet: "
            + rest.keySet());
      }
      return rows;
    }
  }

  private static Map<String, Object> row(LocalDate period, District d, long total, long ch7,
      Long ch9, long ch11, long ch12, long ch13, Long ch15, long business, long nonbusiness) {
    Map<String, Object> m = new LinkedHashMap<String, Object>();
    m.put("year", Integer.valueOf(period.getYear()));
    m.put("period_end", period.toString());
    m.put("circuit", d.circuit);
    m.put("district_code", d.code);
    m.put("state_abbr", stateAbbr(d.code));
    m.put("total_filings", Long.valueOf(total));
    m.put("chapter_7_filings", Long.valueOf(ch7));
    m.put("chapter_9_filings", ch9);
    m.put("chapter_11_filings", Long.valueOf(ch11));
    m.put("chapter_12_filings", Long.valueOf(ch12));
    m.put("chapter_13_filings", Long.valueOf(ch13));
    m.put("chapter_15_filings", ch15);
    m.put("business_filings", Long.valueOf(business));
    m.put("nonbusiness_filings", Long.valueOf(nonbusiness));
    return m;
  }

  /** The state or territory of a district code such as {@code NY,N}. */
  static String stateAbbr(String districtCode) {
    int comma = districtCode.indexOf(',');
    String area = comma < 0 ? districtCode : districtCode.substring(0, comma);
    return "NMI".equals(area) ? "MP" : area;
  }

  /** A district row: its circuit, code and the values of the requested columns. */
  private static final class District {
    private final String circuit;
    private final String code;
    private final long[] values;

    private District(String circuit, String code, long[] values) {
      this.circuit = circuit;
      this.code = code;
      this.values = values;
    }
  }

  /**
   * The district rows below a sheet's national total row, up to the first footnote. Fails unless
   * they add up to that total in each requested column.
   */
  private static List<District> districts(Sheet sheet, LocalDate period, int... columns)
      throws IOException {
    DataFormatter fmt = new DataFormatter();
    List<District> out = new ArrayList<District>();
    Set<String> seen = new HashSet<String>();
    long[] national = null;
    long[] sums = new long[columns.length];
    String circuit = "DC"; // the District of Columbia precedes the 1st circuit's heading
    for (Row row : sheet) {
      String label = label(fmt, row);
      if (national == null) {
        if ("TOTAL".equals(label)) {
          national = values(fmt, row, period, columns);
        }
        continue;
      }
      if (label.isEmpty()) {
        continue;
      }
      Matcher c = CIRCUIT.matcher(label);
      if (c.matches()) {
        circuit = c.group(1);
        continue;
      }
      if (!DISTRICT.matcher(label).matches()) {
        break;
      }
      String code = "GUAM".equals(label) ? "GU" : label;
      if (!seen.add(code)) {
        throw new IOException("Bankruptcy F-2 " + period + ": district " + code + " twice on sheet "
            + sheet.getSheetName());
      }
      long[] v = values(fmt, row, period, columns);
      for (int i = 0; i < v.length; i++) {
        sums[i] += v[i];
      }
      out.add(new District(circuit, code, v));
    }
    if (national == null) {
      throw new IOException("Bankruptcy F-2 " + period + ": no total row on sheet "
          + sheet.getSheetName());
    }
    if (!Arrays.equals(national, sums)) {
      throw new IOException("Bankruptcy F-2 " + period + ": district rows add to "
          + Arrays.toString(sums) + " but the national total row is " + Arrays.toString(national)
          + " on sheet " + sheet.getSheetName());
    }
    return out;
  }

  /** Column 0 without the dot leaders, spaces and footnote marks, upper case. */
  private static String label(DataFormatter fmt, Row row) {
    Cell cell = row.getCell(0);
    if (cell == null) {
      return "";
    }
    return fmt.formatCellValue(cell).replaceAll("[\\s.…²]", "").toUpperCase(Locale.ROOT);
  }

  private static long[] values(DataFormatter fmt, Row row, LocalDate period, int[] columns)
      throws IOException {
    long[] v = new long[columns.length];
    for (int i = 0; i < columns.length; i++) {
      v[i] = count(fmt, row.getCell(columns[i]), period, row.getRowNum());
    }
    return v;
  }

  /** A case count: a number, comma-grouped text, or a dash, which the tables print for zero. */
  private static long count(DataFormatter fmt, Cell cell, LocalDate period, int r)
      throws IOException {
    if (cell != null && cell.getCellType() == CellType.NUMERIC) {
      return Math.round(cell.getNumericCellValue());
    }
    String text = cell == null ? "" : fmt.formatCellValue(cell).trim().replace(",", "");
    if ("-".equals(text)) {
      return 0L;
    }
    if (!text.matches("\\d+")) {
      throw new IOException("Bankruptcy F-2 " + period + " row " + (r + 1) + ": '" + text
          + "' is not a case count");
    }
    return Long.parseLong(text);
  }

  /**
   * The chapter number named by the headers of columns 1-5, keyed by column. A header may be
   * spread over several rows above the total row.
   */
  private static Map<Integer, Integer> chapters(Sheet sheet) {
    DataFormatter fmt = new DataFormatter();
    Map<Integer, StringBuilder> headers = new HashMap<Integer, StringBuilder>();
    for (Row row : sheet) {
      if ("TOTAL".equals(label(fmt, row))) {
        break;
      }
      for (int col = 1; col <= 5; col++) {
        Cell cell = row.getCell(col);
        if (cell != null) {
          headers.computeIfAbsent(col, k -> new StringBuilder())
              .append(fmt.formatCellValue(cell)).append(' ');
        }
      }
    }
    Map<Integer, Integer> out = new HashMap<Integer, Integer>();
    for (Map.Entry<Integer, StringBuilder> e : headers.entrySet()) {
      String text = e.getValue().toString().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
      Matcher m = HEADER_CHAPTER.matcher(text);
      if (m.find()) {
        out.put(e.getKey(), Integer.valueOf(m.group(1)));
      }
    }
    return out;
  }

  private static void requireChapters(Sheet sheet, LocalDate period, String... expected)
      throws IOException {
    Map<Integer, Integer> found = chapters(sheet);
    for (String pair : expected) {
      String[] p = pair.split("=");
      Integer chapter = found.get(Integer.valueOf(p[0]));
      if (chapter == null || chapter.intValue() != Integer.parseInt(p[1])) {
        throw new IOException("Bankruptcy F-2 " + period + ": column " + p[0] + " of sheet "
            + sheet.getSheetName() + " should be chapter " + p[1] + ", headers are " + found);
      }
    }
  }
}
