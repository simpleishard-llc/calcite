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
package org.apache.calcite.adapter.govdata.lands;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.govdata.energy.EiaBulkXlsxTransformer;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transforms BLM's per-fiscal-year "Table 15 Oil and Gas Lease Sales" workbooks into
 * {@code lands.blm_oil_gas_lease_sales} rows, one row per competitive lease sale.
 *
 * <p>BLM publishes each fiscal year as its own workbook at a URL whose release-month path
 * and file name change from year to year, so the configured source URL is the statistics
 * landing page. This transformer reads the landing page, collects every link to a Table 15
 * workbook, downloads each one and parses it. A new fiscal year is picked up when BLM links
 * it, with no URL edit. If the landing page yields no Table 15 link, or a workbook does not
 * have the expected layout, the run fails.
 */
public class BlmLeaseSalesTransformer extends EiaBulkXlsxTransformer {

  private static final Pattern TABLE15_HREF =
      Pattern.compile("href=\"([^\"]*)\"", Pattern.CASE_INSENSITIVE);
  private static final Pattern TABLE15_NAME =
      Pattern.compile("table[-_ ]?15(?!\\d).*\\.xlsx$", Pattern.CASE_INSENSITIVE);
  private static final Pattern TITLE_FY = Pattern.compile("Fiscal Year\\s+(\\d{4})");
  // "6/29-30/2022", "6/25-6/26/2019", "2/25-3/1/2019", "12/10-11/2019"
  private static final Pattern DATE_RANGE =
      Pattern.compile("^(\\d{1,2})/(\\d{1,2})(?:/\\d{4})?\\s*-\\s*(?:(\\d{1,2})/)?(\\d{1,2})/(\\d{4})$");
  private static final Pattern DATE_SINGLE =
      Pattern.compile("^(\\d{1,2})/(\\d{1,2})/(\\d{4})$");
  private static final String HEADER_FIRST_CELL = "BLM State Office";

  @Override
  public String transform(String response, RequestContext context) {
    String landingUrl = context.getUrl();
    try {
      String html = new String(downloadBytes(landingUrl), StandardCharsets.UTF_8);
      Set<String> workbookUrls = findTable15Urls(html, landingUrl);
      if (workbookUrls.isEmpty()) {
        throw new IllegalStateException("no Table 15 lease-sale workbook link on " + landingUrl);
      }
      ZipSecureFile.setMinInflateRatio(0.0);
      ArrayNode result = MAPPER.createArrayNode();
      for (String url : workbookUrls) {
        parseWorkbookUrl(url, result);
      }
      LOGGER.debug("BLM lease sales: emitted {} sale rows from {} workbooks",
          result.size(), workbookUrls.size());
      return result.toString();
    } catch (Exception e) {
      throw new RuntimeException("Failed to build BLM lease sales from " + landingUrl, e);
    }
  }

  static Set<String> findTable15Urls(String html, String landingUrl) throws Exception {
    Set<String> urls = new LinkedHashSet<String>();
    URI base = URI.create(landingUrl);
    Matcher m = TABLE15_HREF.matcher(html);
    while (m.find()) {
      String href = m.group(1);
      String decoded = URLDecoder.decode(href.replace("+", "%2B"), "UTF-8");
      String fileName = decoded.substring(decoded.lastIndexOf('/') + 1);
      if (TABLE15_NAME.matcher(fileName).find()) {
        urls.add(base.resolve(href).toString());
      }
    }
    return urls;
  }

