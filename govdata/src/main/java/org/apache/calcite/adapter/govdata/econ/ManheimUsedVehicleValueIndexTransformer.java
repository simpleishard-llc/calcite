/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.govdata.energy.EiaBulkXlsxTransformer;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cox Automotive Manheim Used Vehicle Value Index (wholesale used-vehicle prices), monthly
 * since January 1997.
 *
 * <p>Cox publishes the full-history workbook as an attachment on each month's release page
 * ({@code /insights/manheim-used-vehicle-value-index-<month>-<year>-trends/}). The workbook URL
 * embeds the upload month, so it is discovered from the market-insights listing page (the
 * source URL, whose body is passed in as {@code response}) every run: newest non-"mid-month"
 * release page, then its {@code ...-Manheim-Used-Vehicle-Value-Index.xlsx} link. A listing or
 * release page with no match fails the run rather than falling back to a remembered URL.
 */
public class ManheimUsedVehicleValueIndexTransformer extends EiaBulkXlsxTransformer {

  private static final String USER_AGENT = "Mozilla/5.0 (compatible; calcite-govdata)";
  private static final String SITE = "https://www.coxautoinc.com";

  private static final Pattern RELEASE_LINK = Pattern.compile(
      "href=\"((?:https://www\\.coxautoinc\\.com)?/insights/"
          + "manheim-used-vehicle-value-index-([a-z]+)-(\\d{4})-trends/)\"");
  private static final Pattern WORKBOOK_LINK = Pattern.compile(
      "https://[^\"'\\s]*?Manheim-Used-Vehicle-Value-Index\\.xlsx");
  private static final String[] MONTHS = {
      "january", "february", "march", "april", "may", "june", "july", "august",
      "september", "october", "november", "december"};

  private static final String MAIN_SHEET = "DATA";
  private static final String EV_SHEET = "EV and Non-EV Index";

  /** Header text to output column name on the main sheet. Every header must be present. */
  private static final Map<String, String> MAIN_HEADERS = new LinkedHashMap<String, String>();

  /** Header text to output column name on the EV sheet, joined to the main sheet by date. */
  private static final Map<String, String> EV_HEADERS = new LinkedHashMap<String, String>();

  static {
    MAIN_HEADERS.put("Index (1/97 = 100)", "index_value");
    MAIN_HEADERS.put("Manheim Index $ amount SA", "price_sa");
    MAIN_HEADERS.put("Seasonal adjustment factor", "seasonal_factor");
    MAIN_HEADERS.put("Manheim Index $ amount NSA", "price_nsa");
    MAIN_HEADERS.put("SA Price % MoM", "price_sa_mom");
    MAIN_HEADERS.put("Index % MoM", "index_mom");
    MAIN_HEADERS.put("Index % YoY", "index_yoy");
    MAIN_HEADERS.put("NSA Price % MoM", "price_nsa_mom");
    MAIN_HEADERS.put("NSA Price % YoY", "price_nsa_yoy");
    EV_HEADERS.put("SA EV", "price_sa_ev");
    EV_HEADERS.put("SA Non-EV", "price_sa_non_ev");
    EV_HEADERS.put("EV M/M", "ev_mom");
    EV_HEADERS.put("Non-EV M/M", "non_ev_mom");
    EV_HEADERS.put("EV Index (1/15 = 100)", "ev_index");
    EV_HEADERS.put("Non-EV Index (1/15 = 100)", "non_ev_index");
    EV_HEADERS.put("EV Y/Y", "ev_yoy");
    EV_HEADERS.put("Non-EV Y/Y", "non_ev_yoy");
  }

