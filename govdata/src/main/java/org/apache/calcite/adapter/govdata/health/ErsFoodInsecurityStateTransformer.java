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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.govdata.energy.EiaBulkXlsxTransformer;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transforms the USDA ERS "Prevalence of household food insecurity and very low food security by
 * State" workbook (the map data of ERS Key Statistics &amp; Graphics) into rows for
 * {@code health.food_insecurity_state}.
 *
 * <p>The request URL is the Key Statistics page; the workbook's media id changes with each
 * annual update, so the {@code mapdata.xlsx} link is read from the page. The title cell names the
 * three-year period ({@code average 2022-2024}); the column headers are checked by content and
 * the load fails if ERS changes them.
 */
public class ErsFoodInsecurityStateTransformer extends EiaBulkXlsxTransformer {

  private static final Pattern HREF =
      Pattern.compile("href=\"([^\"]*mapdata\\.xlsx[^\"]*)\"", Pattern.CASE_INSENSITIVE);
  private static final Pattern PERIOD =
      Pattern.compile("average\\s+(\\d{4})\\s*[\\u2010-\\u2015-]\\s*(\\d{4})");
  private static final Pattern CODE = Pattern.compile("^[A-Z]{2}$");
  private static final int HEADER_ROW = 1;
  private static final String[] HEADERS = {
      "State", "Number of households", "Number Interviewed", "Food insecurity prevalence",
      "Statistical significance indicator for food insecurity",
      "Margin of error", "Very low food security prevalence",
      "Statistical significance indicator for very low",
      "Margin of error"};

  @Override
  public String transform(String response, RequestContext context) {
    String url = context.getUrl();
    try {
      Matcher m = HREF.matcher(response == null ? "" : response);
      if (!m.find()) {
        throw new IllegalStateException("no mapdata.xlsx link on " + url);
      }
      String fileUrl = URI.create(url).resolve(m.group(1)).toString();
      // The workbook is tiny and highly compressed; a trusted federal publication.
      ZipSecureFile.setMinInflateRatio(0.0);
      Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(downloadBytes(fileUrl)));
      try {
        ArrayNode rows = parseSheet(workbook.getSheetAt(0), fileUrl);
        LOGGER.debug("ERS food insecurity: file={} rows={}", fileUrl, rows.size());
        return rows.toString();
      } finally {
        workbook.close();
      }
    } catch (Exception e) {
      throw new RuntimeException("ERS food insecurity: failed to load from " + url, e);
    }
  }

  @Override
  protected String parseWorkbook(org.apache.poi.xssf.usermodel.XSSFWorkbook workbook,
      RequestContext context) {
    throw new UnsupportedOperationException("transform() reads the workbook through the page link");
  }

  ArrayNode parseSheet(Sheet sheet, String source) {
    Row titleRow = sheet.getRow(0);
    String title = titleRow == null ? null : cellString(titleRow.getCell(0));
    Matcher pm = title == null ? null : PERIOD.matcher(title);
    if (pm == null || !pm.find()) {
      throw new IllegalStateException("no 'average YYYY-YYYY' period in title '" + title
          + "' of " + source);
    }
    int start = Integer.parseInt(pm.group(1));
    int end = Integer.parseInt(pm.group(2));

    Row header = sheet.getRow(HEADER_ROW);
    for (int c = 0; c < HEADERS.length; c++) {
      String h = header == null ? null : cellString(header.getCell(c));
      if (h == null || !h.trim().startsWith(HEADERS[c])) {
        throw new IllegalStateException("column " + c + " header is '" + h + "', expected '"
            + HEADERS[c] + "...' in " + source);
      }
    }

    ArrayNode out = MAPPER.createArrayNode();
    for (int r = HEADER_ROW + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      String label = row == null ? null : cellString(row.getCell(0));
      if (label == null) {
        continue;
      }
      label = label.trim();
      boolean national = "U.S.".equals(label);
      if (!national && !CODE.matcher(label).matches()) {
        continue;  // footnotes and blank rows
      }
      ObjectNode o = MAPPER.createObjectNode();
      o.put("period_start_year", start);
      o.put("period_end_year", end);
      o.put("geo_level", national ? "national" : "state");
      if (!national) {
        String fips = HealthStateCodes.fipsForAbbr(label);
        if (fips == null) {
          throw new IllegalStateException("unknown state code '" + label + "' in " + source);
        }
        o.put("state_abbr", label);
        o.put("state_fips", fips);
      }
      o.put("households", num(row, 1, source).longValue());
      o.put("households_interviewed", num(row, 2, source).intValue());
      o.put("food_insecurity_pct", num(row, 3, source));
      o.put("food_insecurity_significant_vs_us", yesNo(row, 4, source));
      o.put("food_insecurity_moe_pp", num(row, 5, source));
      o.put("very_low_food_security_pct", num(row, 6, source));
      o.put("very_low_food_security_significant_vs_us", yesNo(row, 7, source));
      o.put("very_low_food_security_moe_pp", num(row, 8, source));
      out.add(o);
    }
    if (out.size() != 52) {
      throw new IllegalStateException("expected 52 rows (U.S., 50 states, DC), read "
          + out.size() + " in " + source);
    }
    return out;
  }

  private Double num(Row row, int col, String source) {
    Double v = cellDouble(row.getCell(col));
    if (v == null) {
      throw new IllegalStateException("column " + col + " is not numeric in row "
          + (row.getRowNum() + 1) + " of " + source);
    }
    return v;
  }

  private boolean yesNo(Row row, int col, String source) {
    String v = cellString(row.getCell(col));
    if ("Yes".equals(v == null ? null : v.trim())) {
      return true;
    }
    if ("No".equals(v == null ? null : v.trim())) {
      return false;
    }
    throw new IllegalStateException("significance indicator '" + v + "' is not Yes/No in row "
        + (row.getRowNum() + 1) + " of " + source);
  }
}
