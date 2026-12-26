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
// storage-provider-guard:ignore-file - audited: every filesystem op here targets a local temp
// file from StagingDirectory.newTempFile, never an object-store URI.

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.govdata.GovDataException;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code house_disbursements}: the transaction-level lines of the House's
 * quarterly Statement of Disbursements (SOD), published by the Chief Administrative Officer of
 * the House at
 * {@code house.gov/the-house-explained/open-government/statement-of-disbursements}.
 *
 * <p>Each quarter is two CSV "grids" (detail and summary). This provider reads the detail grid
 * only; the summary grid is subtotals of it. The grids have no stable URL pattern (the folder,
 * file name and spelling change between quarters), so the quarters are found on the two listing
 * pages: the current page, which carries the newest statement, and its archive page. A quarter
 * is identified by the {@code YYYYqN} in the file name of its statement PDF, and its detail grid
 * is the CSV linked under it whose link text says "DETAIL".
 *
 * <p>The {@code year} dimension is the calendar year of the quarter, so one year is up to four
 * statements. A year with no published quarter yields no rows.
 *
 * <p>The grids come in two shapes: 12 columns through the second quarter of 2023 and 18 from the
 * third quarter of 2023 (which adds the organization code, program code, budget object class and
 * code, vendor id and fiscal/legislative year). Columns are read by header name, so the added
 * ones are null for the older quarters. Only rows whose SORT SEQUENCE is {@code DETAIL} are
 * kept; {@code SUBTOTAL} and {@code GRAND TOTAL FOR ORGANIZATION} rows restate them.
 *
 * <p>Two source quirks are handled by rule, not skipped. Older grids are Windows-1252 rather than
 * UTF-8, so a file that is not valid UTF-8 is read as Windows-1252. A vendor name containing an
 * unquoted comma makes a row one field too wide; the extra field is the second half of the vendor
 * name (the field after VENDOR NAME), so those two are joined back with a comma. Any other row
 * whose width differs from the header throws. A handful of date cells carry a mistyped year
 * (see {@link #putDate}); those cells are null and logged.
 */
public class HouseDisbursementsProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(HouseDisbursementsProvider.class);

  static final String TABLE = "house_disbursements";

  /** First calendar year with a machine-readable grid (verified live 2026-12-25). */
  static final int FIRST_YEAR = 2016;

  private static final String SITE = "https://www.house.gov";
  private static final String PAGE = SITE + "/the-house-explained/open-government/statement-of-disbursements";
  private static final String ARCHIVE_PAGE = PAGE + "/archive";

  /** Statement PDF file name, e.g. {@code 2026q2_singlevolume_signed.pdf}: year and quarter. */
  private static final Pattern STATEMENT_PDF =
      Pattern.compile("href=\"[^\"]*?/(\\d{4})[qQ]([1-4])[_-]singlevolume[^\"]*\\.pdf\"");

  private static final Pattern CSV_LINK =
      Pattern.compile("href=\"([^\"]+\\.csv)\"[^>]*>([^<]*)</a>", Pattern.CASE_INSENSITIVE);

  /** Grids print years as two digits ("3-Jan-18") or, in some quarters, four ("03-JAN-2019"). */
  private static final DateTimeFormatter SOURCE_DATE_2 =
      new DateTimeFormatterBuilder().parseCaseInsensitive()
          .appendPattern("d-MMM-uu").toFormatter(Locale.US);
  private static final DateTimeFormatter SOURCE_DATE_4 =
      new DateTimeFormatterBuilder().parseCaseInsensitive()
          .appendPattern("d-MMM-uuuu").toFormatter(Locale.US);

  /**
   * A date more than this many years from the statement year is a typo. Real periods run years
   * past a statement (a term ending in 2026 on a 2024 line), so only centuries-off values such
   * as 0026, 1818 and 3019 are caught.
   */
  static final int DATE_YEARS_RANGE = 30;

  /** Leading "2026 " or "FISCAL YEAR 2023 " on an ORGANIZATION value. */
  private static final Pattern ORG_YEAR_PREFIX =
      Pattern.compile("^(?:FISCAL YEAR )?(\\d{4}) (.+)$");

  /** One quarter's detail grid. */
  static final class Quarter {
    final int year;
    final int quarter;
    final String csvUrl;

    Quarter(int year, int quarter, String csvUrl) {
      this.year = year;
      this.quarter = quarter;
      this.csvUrl = csvUrl;
    }
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    if (!TABLE.equals(config.getName())) {
      throw new GovDataException("HouseDisbursementsProvider does not serve table '"
          + config.getName() + "'");
    }
    String yearText = variables.get("year");
    if (yearText == null || yearText.isEmpty()) {
      throw new IOException(TABLE + ": the 'year' dimension is required");
    }
    int year = Integer.parseInt(yearText);
    if (year < FIRST_YEAR) {
      throw new IOException(TABLE + ": no machine-readable statement before " + FIRST_YEAR
          + " (requested " + year + ")");
    }
    Map<String, Quarter> found = new TreeMap<String, Quarter>();
    for (String page : new String[] {PAGE, ARCHIVE_PAGE}) {
      for (Quarter q : parseListing(readPage(page))) {
        found.put(q.year + "q" + q.quarter, q);
      }
    }
    Deque<Quarter> tasks = new ArrayDeque<Quarter>();
    for (Quarter q : found.values()) {
      if (q.year == year) {
        tasks.addLast(q);
      }
    }
    LOGGER.info("{}: {} has {} published quarter(s)", TABLE, year, tasks.size());
    return new RowIterator(tasks);
  }

  /**
   * A listing page, fetched fresh each run: a new quarter is added to it without notice. It is
   * HTML, which {@link ZipDownloadUtils#downloadToFile} refuses, so it is read directly.
   */
  private static String readPage(String url) throws IOException {
    HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(30)).build();
    HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(60))
        .header("User-Agent", "Apache-Calcite-GovData/1.0").GET().build();
    try {
      HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
      if (resp.statusCode() != 200) {
        throw new IOException("HTTP " + resp.statusCode() + " from " + url);
      }
      return resp.body();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("Interrupted reading " + url, e);
    }
  }

  /**
   * Finds each quarter's detail-grid link in a listing page: the statement PDF link names the
   * quarter, and the first CSV link after it (before the next statement) whose text says DETAIL
   * is its detail grid. A statement with no such link is not listed.
   */
  static List<Quarter> parseListing(String html) {
    List<Quarter> out = new ArrayList<Quarter>();
    Matcher pdf = STATEMENT_PDF.matcher(html);
    List<int[]> marks = new ArrayList<int[]>();
    while (pdf.find()) {
      marks.add(new int[] {pdf.end(), Integer.parseInt(pdf.group(1)),
          Integer.parseInt(pdf.group(2))});
    }
    for (int i = 0; i < marks.size(); i++) {
      int from = marks.get(i)[0];
      int to = i + 1 < marks.size() ? marks.get(i + 1)[0] : html.length();
      Matcher csv = CSV_LINK.matcher(html.substring(from, to));
      while (csv.find()) {
        if (csv.group(2).toUpperCase(Locale.ROOT).contains("DETAIL")) {
          out.add(new Quarter(marks.get(i)[1], marks.get(i)[2], absolute(csv.group(1))));
          break;
        }
      }
    }
    return out;
  }

  private static String absolute(String href) {
    String h = href.replace(" ", "%20");
    return h.startsWith("http") ? h : SITE + h;
  }

  /** Works through the quarters lazily, one grid on disk at a time. */
  private static final class RowIterator implements Iterator<Map<String, Object>> {
    private final Deque<Quarter> tasks;
    private Quarter current;
    private File file;
    private BufferedReader reader;
    private List<String> header;
    private int rowSeq;
    private long lineNo;
    private Map<String, Object> pending;

    RowIterator(Deque<Quarter> tasks) {
      this.tasks = tasks;
    }

    @Override public boolean hasNext() {
      try {
        while (pending == null) {
          if (reader == null) {
            if (tasks.isEmpty()) {
              return false;
            }
            open(tasks.removeFirst());
          }
          List<String> fields = readRecord(reader);
          if (fields == null) {
            close();
            continue;
          }
          lineNo++;
          pending = toRow(fields);
        }
        return true;
      } catch (IOException e) {
        close();
        throw new UncheckedIOException(e);
      }
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      Map<String, Object> row = pending;
      pending = null;
      return row;
    }

    private void open(Quarter q) throws IOException {
      current = q;
      file = StagingDirectory.newTempFile("house-sod-", ".csv");
      ZipDownloadUtils.downloadToFile(q.csvUrl, null, file);
      reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), charsetOf(file)));
      List<String> h = readRecord(reader);
      if (h == null) {
        throw new IOException(q.csvUrl + ": empty file");
      }
      header = trimHeader(h);
      rowSeq = 0;
      lineNo = 1;
      LOGGER.info("{}: reading {}q{} ({} columns) from {}", TABLE, q.year, q.quarter,
          header.size(), q.csvUrl);
    }

    private void close() {
      try {
        if (reader != null) {
          reader.close();
        }
        if (file != null) {
          Files.deleteIfExists(file.toPath());
        }
      } catch (IOException e) {
        LOGGER.warn("{}: could not remove {}: {}", TABLE, file, e.toString());
      }
      reader = null;
      file = null;
    }

    /** Returns the row for a DETAIL record, or null when the record is a subtotal. */
    private Map<String, Object> toRow(List<String> fields) throws IOException {
      List<String> f = fit(fields, header, current.csvUrl, lineNo);
      Map<String, String> byName = new HashMap<String, String>();
      for (int i = 0; i < header.size(); i++) {
        byName.put(header.get(i), f.get(i).trim());
      }
      if (!"DETAIL".equals(byName.get("SORT SEQUENCE"))) {
        return null;
      }
      return buildRow(current, ++rowSeq, byName, current.csvUrl, lineNo);
    }
  }

  /** Builds the row for one DETAIL record; every blank-able column is absent when blank. */
  static Map<String, Object> buildRow(Quarter q, int rowSeq, Map<String, String> r, String url,
      long lineNo) throws IOException {
    String organization = required(r, "ORGANIZATION", url, lineNo);
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("quarter", Integer.valueOf(q.quarter));
    row.put("row_seq", Integer.valueOf(rowSeq));
    row.put("organization", organization);
    Matcher m = ORG_YEAR_PREFIX.matcher(organization);
    if (m.matches()) {
      row.put("organization_year", Integer.valueOf(m.group(1)));
      row.put("organization_name", m.group(2));
    } else {
      row.put("organization_name", organization);
    }
    put(row, "organization_code", r.get("ORGANIZATION CODE"));
    put(row, "fiscal_or_legislative_year", r.get("FISCAL YEAR OR LEGISLATIVE YEAR"));
    row.put("program", required(r, "PROGRAM", url, lineNo));
    put(row, "program_code", r.get("PROGRAM CODE"));
    row.put("expense_category", required(r, "SORT SUBTOTAL DESCRIPTION", url, lineNo));
    put(row, "budget_object_class", r.get("BUDGET OBJECT CLASS"));
    put(row, "budget_object_code", r.get("BUDGET OBJECT CODE"));
    putDate(row, "transaction_date", r.get("TRANSACTION DATE"), q.year, url, lineNo);
    put(row, "data_source", r.get("DATA SOURCE"));
    put(row, "document", r.get("DOCUMENT"));
    put(row, "vendor_name", r.get("VENDOR NAME"));
    put(row, "vendor_id", r.get("VENDOR ID"));
    putDate(row, "perform_start_date", r.get("PERFORM START DT"), q.year, url, lineNo);
    putDate(row, "perform_end_date", r.get("PERFORM END DT"), q.year, url, lineNo);
    put(row, "description", r.get("DESCRIPTION"));
    String amount = required(r, "AMOUNT", url, lineNo);
    try {
      row.put("amount", Double.valueOf(amount));
    } catch (NumberFormatException e) {
      throw new IOException(url + " line " + lineNo + ": AMOUNT '" + amount + "' is not a number");
    }
    return row;
  }

  private static String required(Map<String, String> r, String col, String url, long lineNo)
      throws IOException {
    String v = r.get(col);
    if (v == null || v.isEmpty()) {
      throw new IOException(url + " line " + lineNo + ": " + col + " is blank on a DETAIL row");
    }
    return v;
  }

  /** A blank cell is absent from the row, which the pipeline writes as null. */
  private static void put(Map<String, Object> row, String col, String value) {
    if (value != null && !value.isEmpty()) {
      row.put(col, value);
    }
  }

  /**
   * Adds a date column. The format must be d-MMM-yy or d-MMM-yyyy or the row throws. A parsed
   * date whose year is implausible for the statement (more than {@link #DATE_YEARS_RANGE} years
   * from it) is a typo in the source grid ("14-MAR-0026", "08-MAR-3019",
   * "22-AUG-1818" exist); the column is left null for that line and the value is logged.
   */
  private static void putDate(Map<String, Object> row, String col, String value, int year,
      String url, long lineNo) throws IOException {
    if (value == null || value.isEmpty()) {
      return;
    }
    LocalDate d;
    try {
      d = LocalDate.parse(value,
          value.length() >= 4 && Character.isDigit(value.charAt(value.length() - 1))
              && value.lastIndexOf('-') == value.length() - 5 ? SOURCE_DATE_4 : SOURCE_DATE_2);
    } catch (RuntimeException e) {
      throw new IOException(url + " line " + lineNo + ": " + col + " '" + value
          + "' is not d-MMM-yy or d-MMM-yyyy");
    }
    if (Math.abs(d.getYear() - year) > DATE_YEARS_RANGE) {
      LOGGER.warn("{}: {} line {}: {} '{}' is implausible for a {} statement; left null", TABLE,
          url, lineNo, col, value, year);
      return;
    }
    row.put(col, d.toString());
  }

  /** Header names, trimmed, with the blank padding columns some grids end with dropped. */
  static List<String> trimHeader(List<String> raw) {
    List<String> h = new ArrayList<String>();
    for (String s : raw) {
      h.add(s.trim());
    }
    while (!h.isEmpty() && h.get(h.size() - 1).isEmpty()) {
      h.remove(h.size() - 1);
    }
    return h;
  }

  /**
   * Fits a record to the header. Grids end every row with a stray comma, so one extra empty
   * trailing field is dropped; one extra non-empty field is a vendor name split on an unquoted
   * comma, so the vendor-name field and the one after it are joined. Anything else throws.
   */
  static List<String> fit(List<String> fields, List<String> header, String url, long lineNo)
      throws IOException {
    int n = header.size();
    List<String> f = new ArrayList<String>(fields);
    if (f.size() == n + 1 && f.get(n).trim().isEmpty()) {
      f.remove(n);
    } else if (f.size() == n + 1) {
      int v = header.indexOf("VENDOR NAME");
      if (v < 0) {
        throw new IOException(url + " line " + lineNo + ": " + f.size() + " fields for "
            + n + " columns and no VENDOR NAME column to rejoin");
      }
      f.set(v, f.get(v) + "," + f.get(v + 1));
      f.remove(v + 1);
    } else if (f.size() < n && isBlank(f)) {
      while (f.size() < n) {
        f.add("");
      }
    }
    if (f.size() != n) {
      throw new IOException(url + " line " + lineNo + ": " + f.size() + " fields for "
          + n + " columns");
    }
    return f;
  }

  private static boolean isBlank(List<String> fields) {
    for (String s : fields) {
      if (!s.trim().isEmpty()) {
        return false;
      }
    }
    return true;
  }

  /** UTF-8 when the whole file is valid UTF-8, else Windows-1252 (older grids). */
  static Charset charsetOf(File f) throws IOException {
    try (Reader r = new InputStreamReader(new FileInputStream(f),
        StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT))) {
      char[] buf = new char[1 << 16];
      while (r.read(buf) >= 0) {
        // decoding is the check
      }
      return StandardCharsets.UTF_8;
    } catch (CharacterCodingException e) {
      return Charset.forName("windows-1252");
    }
  }

  /**
   * Reads one CSV record (RFC 4180: quoted fields, doubled quotes, embedded newlines); null at
   * end of input. A record holding only an empty line comes back as one empty field.
   */
  static List<String> readRecord(BufferedReader in) throws IOException {
    List<String> fields = new ArrayList<String>();
    StringBuilder cur = new StringBuilder();
    boolean quoted = false;
    boolean any = false;
    int c;
    while ((c = in.read()) >= 0) {
      any = true;
      if (quoted) {
        if (c == '"') {
          in.mark(1);
          int next = in.read();
          if (next == '"') {
            cur.append('"');
          } else {
            quoted = false;
            if (next >= 0) {
              in.reset();
            }
          }
        } else {
          cur.append((char) c);
        }
      } else if (c == '"' && cur.length() == 0) {
        quoted = true;
      } else if (c == ',') {
        fields.add(cur.toString());
        cur.setLength(0);
      } else if (c == '\n') {
        break;
      } else if (c != '\r') {
        cur.append((char) c);
      }
    }
    if (!any) {
      return null;
    }
    fields.add(cur.toString());
    return fields;
  }
}