  @Override
  public String transform(String listingHtml, RequestContext context) {
    String workbookUrl = null;
    try {
      String releaseUrl = newestReleasePage(listingHtml);
      Matcher m = WORKBOOK_LINK.matcher(fetchText(releaseUrl));
      if (!m.find()) {
        throw new IOException("no Manheim index workbook link on " + releaseUrl);
      }
      workbookUrl = m.group();
      byte[] bytes = downloadWithAgent(workbookUrl);
      XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes));
      try {
        return parseWorkbook(workbook, context);
      } finally {
        workbook.close();
      }
    } catch (Exception e) {
      throw new RuntimeException("Manheim Used Vehicle Value Index: failed (workbook "
          + workbookUrl + ", listing " + context.getUrl() + ")", e);
    }
  }

  private static String newestReleasePage(String listingHtml) throws IOException {
    String best = null;
    int bestKey = -1;
    Matcher m = RELEASE_LINK.matcher(listingHtml);
    while (m.find()) {
      String month = m.group(2);
      if (month.startsWith("mid")) {
        continue;
      }
      int idx = -1;
      for (int i = 0; i < MONTHS.length; i++) {
        if (MONTHS[i].equals(month)) {
          idx = i;
        }
      }
      if (idx < 0) {
        continue;
      }
      int key = Integer.parseInt(m.group(3)) * 12 + idx;
      if (key > bestKey) {
        bestKey = key;
        best = m.group(1);
      }
    }
    if (best == null) {
      throw new IOException("no monthly Manheim release link in listing page");
    }
    return best.startsWith("/") ? SITE + best : best;
  }

  @Override
  protected String parseWorkbook(XSSFWorkbook workbook, RequestContext context) {
    LocalDate epoch = LocalDate.of(1899, 12, 30);
    Map<Long, ObjectNode> byDate = new LinkedHashMap<Long, ObjectNode>();

    Sheet main = requireSheet(workbook, MAIN_SHEET);
    Map<String, Integer> mainCols = columns(main, MAIN_HEADERS);
    for (int r = 1; r <= main.getLastRowNum(); r++) {
      Row row = main.getRow(r);
      Double serial = row == null ? null : cellDouble(row.getCell(0));
      if (serial == null) {
        continue;
      }
      LocalDate date = epoch.plusDays(serial.longValue());
      ObjectNode out = MAPPER.createObjectNode();
      out.put("type", "manheim_used_vehicle_value_index");
      out.put("date", date.toString());
      out.put("year", date.getYear());
      out.put("month", date.getMonthValue());
      putValues(out, row, mainCols);
      for (String name : EV_HEADERS.values()) {
        out.putNull(name);
      }
      byDate.put(serial.longValue(), out);
    }

    Sheet ev = requireSheet(workbook, EV_SHEET);
    Map<String, Integer> evCols = columns(ev, EV_HEADERS);
    for (int r = 1; r <= ev.getLastRowNum(); r++) {
      Row row = ev.getRow(r);
      Double serial = row == null ? null : cellDouble(row.getCell(0));
      if (serial == null) {
        continue;
      }
      ObjectNode out = byDate.get(serial.longValue());
      if (out == null) {
        throw new IllegalStateException("EV sheet row " + (r + 1) + " has a date (serial "
            + serial.longValue() + ") that is not on the " + MAIN_SHEET + " sheet");
      }
      putValues(out, row, evCols);
    }

    if (byDate.isEmpty()) {
      throw new IllegalStateException("Manheim workbook yielded no monthly rows");
    }
    ArrayNode result = MAPPER.createArrayNode();
    result.addAll(byDate.values());
    LOGGER.info("Manheim Used Vehicle Value Index: {} monthly rows", result.size());
    return result.toString();
  }

  private static Sheet requireSheet(XSSFWorkbook workbook, String name) {
    Sheet sheet = workbook.getSheet(name);
    if (sheet == null) {
      throw new IllegalStateException("Manheim workbook has no sheet named '" + name + "'");
    }
    return sheet;
  }

  private Map<String, Integer> columns(Sheet sheet, Map<String, String> headers) {
    Row header = sheet.getRow(0);
    if (header == null) {
      throw new IllegalStateException("sheet '" + sheet.getSheetName() + "' has no header row");
    }
    Map<String, Integer> columnOf = new LinkedHashMap<String, Integer>();
    for (int c = 0; c < header.getLastCellNum(); c++) {
      String h = cellString(header.getCell(c));
      if (h != null && headers.containsKey(h.trim())) {
        columnOf.put(headers.get(h.trim()), c);
      }
    }
    for (String out : headers.values()) {
      if (!columnOf.containsKey(out)) {
        throw new IllegalStateException("sheet '" + sheet.getSheetName()
            + "' is missing the column for " + out);
      }
    }
    return columnOf;
  }

  private void putValues(ObjectNode out, Row row, Map<String, Integer> columnOf) {
    for (Map.Entry<String, Integer> e : columnOf.entrySet()) {
      Double v = cellDouble(row.getCell(e.getValue()));
      if (v == null) {
        out.putNull(e.getKey());
      } else {
        out.put(e.getKey(), v.doubleValue());
      }
    }
  }

  private static String fetchText(String url) throws IOException {
    return new String(downloadWithAgent(url), StandardCharsets.UTF_8);
  }

  private static byte[] downloadWithAgent(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setRequestProperty("User-Agent", USER_AGENT);
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    try (InputStream is = conn.getInputStream()) {
      byte[] buf = new byte[65536];
      int len;
      while ((len = is.read(buf)) > 0) {
        baos.write(buf, 0, len);
      }
    }
    return baos.toByteArray();
  }
}
