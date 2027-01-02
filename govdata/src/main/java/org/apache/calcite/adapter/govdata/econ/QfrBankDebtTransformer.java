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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses the Census Quarterly Financial Report (QFR) quarterly workbooks for one calendar year
 * into one row per (quarter, balance-sheet table, asset-size block, line) for the debt lines:
 * short-term, current-portion and long-term loans from banks and from other lenders, plus total
 * assets, total liabilities and stockholders' equity.
 *
 * <p>The index page ({@code econ/qfr/hist_financial.html}) links one workbook per quarter
 * ({@code qfr24q3f.xlsx}; the extension is {@code .xls} before 2023). Each workbook has a
 * balance sheet sheet ("Table N.1 -- Balance Sheet") per industry group, with side-by-side
 * blocks per asset-size class, each block holding the latest five quarters. Only the last
 * column of each block (the workbook's own reporting quarter) is read, so each quarter has one
 * row set as first published.
 *
 * <p>Workbooks published before the layout with an {@code industry|asset size} block header
 * (the 2006 files) fail the run rather than yielding partial rows.
 */
public class QfrBankDebtTransformer implements ResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(QfrBankDebtTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String BASE = "https://www2.census.gov/econ/qfr/xls/";
  private static final Pattern WORKBOOK_LINK =
      Pattern.compile("href=\"https://www2\\.census\\.gov/econ/qfr/xls/(qfr(\\d{2})q([1-4])f\\.xlsx?)\"");
  private static final Pattern SHEET_NAME = Pattern.compile("^T(\\d{2})_1-(\\d{4})Q([1-4])$");
  private static final Pattern QUARTER_LABEL = Pattern.compile("([1-4])Q\\D*(\\d{4})");
  private static final Pattern TABLE_ID = Pattern.compile("^Table\\s+(\\d+\\.1)\\s+--\\s+Balance Sheet");
  private static final Pattern NAICS_SCOPE = Pattern.compile("NAICS\\s+([^,]*),");
  private static final Pattern CODE = Pattern.compile("\\b(\\d{3,4})\\b");
  private static final Pattern SUPPRESSED = Pattern.compile("^\\([A-Z]\\)$");
  private static final int MAX_HEADER_SCAN_ROWS = 12;

  @Override public String transform(String response, RequestContext context) {
    Map<String, String> dims = context.getDimensionValues();
    String year = dims == null ? null : dims.get("year");
    if (year == null || !year.matches("\\d{4}")) {
      throw new IllegalStateException("qfr_bank_debt: year dimension missing or not a year");
    }
    Map<Integer, String> files = linkedWorkbooks(response).get(Integer.valueOf(year));
    if (files == null) {
      throw new IllegalStateException("qfr_bank_debt: no QFR workbook links for " + year
          + " on the QFR financial report index");
    }
    ArrayNode out = MAPPER.createArrayNode();
    for (Map.Entry<Integer, String> f : files.entrySet()) {
      String url = BASE + f.getValue();
      int before = out.size();
      try (InputStream in = open(url); Workbook wb = WorkbookFactory.create(in)) {
        parseWorkbook(wb, Integer.parseInt(year), f.getKey(), url, out);
      } catch (IOException e) {
        throw new RuntimeException("qfr_bank_debt: cannot read " + url, e);
      }
      LOGGER.info("qfr_bank_debt: {} -> {} rows", url, out.size() - before);
    }
    return out.toString();
  }

  /** The workbooks the index page links: year to quarter to file name. */
  static TreeMap<Integer, Map<Integer, String>> linkedWorkbooks(String index) {
    TreeMap<Integer, Map<Integer, String>> years = new TreeMap<>();
    Matcher m = WORKBOOK_LINK.matcher(index);
    while (m.find()) {
      years.computeIfAbsent(2000 + Integer.parseInt(m.group(2)), y -> new TreeMap<>())
          .put(Integer.parseInt(m.group(3)), m.group(1));
    }
    return years;
  }

  static void parseWorkbook(Workbook wb, int year, int quarter, String where, ArrayNode out) {
    int sheets = 0;
    int rows = 0;
    for (int i = 0; i < wb.getNumberOfSheets(); i++) {
      Matcher sn = SHEET_NAME.matcher(wb.getSheetName(i));
      if (!sn.matches()) {
        continue;
      }
      if (Integer.parseInt(sn.group(2)) != year || Integer.parseInt(sn.group(3)) != quarter) {
        throw new IllegalStateException("qfr_bank_debt: sheet " + wb.getSheetName(i) + " in "
            + where + " does not match the expected quarter " + year + "Q" + quarter);
      }
      rows += parseSheet(wb.getSheetAt(i), year, quarter, where, out);
      sheets++;
    }
    if (sheets == 0) {
      throw new IllegalStateException("qfr_bank_debt: no balance sheet sheets in " + where);
    }
    if (rows == 0) {
      throw new IllegalStateException("qfr_bank_debt: no debt lines found in " + where);
    }
  }

  static int parseSheet(Sheet sheet, int year, int quarter, String where, ArrayNode out) {
    DataFormatter fmt = new DataFormatter();
    String where2 = where + " " + sheet.getSheetName();
    int itemRow = -1;
    for (int r = 0; r <= Math.min(sheet.getLastRowNum(), MAX_HEADER_SCAN_ROWS); r++) {
      Row row = sheet.getRow(r);
      if (row != null && text(fmt, row.getCell(0)).equals("Item")) {
        itemRow = r;
        break;
      }
    }
    Row title = sheet.getRow(1);
    Matcher tid = title == null ? null : TABLE_ID.matcher(text(fmt, title.getCell(0)));
    if (itemRow < 1 || tid == null || !tid.find()) {
      throw new IllegalStateException("qfr_bank_debt: layout changed (no Item header or "
          + "'Table N.1 -- Balance Sheet' title) in " + where2);
    }
    String titleText = text(fmt, title.getCell(0)).replaceAll("\\s+", " ");
    Matcher scope = NAICS_SCOPE.matcher(titleText);
    String naicsCodes = null;
    if (scope.find()) {
      List<String> codes = new ArrayList<>();
      Matcher cm = CODE.matcher(scope.group(1));
      while (cm.find()) {
        codes.add(cm.group(1));
      }
      if (!codes.isEmpty()) {
        naicsCodes = String.join(",", codes);
      }
    }

    // Block layout: the row above "Item" names each block ("Industry\nAsset size") at its first
    // column; the Item row carries one quarter label per column.
    Row blockRow = sheet.getRow(itemRow - 1);
    Row itemHeader = sheet.getRow(itemRow);
    List<Integer> starts = new ArrayList<>();
    for (Cell c : blockRow) {
      if (c.getColumnIndex() > 0 && !text(fmt, c).isEmpty()) {
        starts.add(c.getColumnIndex());
      }
    }
    if (starts.isEmpty()) {
      throw new IllegalStateException("qfr_bank_debt: no block headers in " + where2);
    }
    int lastCol = itemHeader.getLastCellNum() - 1;
    int n = starts.size();
    String[] industry = new String[n];
    String[] assetSize = new String[n];
    int[] valueCol = new int[n];
    for (int b = 0; b < n; b++) {
      String[] parts = text(fmt, blockRow.getCell(starts.get(b))).split("\\s*\\n\\s*");
      if (parts.length != 2) {
        throw new IllegalStateException("qfr_bank_debt: block header '" + parts[0]
            + "' is not 'industry / asset size' in " + where2 + " — layout not supported");
      }
      industry[b] = parts[0].trim();
      assetSize[b] = parts[1].trim();
      valueCol[b] = (b + 1 < n ? starts.get(b + 1) : lastCol + 1) - 1;
      Matcher q = QUARTER_LABEL.matcher(text(fmt, itemHeader.getCell(valueCol[b])));
      if (!q.find() || Integer.parseInt(q.group(1)) != quarter
          || Integer.parseInt(q.group(2)) != year) {
        throw new IllegalStateException("qfr_bank_debt: last column of block '" + industry[b]
            + " / " + assetSize[b] + "' is '" + text(fmt, itemHeader.getCell(valueCol[b]))
            + "', expected " + quarter + "Q " + year + " in " + where2);
      }
    }

    String quarterEnd = LocalDate.of(year, quarter * 3, 1).plusMonths(1).minusDays(1).toString();
    String section = null;
    int emitted = 0;
    for (int r = itemRow + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      String label = text(fmt, row.getCell(0)).replaceAll("[….]{3,}", "").trim();
      String lower = label.toLowerCase(Locale.ROOT);
      if (lower.startsWith("selected balance sheet ratios")) {
        // Below this row the sheet repeats "Total liabilities" and "Stockholders' equity" as
        // percent-of-assets ratios; they are not dollar amounts.
        break;
      }
      if (lower.startsWith("short-term debt")) {
        section = "short_term";
      } else if (lower.startsWith("current portion of long-term")
          || lower.startsWith("installments, due in 1 year")) {
        section = "current_portion";
      } else if (lower.startsWith("long-term debt")) {
        section = "long_term";
      } else if (lower.startsWith("all other noncurrent liabilities")) {
        section = null;
      }
      String line = lineItem(lower, section);
      if (line == null) {
        continue;
      }
      for (int b = 0; b < n; b++) {
        Cell c = row.getCell(valueCol[b]);
        if (text(fmt, c).isEmpty()) {
          // Census leaves a block blank when the industry/size class has no estimate that
          // quarter (classes added after the first workbooks); there is no value to record.
          continue;
        }
        ObjectNode node = MAPPER.createObjectNode();
        node.put("quarter_end", quarterEnd);
        node.put("year", year);
        node.put("quarter", quarter);
        node.put("table_id", tid.group(1));
        node.put("industry", industry[b]);
        if (naicsCodes == null) {
          node.putNull("naics_codes");
        } else {
          node.put("naics_codes", naicsCodes);
        }
        node.put("asset_size", assetSize[b]);
        node.put("line_item", line);
        if (isSuppressed(fmt, c)) {
          node.putNull("value_million_usd");
        } else {
          Long v = number(c);
          if (v == null) {
            throw new IllegalStateException("qfr_bank_debt: non-numeric value '" + text(fmt, c)
                + "' on row " + (r + 1) + " ('" + label + "') in " + where2);
          }
          node.put("value_million_usd", v);
        }
        out.add(node);
        emitted++;
      }
    }
    return emitted;
  }

  private static String lineItem(String lower, String section) {
    if (lower.startsWith("total assets")) {
      return "total_assets";
    }
    if (lower.startsWith("total liabilities") && !lower.contains("stockholders")) {
      return "total_liabilities";
    }
    if (lower.startsWith("stockholders' equity")) {
      return "stockholders_equity";
    }
    boolean bank = lower.startsWith("a.") && lower.contains("loans from banks");
    boolean other = lower.startsWith("b.") && lower.contains("other") && lower.contains("loans");
    if ((bank || other) && section != null) {
      return section + (bank ? "_bank_loans" : "_other_loans");
    }
    return null;
  }

  private static boolean isSuppressed(DataFormatter fmt, Cell cell) {
    return cell != null && cell.getCellType() == CellType.STRING
        && SUPPRESSED.matcher(text(fmt, cell)).matches();
  }

  private static String text(DataFormatter fmt, Cell cell) {
    return cell == null ? "" : fmt.formatCellValue(cell).trim();
  }

  private static Long number(Cell cell) {
    return cell != null && cell.getCellType() == CellType.NUMERIC
        ? Long.valueOf(Math.round(cell.getNumericCellValue())) : null;
  }

  private static InputStream open(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    String type = conn.getContentType();
    if (status != 200 || type == null || type.toLowerCase(Locale.ROOT).startsWith("text/html")) {
      conn.disconnect();
      throw new IOException("HTTP " + status + " (" + type + ") from " + url);
    }
    return conn.getInputStream();
  }
}
