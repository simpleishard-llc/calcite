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
package org.apache.calcite.adapter.govdata.environment;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Locale;

/**
 * Parses the Bureau of Reclamation Lower Colorado "Consumptive Uses and Losses" (CUL)
 * workbook into {@code colorado_river_consumptive_use} rows. The framework fetches the
 * Water Accounting landing page; this class finds the {@code ... CUL Data.xlsx} link (its
 * name embeds the year span, which changes each release), downloads the workbook and reads
 * the {@code Total_Lower_System} sheet: {@code STATE_NAME, SOURCE, SUBTOTAL, YEAR, TOTAL}
 * (acre-feet per year). A missing link, renamed sheet or changed header throws.
 */
public class UsbrColoradoCulTransformer implements ResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(UsbrColoradoCulTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String BASE = "https://www.usbr.gov/lc/region/g4000/";
  private static final String SHEET = "Total_Lower_System";
  private static final String[] HEADER =
      {"STATE_NAME", "SOURCE", "SUBTOTAL", "YEAR", "TOTAL"};

  @Override public String transform(String response, RequestContext context) {
    try {
      String url = findWorkbookUrl(response);
      if (url == null) {
        throw new IllegalStateException("USBR CUL: no 'CUL Data.xlsx' link on " + context.getUrl());
      }
      byte[] bytes = downloadBytes(url);
      try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
        ArrayNode rows = parse(wb);
        LOGGER.info("USBR CUL: {} rows from {}", rows.size(), url);
        return rows.toString();
      }
    } catch (IOException e) {
      throw new RuntimeException("USBR CUL: failed for " + context.getUrl(), e);
    }
  }

  static ArrayNode parse(XSSFWorkbook wb) {
    Sheet sheet = EpaEmissionsTrendsTransformer.requireSheet(wb, SHEET);
    FormulaEvaluator ev = wb.getCreationHelper().createFormulaEvaluator();
    Row header = sheet.getRow(0);
    for (int c = 0; c < HEADER.length; c++) {
      String got = EpaEmissionsTrendsTransformer.text(header == null ? null : header.getCell(c), ev);
      if (!HEADER[c].equalsIgnoreCase(got)) {
        throw new IllegalStateException("USBR CUL: sheet " + SHEET + " column " + c
            + " is '" + got + "', expected " + HEADER[c]);
      }
    }
    ArrayNode out = MAPPER.createArrayNode();
    for (int r = 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      String state = EpaEmissionsTrendsTransformer.cellLabel(row, 0, ev);
      if (state == null) {
        continue;
      }
      Double year = EpaEmissionsTrendsTransformer.number(row.getCell(3), ev);
      Double total = EpaEmissionsTrendsTransformer.number(row.getCell(4), ev);
      if (year == null || total == null) {
        throw new IllegalStateException("USBR CUL: row " + (r + 1) + " has no year/total");
      }
      ObjectNode o = MAPPER.createObjectNode();
      o.put("year", year.intValue());
      o.put("state", state);
      o.put("source", EpaEmissionsTrendsTransformer.cellLabel(row, 1, ev));
      o.put("use_category", EpaEmissionsTrendsTransformer.cellLabel(row, 2, ev));
      o.put("consumptive_use_af", total);
      out.add(o);
    }
    return out;
  }

  private static String findWorkbookUrl(String html) {
    if (html == null || html.isEmpty()) {
      return null;
    }
    Document doc = Jsoup.parse(html);
    for (Element link : doc.select("a[href]")) {
      String href = link.attr("href");
      String lower = href.toLowerCase(Locale.ROOT);
      if (lower.endsWith("cul data.xlsx")) {
        return href.startsWith("http") ? encodeSpaces(href) : encodeSpaces(BASE + href);
      }
    }
    return null;
  }

  private static String encodeSpaces(String url) {
    return url.replace(" ", "%20");
  }

  private static byte[] downloadBytes(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    try (InputStream is = conn.getInputStream();
         ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
      byte[] buf = new byte[65536];
      int len;
      while ((len = is.read(buf)) > 0) {
        baos.write(buf, 0, len);
      }
      return baos.toByteArray();
    }
  }
}
