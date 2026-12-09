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
// storage-provider-guard:ignore-file - audited: only a local staging temp file for the downloaded workbook.
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.util.XMLHelper;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.model.StylesTable;
import org.apache.poi.xssf.usermodel.XSSFComment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Census Bureau Business Trends and Outlook Survey (BTOS) estimates, from the published
 * National / State / Sector workbooks.
 *
 * <p>Each workbook carries a wide "Response Estimates" sheet (one row per geography x question x
 * answer, one column per biweekly collection period) and a same-shaped "Response Standard Errors"
 * sheet. This reads both, joins them cell by cell, and emits one long-format row per published
 * estimate. A cell the source prints as {@code .} was not collected that period and a cell it
 * prints as {@code S} was suppressed for disclosure avoidance; neither has a value, so neither
 * yields a row. Any other non-numeric content is a layout change and fails the run.
 */
public class BtosEstimatesTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(BtosEstimatesTransformer.class);

  static final String ESTIMATES_SHEET = "Response Estimates";
  static final String ERRORS_SHEET = "Response Standard Errors";
  static final String DATES_SHEET = "Collection and Reference Dates";

  private static final String NOT_COLLECTED = ".";
  private static final String SUPPRESSED = "S";

  private static final HttpClient CLIENT = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(30))
      .build();

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String level = context.getDimensionValues().get("geography_level");
    if (level == null) {
      throw new IllegalStateException("BTOS: geography_level dimension is required");
    }
    String url = context.getUrl();
    Path workbook = StagingDirectory.newTempFile("btos-" + level + "-", ".xlsx").toPath();
    try {
      download(url, workbook);
      List<Map<String, Object>> rows = parse(workbook.toFile(), level.toLowerCase());
      LOGGER.info("BTOS {}: {} estimate rows from {}", level, rows.size(), url);
      return rows.iterator();
    } finally {
      Files.deleteIfExists(workbook);
    }
  }

  private static void download(String url, Path target) throws IOException {
    HttpRequest request = HttpRequest.newBuilder()
        .uri(URI.create(url))
        .timeout(Duration.ofMinutes(5))
        .header("User-Agent", "GovData/1.0")
        .GET()
        .build();
    HttpResponse<InputStream> response;
    try {
      response = CLIENT.send(request, HttpResponse.BodyHandlers.ofInputStream());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("Interrupted fetching BTOS workbook: " + url, e);
    }
    try (InputStream body = response.body()) {
      if (response.statusCode() != 200) {
        throw new IOException("BTOS workbook download HTTP " + response.statusCode() + ": " + url);
      }
      Files.copy(body, target, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  static List<Map<String, Object>> parse(File file, String level) throws IOException {
    // Sheet XML compresses far below POI's default zip-bomb inflate ratio; the source is a
    // trusted federal publication.
    ZipSecureFile.setMinInflateRatio(0.0);
    Map<String, List<List<String>>> sheets = new HashMap<>();
    try (OPCPackage pkg = OPCPackage.open(file, PackageAccess.READ)) {
      XSSFReader reader = new XSSFReader(pkg);
      ReadOnlySharedStringsTable strings = new ReadOnlySharedStringsTable(pkg);
      StylesTable styles = reader.getStylesTable();
      XSSFReader.SheetIterator it = (XSSFReader.SheetIterator) reader.getSheetsData();
      while (it.hasNext()) {
        try (InputStream in = it.next()) {
          String name = it.getSheetName();
          if (!ESTIMATES_SHEET.equals(name) && !ERRORS_SHEET.equals(name)
              && !DATES_SHEET.equals(name)) {
            continue;
          }
          final List<List<String>> rows = new ArrayList<>();
          XMLReader parser = XMLHelper.newXMLReader();
          parser.setContentHandler(new XSSFSheetXMLHandler(styles, null, strings,
              new Collector(rows), new DataFormatter(), false));
          parser.parse(new InputSource(in));
          sheets.put(name, rows);
        }
      }
    } catch (IOException e) {
      throw e;
    } catch (Exception e) {
      throw new IOException("BTOS: failed to read xlsx " + file, e);
    }
    for (String required : new String[] {ESTIMATES_SHEET, ERRORS_SHEET, DATES_SHEET}) {
      if (!sheets.containsKey(required)) {
        throw new IOException("BTOS: sheet '" + required + "' missing from " + file);
      }
    }
    return join(level, sheets.get(ESTIMATES_SHEET), sheets.get(ERRORS_SHEET),
        sheets.get(DATES_SHEET));
  }

  static List<Map<String, Object>> join(String level, List<List<String>> estimates,
      List<List<String>> errors, List<List<String>> dates) {
    Header eh = Header.find(estimates, ESTIMATES_SHEET);
    Header sh = Header.find(errors, ERRORS_SHEET);
    if (eh.firstPeriodCol != sh.firstPeriodCol || !eh.periods.equals(sh.periods)
        || estimates.size() != errors.size()) {
      throw new IllegalStateException("BTOS: estimates and standard-error sheets differ in shape");
    }
    Map<String, String[]> periodDates = periodDates(dates);
    List<Map<String, Object>> out = new ArrayList<>();
    for (int r = eh.row + 1; r < estimates.size(); r++) {
      List<String> e = estimates.get(r);
      List<String> s = errors.get(r);
      if (cell(e, eh.questionIdCol) == null) {
        continue;
      }
      for (int k = 0; k < eh.firstPeriodCol; k++) {
        if (!java.util.Objects.equals(cell(e, k), cell(s, k))) {
          throw new IllegalStateException("BTOS: estimate/standard-error rows misaligned at row "
              + (r + 1) + " col " + k);
        }
      }
      String geography = eh.questionIdCol == 0 ? "US" : cell(e, 0);
      for (int c = 0; c < eh.periods.size(); c++) {
        int col = eh.firstPeriodCol + c;
        String est = cell(e, col);
        if (est == null || NOT_COLLECTED.equals(est) || SUPPRESSED.equals(est)) {
          continue;
        }
        String period = eh.periods.get(c);
        String[] d = periodDates.get(period);
        if (d == null) {
          throw new IllegalStateException("BTOS: no collection dates for period " + period);
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("geography", geography);
        row.put("question_id", Integer.valueOf(cell(e, eh.questionIdCol)));
        row.put("question", cell(e, eh.questionIdCol + 1));
        row.put("answer_id", Integer.valueOf(cell(e, eh.questionIdCol + 2)));
        row.put("answer", cell(e, eh.questionIdCol + 3));
        row.put("period", period);
        row.put("collection_start", d[0]);
        row.put("collection_end", d[1]);
        row.put("reference_start", d[2]);
        row.put("reference_end", d[3]);
        row.put("estimate_pct", percent(est, r, col));
        String se = cell(s, col);
        row.put("standard_error_pct",
            se == null || NOT_COLLECTED.equals(se) || SUPPRESSED.equals(se)
                ? null : percent(se, r, col));
        out.add(row);
      }
    }
    return out;
  }

  private static Double percent(String text, int row, int col) {
    String t = text.trim();
    if (!t.endsWith("%")) {
      throw new IllegalStateException("BTOS: unexpected cell '" + text + "' at row " + (row + 1)
          + " col " + col);
    }
    return Double.valueOf(t.substring(0, t.length() - 1).trim());
  }

  /** Period (e.g. 202624) to {collection start, end, reference start, end} as ISO dates. */
  private static Map<String, String[]> periodDates(List<List<String>> dates) {
    Map<String, String[]> out = new HashMap<>();
    for (int r = 1; r < dates.size(); r++) {
      List<String> row = dates.get(r);
      String period = cell(row, 3);
      if (period == null) {
        continue;
      }
      out.put(period, new String[] {date(cell(row, 4)), date(cell(row, 5)), date(cell(row, 6)),
          date(cell(row, 7))});
    }
    if (out.isEmpty()) {
      throw new IllegalStateException("BTOS: no rows in '" + DATES_SHEET + "'");
    }
    return out;
  }

  private static final DateTimeFormatter[] DATE_FORMATS = {
      DateTimeFormatter.ofPattern("M/d/yy"), DateTimeFormatter.ofPattern("M/d/yyyy"),
      DateTimeFormatter.ISO_LOCAL_DATE};

  static String date(String text) {
    if (text == null) {
      throw new IllegalStateException("BTOS: missing date cell");
    }
    String t = text.trim();
    if (t.matches("\\d+")) {
      return LocalDate.of(1899, 12, 30).plusDays(Long.parseLong(t)).toString();
    }
    for (DateTimeFormatter f : DATE_FORMATS) {
      try {
        return LocalDate.parse(t, f).toString();
      } catch (java.time.format.DateTimeParseException ignored) {
        // try the next documented format; an unmatched value throws below
      }
    }
    throw new IllegalStateException("BTOS: unrecognised date '" + text + "'");
  }

  private static String cell(List<String> row, int col) {
    if (col >= row.size()) {
      return null;
    }
    String v = row.get(col);
    return v == null || v.trim().isEmpty() ? null : v.trim();
  }

  /** Locates the header row ("Question ID") and the period columns that follow "Answer". */
  private static final class Header {
    final int row;
    final int questionIdCol;
    final int firstPeriodCol;
    final List<String> periods = new ArrayList<>();

    private Header(int row, int questionIdCol, List<String> cells) {
      this.row = row;
      this.questionIdCol = questionIdCol;
      this.firstPeriodCol = questionIdCol + 4;
      for (int c = firstPeriodCol; c < cells.size(); c++) {
        String p = cell(cells, c);
        if (p == null) {
          continue;
        }
        if (!p.matches("\\d{6}")) {
          throw new IllegalStateException("BTOS: unexpected period header '" + p + "'");
        }
        periods.add(p);
      }
    }

    static Header find(List<List<String>> rows, String sheet) {
      for (int r = 0; r < Math.min(rows.size(), 10); r++) {
        List<String> cells = rows.get(r);
        for (int c = 0; c < Math.min(cells.size(), 3); c++) {
          if ("Question ID".equals(cell(cells, c))) {
            return new Header(r, c, cells);
          }
        }
      }
      throw new IllegalStateException("BTOS: no 'Question ID' header row in '" + sheet + "'");
    }
  }

  private static final class Collector implements XSSFSheetXMLHandler.SheetContentsHandler {
    private final List<List<String>> rows;
    private List<String> current;

    Collector(List<List<String>> rows) {
      this.rows = rows;
    }

    @Override public void startRow(int rowNum) {
      current = new ArrayList<>();
    }

    @Override public void endRow(int rowNum) {
      rows.add(current);
    }

    @Override public void cell(String cellReference, String formattedValue,
        XSSFComment comment) {
      int col = new CellReference(cellReference).getCol();
      while (current.size() <= col) {
        current.add(null);
      }
      current.set(col, formattedValue);
    }
  }
}
