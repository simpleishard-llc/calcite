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
package org.apache.calcite.adapter.govdata.energy;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.file.etl.SkippedBatchException;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.poifs.filesystem.FileMagic;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loads one year of EIA-814 company-level imports from its monthly workbooks.
 *
 * <p>{@code source.url} names the EIA landing page, which states what is published: one link per
 * month for the newest year and one annual-file link for each finished year. A finished year has
 * all twelve monthly files; the newest year has January through its latest linked month. The table
 * replaces a whole year at a time, so every published month must download and parse, and a year
 * later than every linked one is skipped.
 *
 * <p>Each monthly raw-cache entry is keyed by the file's {@code Last-Modified} and
 * {@code Content-Length}, so a re-posted month is downloaded again.
 */
public class Eia814CrudeImportsProvider extends XlsxCellReader implements CachingDataProvider {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Logger LOGGER = LoggerFactory.getLogger(Eia814CrudeImportsProvider.class);

  private static final Pattern HTML_COMMENT = Pattern.compile("(?s)<!--.*?-->");

  /** A link to one month's workbook; group 1 is the year, group 2 the month. */
  private static final Pattern MONTH_LINK =
      Pattern.compile("href=\"[^\"]*archive/(\\d{4})/\\d{4}_(\\d{2})/data/import\\.xlsx?\"");

  /** A link to a finished year's annual workbook; group 1 is the year. */
  private static final Pattern ANNUAL_LINK =
      Pattern.compile("href=\"[^\"]*archive/(\\d{4})/data/impa\\d{2}d\\.xlsx?\"");

  // EIA-814 switched from .xls to .xlsx in 2017.
  private static final int XLSX_START_YEAR = 2017;

  private static final String FORM = "EIA-814";

  /**
   * Columns every monthly file carries: the crude oil filter, importer, origin and volume.
   * Files before 2014 have no PCOMP_SITEID, and April 2010 has no RPT_PERIOD.
   */
  private static final String[] REQUIRED_COLUMNS = {
      "PROD_CODE", "R_S_NAME", "GCTRY_CODE", "QUANTITY"};

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String effectiveYear = variables.get("effective_year");
    if (effectiveYear == null || effectiveYear.isEmpty()) {
      throw new IOException(FORM + ": effective_year dimension missing for " + config.getName());
    }
    int year = Integer.parseInt(effectiveYear);
    String pageUrl = config.getSource().getUrl();
    int lastMonth = lastPublishedMonth(EiaArchiveProvider.readPage(pageUrl), year);
    String extension = year >= XLSX_START_YEAR ? "xlsx" : "xls";

