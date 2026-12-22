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
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * State poverty under the Official+ and Supplemental Poverty Measures, three-year average, from
 * the latest Census P60 report's Table 17 ({@code table_17_spm_opm_state.xlsx}).
 *
 * <p>The configured source URL is the Census SPM tables page. It links the current P60 report
 * page; that page links the workbook. Both hops are read here, so a new annual report is picked
 * up without a schema change. The three-year period is read from the workbook's own title
 * ("3-Year Average: 2023, 2024, and 2025").
 */
public class SpmStatePovertyTransformer extends CpsHistoricalXlsxTransformer {

  private static final Pattern REPORT_PAGE = Pattern.compile(
      "href=\"(/data/tables/\\d{4}/demo/income-poverty/p60-\\d+\\.html)\"");
  private static final Pattern WORKBOOK = Pattern.compile(
      "href=\"((?:https:)?//www2\\.census\\.gov/[^\"]*/table_17_spm_opm_state\\.xlsx)\"");
  private static final Pattern PERIOD = Pattern.compile(
      "3-Year Average:\\s*(\\d{4}),\\s*(\\d{4}),\\s*and\\s*(\\d{4})");

  @Override protected Pattern workbookLink() {
    return WORKBOOK;
  }

  @Override public String transform(String response, RequestContext context) {
    String pageUrl = context.getUrl();
    try {
      Matcher rp = REPORT_PAGE.matcher(response);
      if (!rp.find()) {
        throw new IOException("no P60 report page link on " + pageUrl);
      }
      String reportUrl = "https://www.census.gov" + rp.group(1);
      String reportHtml = new String(download(reportUrl), StandardCharsets.UTF_8);
      Matcher wb = WORKBOOK.matcher(reportHtml);
      if (!wb.find()) {
        throw new IOException("no Table 17 workbook link on " + reportUrl);
      }
      String url = wb.group(1).startsWith("//") ? "https:" + wb.group(1) : wb.group(1);
      LOGGER.info("SPM state poverty workbook: {}", url);
      XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(download(url)));
      try {
        ArrayNode rows = parseWorkbook(workbook);
        if (rows.size() == 0) {
          throw new IllegalStateException("no state rows parsed from " + url);
        }
        return rows.toString();
      } finally {
        workbook.close();
      }
    } catch (IOException e) {
      throw new RuntimeException("SPM state poverty: failed to read workbook via " + pageUrl, e);
    }
  }

  @Override protected ArrayNode parseWorkbook(XSSFWorkbook workbook) {
    Sheet sheet = workbook.getSheetAt(0);
    int periodStart = 0;
    int periodEnd = 0;
    ArrayNode out = MAPPER.createArrayNode();
    boolean inTable = false;
    for (int r = 0; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      String a = row == null ? null : text(row.getCell(0));
      if (a == null) {
        continue;
      }
      if (periodEnd == 0) {
        Matcher m = PERIOD.matcher(a);
        if (m.find()) {
          periodStart = Integer.parseInt(m.group(1));
          periodEnd = Integer.parseInt(m.group(3));
        }
      }
      if (!inTable) {
        inTable = "State".equals(a);
        continue;
      }
      if (row.getCell(1) == null || row.getCell(1).getCellType() != CellType.NUMERIC) {
        if (out.size() > 0) {
          break;
        }
        continue;
      }
      if (periodEnd == 0) {
        throw new IllegalStateException("3-year period not found in the Table 17 title");
      }
      ObjectNode node = MAPPER.createObjectNode();
      node.put("period_start_year", periodStart);
      node.put("period_end_year", periodEnd);
      node.put("state_name", a.replaceFirst("^\\.+", ""));
      put(node, "official_plus_people", row.getCell(1), 0);
      put(node, "official_plus_people_moe", row.getCell(2), 0);
      put(node, "official_plus_rate_pct", row.getCell(3), 1);
      put(node, "official_plus_rate_moe", row.getCell(4), 1);
      put(node, "spm_people", row.getCell(5), 0);
      put(node, "spm_people_moe", row.getCell(6), 0);
      put(node, "spm_rate_pct", row.getCell(7), 1);
      put(node, "spm_rate_moe", row.getCell(8), 1);
      putRoundsToZero(node, "difference_people", row.getCell(9), 0);
      putRoundsToZero(node, "difference_rate_pct", row.getCell(10), 1);
      out.add(node);
    }
    return out;
  }

  /** The source prints "Z" (rounds to zero) for a difference that is zero at the table's precision. */
  private static void putRoundsToZero(ObjectNode node, String field, Cell cell, int decimals) {
    if (cell != null && cell.getCellType() == CellType.STRING
        && "Z".equals(cell.getStringCellValue().trim())) {
      node.put(field, 0);
    } else {
      put(node, field, cell, decimals);
    }
  }
}
