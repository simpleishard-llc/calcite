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

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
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
 * Base for the EPA Air Pollutant Emissions Trends transformers. EPA publishes the Tier 1
 * trends as XLSX workbooks whose URLs embed a publish date and a revision suffix, so the
 * framework fetches the landing page
 * ({@code air-emissions-inventories/air-pollutant-emissions-trends-data}) and the
 * subclass finds its workbook link there by filename stem, downloads it and parses it
 * with POI. A missing link or workbook layout change throws: there is no fallback.
 */
abstract class EpaEmissionsTrendsTransformer implements ResponseTransformer {

  static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Logger LOGGER =
      LoggerFactory.getLogger(EpaEmissionsTrendsTransformer.class);
  private static final String EPA_BASE = "https://www.epa.gov";
  private static final DataFormatter FORMATTER = new DataFormatter();

  /** Filename stem (lower case) that identifies this table's workbook link. */
  abstract String workbookStem();

  /** Parses the workbook into the table's JSON rows. */
  abstract ArrayNode parseWorkbook(XSSFWorkbook workbook);

  @Override public String transform(String response, RequestContext context) {
    try {
      String url = findWorkbookUrl(response);
      if (url == null) {
        throw new IllegalStateException("EPA emissions trends: no .xlsx link containing '"
            + workbookStem() + "' on " + context.getUrl());
      }
      byte[] bytes = downloadBytes(url);
      try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
        ArrayNode rows = parseWorkbook(workbook);
        LOGGER.info("EPA emissions trends: {} rows from {}", rows.size(), url);
        return rows.toString();
      }
    } catch (IOException e) {
      throw new RuntimeException("EPA emissions trends: failed for " + context.getUrl(), e);
    }
  }

  private String findWorkbookUrl(String html) {
    if (html == null || html.isEmpty()) {
      return null;
    }
    Document doc = Jsoup.parse(html);
    for (Element link : doc.select("a[href]")) {
      String href = link.attr("href");
      String lower = href.toLowerCase(Locale.ROOT);
      if (lower.endsWith(".xlsx") && lower.contains(workbookStem())) {
        return href.startsWith("http") ? href : EPA_BASE + href;
      }
    }
    return null;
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

  static Sheet requireSheet(XSSFWorkbook workbook, String name) {
    Sheet sheet = workbook.getSheet(name);
    if (sheet == null) {
      throw new IllegalStateException(
          "EPA emissions trends: worksheet '" + name + "' not found (renamed upstream?)");
    }
    return sheet;
  }

  /**
   * Text of a cell, or null when blank. Total rows are SUM() formulas with no cached
   * value, so formulas are evaluated rather than read as text.
   */
  static String text(Cell cell, FormulaEvaluator ev) {
    if (cell == null) {
      return null;
    }
    String s = FORMATTER.formatCellValue(cell, ev).trim();
    return s.isEmpty() ? null : s;
  }

  /** Numeric value of a cell; null for blank or the source's "NA" marker. */
  static Double number(Cell cell, FormulaEvaluator ev) {
    if (cell == null) {
      return null;
    }
    if (cell.getCellType() == CellType.NUMERIC) {
      return cell.getNumericCellValue();
    }
    if (cell.getCellType() == CellType.FORMULA) {
      return ev.evaluate(cell).getNumberValue();
    }
    String s = text(cell, ev);
    if (s == null || "NA".equalsIgnoreCase(s)) {
      return null;
    }
    return Double.valueOf(s.replace(",", ""));
  }

  static ObjectNode newRow() {
    return MAPPER.createObjectNode();
  }

  static String cellLabel(Row row, int col, FormulaEvaluator ev) {
    return row == null ? null : text(row.getCell(col), ev);
  }
}