    ArrayNode result = MAPPER.createArrayNode();
    for (int month = 1; month <= lastMonth; month++) {
      String url = URI.create(pageUrl).resolve(String.format(Locale.ROOT,
          "archive/%d/%d_%02d/data/import.%s", year, year, month, extension)).toString();
      String key = url + "?version=" + EiaArchiveProvider.version(FORM, url);
      try (InputStream in = rawCache.openStream(key, () -> openWorkbook(url))) {
        parseMonth(in, year, month, result);
      }
    }
    LOGGER.debug("EIA-814: parsed {} crude import records for year {}", result.size(), year);
    List<Map<String, Object>> rows = MAPPER.readValue(result.toString(),
        new TypeReference<List<Map<String, Object>>>() { });
    return rows.iterator();
  }

  @Override public boolean isCacheKeyedByRevision() {
    return true;
  }

  /**
   * Returns the latest month of {@code year} the landing page shows as published.
   *
   * @throws SkippedBatchException if {@code year} is later than every linked year: not published
   * @throws IOException if the page links no file, or skips {@code year}
   */
  static int lastPublishedMonth(String page, int year) throws IOException {
    String live = HTML_COMMENT.matcher(page).replaceAll("");
    int newest = 0;
    int lastMonth = 0;
    Matcher annual = ANNUAL_LINK.matcher(live);
    while (annual.find()) {
      int linkYear = Integer.parseInt(annual.group(1));
      newest = Math.max(newest, linkYear);
      if (linkYear == year) {
        lastMonth = 12;
      }
    }
    Matcher monthly = MONTH_LINK.matcher(live);
    while (monthly.find()) {
      int linkYear = Integer.parseInt(monthly.group(1));
      newest = Math.max(newest, linkYear);
      if (linkYear == year) {
        lastMonth = Math.max(lastMonth, Integer.parseInt(monthly.group(2)));
      }
    }
    if (newest == 0) {
      throw new IOException(FORM + ": the landing page links no import file");
    }
    if (year > newest) {
      throw new SkippedBatchException(
          FORM + ": " + year + " is not published yet (newest is " + newest + ")");
    }
    if (lastMonth == 0) {
      throw new IOException(FORM + ": the landing page links no file for " + year);
    }
    return lastMonth;
  }

  /** Opens a monthly file, refusing content that is not a workbook so it is never cached. */
  private static InputStream openWorkbook(String url) throws IOException {
    InputStream in = FileMagic.prepareToCheckMagic(
        EiaArchiveProvider.request(url, "GET").getInputStream());
    FileMagic magic = FileMagic.valueOf(in);
    if (magic != FileMagic.OOXML && magic != FileMagic.OLE2) {
      in.close();
      throw new IOException(FORM + ": not an Excel workbook: " + url);
    }
    return in;
  }

  /** Appends the crude oil rows of one monthly workbook to {@code result}. */
  void parseMonth(InputStream workbook, int year, int month, ArrayNode result)
      throws IOException {
    String period = year + "-" + month;
    int before = result.size();
    try (Workbook wb = WorkbookFactory.create(workbook)) {
      parseMonthlySheet(wb, year, month, result);
    }
    if (result.size() == before) {
      throw new IOException(FORM + ": no crude oil rows in the file for " + period);
    }
  }

  private void parseMonthlySheet(Workbook wb, int year, int month, ArrayNode result)
      throws IOException {
    Sheet sheet = wb.getSheet("Sheet1");
    if (sheet == null) {
      sheet = wb.getSheetAt(0);
    }

    Row headerRow = findHeaderRow(sheet);
    if (headerRow == null) {
      throw new IOException(FORM + ": no header row in the file for " + year + "-" + month);
    }

    Map<String, Integer> colIndex = buildColumnIndex(headerRow);
    for (String column : REQUIRED_COLUMNS) {
      if (!colIndex.containsKey(column)) {
        throw new IOException(
            FORM + ": the file for " + year + "-" + month + " has no column " + column);
      }
    }
    int startRow = headerRow.getRowNum() + 1;

    for (int r = startRow; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }

      // Filter: only crude oil (PROD_CODE = '025')
      String prodCode = cellString(row.getCell(colIndex.get("PROD_CODE")));
      if (!"025".equals(prodCode != null ? prodCode.trim() : null)) {
        continue;
      }

      ObjectNode out = MAPPER.createObjectNode();
      out.put("import_year", year);
      out.put("import_month", month);

      putStringField(out, "rpt_period", row, colIndex, "RPT_PERIOD");
      putStringField(out, "importer_name", row, colIndex, "R_S_NAME");
      putStringField(out, "origin_country", row, colIndex, "CNTRY_NAME");
      putIntField(out, "origin_country_code", row, colIndex, "GCTRY_CODE");
      putStringField(out, "entry_port_code", row, colIndex, "PORT_CODE");
      putStringField(out, "entry_port_city", row, colIndex, "PORT_CITY");
      putIntField(out, "entry_padd", row, colIndex, "PORT_PADD");
      putIntField(out, "dest_padd", row, colIndex, "PCOMP_PADD");
      putStringField(out, "receiving_company", row, colIndex, "PCOMP_RNAM");
      putIntField(out, "refinery_site_id", row, colIndex, "PCOMP_SITEID");
      putStringField(out, "refinery_site_name", row, colIndex, "PCOMP_SNAM");
      putStringField(out, "refinery_state_abbr", row, colIndex, "PCOMP_STAT");
      putDoubleField(out, "api_gravity", row, colIndex, "APIGRAVITY");
      putDoubleField(out, "sulfur_content_pct", row, colIndex, "SULFUR");
      putIntField(out, "volume_kbbl", row, colIndex, "QUANTITY");

      result.add(out);
    }
  }

  private Row findHeaderRow(Sheet sheet) {
    for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 10); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      for (int c = 0; c <= row.getLastCellNum(); c++) {
        String val = cellString(row.getCell(c));
        if ("RPT_PERIOD".equals(val) || "CNTRY_NAME".equals(val)) {
          return row;
        }
      }
    }
    return null;
  }

  private Map<String, Integer> buildColumnIndex(Row headerRow) {
    Map<String, Integer> index = new HashMap<>();
    for (int c = 0; c <= headerRow.getLastCellNum(); c++) {
      String hdr = cellString(headerRow.getCell(c));
      if (hdr != null && !hdr.trim().isEmpty()) {
        index.put(hdr.trim(), c);
      }
    }
    return index;
  }

  private void putStringField(ObjectNode out, String targetKey, Row row,
      Map<String, Integer> colIndex, String colName) {
    if (!colIndex.containsKey(colName)) {
      out.putNull(targetKey);
      return;
    }
    String val = cellString(row.getCell(colIndex.get(colName)));
    if (val != null && !val.isEmpty()) {
      out.put(targetKey, val);
    } else {
      out.putNull(targetKey);
    }
  }

  private void putDoubleField(ObjectNode out, String targetKey, Row row,
      Map<String, Integer> colIndex, String colName) {
    if (!colIndex.containsKey(colName)) {
      out.putNull(targetKey);
      return;
    }
    Double val = cellDouble(row.getCell(colIndex.get(colName)));
    if (val != null) {
      out.put(targetKey, val);
    } else {
      out.putNull(targetKey);
    }
  }

  private void putIntField(ObjectNode out, String targetKey, Row row,
      Map<String, Integer> colIndex, String colName) {
    if (!colIndex.containsKey(colName)) {
      out.putNull(targetKey);
      return;
    }
    Integer val = cellInt(row.getCell(colIndex.get(colName)));
    if (val != null) {
      out.put(targetKey, val);
    } else {
      out.putNull(targetKey);
    }
  }
}