  private void parseWorkbookUrl(String url, ArrayNode out) throws Exception {
    XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(downloadBytes(url)));
    try {
      // The data is on the first sheet in every release (FY2018-FY2019 add an empty Sheet1).
      parseSheet(workbook.getSheetAt(0), url, out);
    } finally {
      workbook.close();
    }
  }

  private void parseSheet(Sheet sheet, String url, ArrayNode out) {
    Row title = sheet.getRow(0);
    Matcher fy = TITLE_FY.matcher(title == null ? "" : String.valueOf(cellString(title.getCell(0))));
    if (!fy.find()) {
      throw new IllegalStateException("no 'Fiscal Year NNNN' title in " + url);
    }
    int fiscalYear = Integer.parseInt(fy.group(1));
    int headerRow = -1;
    for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 10); r++) {
      Row row = sheet.getRow(r);
      String first = row == null ? null : cellString(row.getCell(0));
      if (first != null && first.trim().equals(HEADER_FIRST_CELL)) {
        headerRow = r;
        break;
      }
    }
    if (headerRow < 0) {
      throw new IllegalStateException("no '" + HEADER_FIRST_CELL + "' header row in " + url);
    }
    int rows = 0;
    for (int r = headerRow + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      String office = cellString(row.getCell(0));
      if (office == null || office.trim().isEmpty()) {
        continue;
      }
      office = office.trim();
      Cell dateCell = row.getCell(1);
      if (dateCell == null || dateCell.getCellType() == CellType.BLANK) {
        // The "FY 2024" total row and the footnotes below it have no date.
        continue;
      }
      LocalDate[] dates = parseSaleDates(dateCell, fiscalYear, url);
      ObjectNode node = MAPPER.createObjectNode();
      node.put("fiscal_year", fiscalYear);
      node.put("state_office", office);
      node.put("sale_date", dates[0].toString());
      node.put("sale_end_date", dates[1].toString());
      putNumber(node, "total_receipts", row.getCell(2), url, r);
      putNumber(node, "parcels_offered", row.getCell(3), url, r);
      putNumber(node, "acres_offered", row.getCell(4), url, r);
      putNumber(node, "parcels_sold", row.getCell(5), url, r);
      putNumber(node, "acres_sold", row.getCell(6), url, r);
      out.add(node);
      rows++;
    }
    if (rows == 0) {
      throw new IllegalStateException("no sale rows in " + url);
    }
  }

  private void putNumber(ObjectNode node, String name, Cell cell, String url, int rowIdx) {
    Double v = cellDouble(cell);
    if (v == null) {
      throw new IllegalStateException(
          "non-numeric '" + name + "' at row " + (rowIdx + 1) + " in " + url);
    }
    node.put(name, v);
  }

  /** Returns {start, end}; end equals start for a one-day sale. */
  private LocalDate[] parseSaleDates(Cell cell, int fiscalYear, String url) {
    if (cell.getCellType() == CellType.NUMERIC) {
      LocalDate d = DateUtil.getJavaDate(cell.getNumericCellValue()).toInstant()
          .atZone(java.time.ZoneOffset.UTC).toLocalDate();
      return new LocalDate[] {d, d};
    }
    String s = String.valueOf(cellString(cell)).trim();
    Matcher range = DATE_RANGE.matcher(s);
    if (range.matches()) {
      int startMonth = Integer.parseInt(range.group(1));
      int startDay = Integer.parseInt(range.group(2));
      int endMonth = range.group(3) == null ? startMonth : Integer.parseInt(range.group(3));
      int endDay = Integer.parseInt(range.group(4));
      int year = Integer.parseInt(range.group(5));
      // A range written as 12/10-11/2019 carries the year of its end date. Sales that start in
      // one calendar year and end in the next do not occur within a single BLM sale window.
      return new LocalDate[] {LocalDate.of(year, startMonth, startDay),
          LocalDate.of(year, endMonth, endDay)};
    }
    Matcher single = DATE_SINGLE.matcher(s);
    if (single.matches()) {
      LocalDate d = LocalDate.of(Integer.parseInt(single.group(3)),
          Integer.parseInt(single.group(1)), Integer.parseInt(single.group(2)));
      return new LocalDate[] {d, d};
    }
    throw new IllegalStateException(
        "unrecognised sale date '" + s + "' in FY" + fiscalYear + " workbook " + url);
  }

  @Override
  protected String parseWorkbook(XSSFWorkbook workbook, RequestContext context) {
    // Not used: transform() is overridden to walk the per-year workbooks linked from the landing page.
    return "[]";
  }
}
