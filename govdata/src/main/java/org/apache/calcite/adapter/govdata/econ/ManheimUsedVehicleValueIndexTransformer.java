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

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.govdata.energy.EiaBulkXlsxTransformer;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transforms Cox Automotive's Manheim Used Vehicle Value Index workbook into one JSON row
 * per month (January 1997 onward).
 *
 * <p>Cox publishes the full monthly history as a single XLSX attached to each month's
 * "Manheim Used Vehicle Value Index: &lt;Month&gt; &lt;Year&gt; Trends" insight page. The
 * upload path of that file embeds the publication month and the file name embeds the
 * reference month, so neither is predictable from the previous one. The transformer starts
 * at the current month's page and walks back one month at a time until a page that links
 * the workbook is found (the page for a month appears on the fifth business day of the
 * following month, so the newest reachable page is normally the previous month's).
 */
public class ManheimUsedVehicleValueIndexTransformer extends EiaBulkXlsxTransformer {

  private static final String PAGE_URL =
      "https://www.coxautoinc.com/insights/manheim-used-vehicle-value-index-%s-%d-trends/";
  private static final Pattern XLSX_LINK = Pattern.compile(
      "href=\"(https://www\\.coxautoinc\\.com/wp-content/uploads/[0-9/]+"
          + "[A-Za-z]{3}-\\d{4}-Manheim-Used-Vehicle-Value-Index\\.xlsx)\"");
  private static final String USER_AGENT = "calcite-govdata";
  /** Months to walk back from today before giving up; the newest page is at most 2 old. */
  private static final int MAX_MONTHS_BACK = 6;

  @Override
  public String transform(String response, RequestContext context) {
    try {
      String workbookUrl = findLatestWorkbookUrl(LocalDate.now());
      HttpURLConnection conn = open(workbookUrl);
      int status = conn.getResponseCode();
      if (status != 200) {
        throw new IOException("HTTP " + status + " from " + workbookUrl);
      }
      try (InputStream is = conn.getInputStream();
           XSSFWorkbook workbook = new XSSFWorkbook(is)) {
        return parseWorkbook(workbook, context);
      }
    } catch (Exception e) {
      throw new RuntimeException("Manheim Used Vehicle Value Index: failed to load workbook", e);
    }
  }

  private String findLatestWorkbookUrl(LocalDate today) throws IOException {
    LocalDate month = today.withDayOfMonth(1);
    for (int i = 0; i < MAX_MONTHS_BACK; i++) {
      String name = month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH).toLowerCase(
          Locale.ENGLISH);
      String pageUrl = String.format(Locale.ENGLISH, PAGE_URL, name, month.getYear());
      HttpURLConnection conn = open(pageUrl);
      int status = conn.getResponseCode();
      if (status == 404) {
        conn.disconnect();
        month = month.minusMonths(1);
        continue;
      }
      if (status != 200) {
        throw new IOException("HTTP " + status + " from " + pageUrl);
      }
      try (BufferedReader reader = new BufferedReader(
          new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
        String line;
        while ((line = reader.readLine()) != null) {
          Matcher m = XLSX_LINK.matcher(line);
          if (m.find()) {
            LOGGER.info("Manheim Used Vehicle Value Index: workbook {} (from {})", m.group(1),
                pageUrl);
            return m.group(1);
          }
        }
      }
      throw new IOException("No Manheim workbook link on " + pageUrl);
    }
    throw new IOException("No Manheim index insight page found in the last " + MAX_MONTHS_BACK
        + " months before " + today);
  }

  private HttpURLConnection open(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", USER_AGENT);
    return conn;
  }

  /**
   * Reads the "DATA" sheet: column A is the month-end date, B the index (Jan 1997 = 100), C the
   * seasonally adjusted average price, D the seasonal factor, E the non-adjusted price, and F-J
   * the month-over-month and year-over-year changes (fractions, e.g. 0.0033 = 0.33%).
   */
  @Override
  protected String parseWorkbook(XSSFWorkbook workbook, RequestContext context) {
    Sheet sheet = workbook.getSheet("DATA");
    if (sheet == null) {
      throw new IllegalStateException("Manheim workbook has no DATA sheet");
    }
    ArrayNode result = MAPPER.createArrayNode();
    for (int r = 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      Cell dateCell = row.getCell(0);
      if (dateCell == null || !DateUtil.isCellDateFormatted(dateCell)) {
        continue;
      }
      LocalDate date = dateCell.getLocalDateTimeCellValue().toLocalDate();
      ObjectNode out = MAPPER.createObjectNode();
      out.put("observation_date", date.toString());
      out.put("year", date.getYear());
      put(out, "index_value", row.getCell(1));
      put(out, "sa_price_usd", row.getCell(2));
      put(out, "seasonal_factor", row.getCell(3));
      put(out, "nsa_price_usd", row.getCell(4));
      put(out, "sa_price_mom", row.getCell(5));
      put(out, "index_mom", row.getCell(6));
      put(out, "index_yoy", row.getCell(7));
      put(out, "nsa_price_mom", row.getCell(8));
      put(out, "nsa_price_yoy", row.getCell(9));
      result.add(out);
    }
    LOGGER.debug("Manheim Used Vehicle Value Index: parsed {} monthly rows", result.size());
    return result.toString();
  }

  private void put(ObjectNode out, String field, Cell cell) {
    Double v = cell == null ? null : cellDouble(cell);
    if (v == null) {
      out.putNull(field);
    } else {
      out.put(field, v.doubleValue());
    }
  }
}
