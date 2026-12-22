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

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Supplemental Poverty Measure history, 2009 to present (Census P60 report Table 8,
 * {@code table_8_spm_hist.xlsx}), by race / Hispanic origin and age group.
 *
 * <p>The report number and workbook path change every September, so the configured page is the
 * stable SPM topic page. It links the newest report's data-tables page, which links the workbook.
 * The sheet is a stack of race blocks (an upper-case label row), each holding one row per year;
 * the year cell carries a footnote digit glued to it ({@code 20243} is 2024, footnote 3). A year
 * listed twice in a block (a change in processing) yields a {@code primary} then an
 * {@code alternate} row.
 */
public class CpsSupplementalPovertyHistoryTransformer extends CpsHistoricalXlsxTransformer {

  private static final Pattern TABLES_PAGE = Pattern.compile(
      "href=\"(/data/tables/\\d{4}/demo/income-poverty/p60-(\\d+)\\.html)\"");
  private static final Pattern LINK = Pattern.compile(
      "href=\"((?:https:)?//www2\\.census\\.gov/[^\"]*/table_8_spm_hist\\.xlsx)\"");
  private static final Pattern YEAR_CELL = Pattern.compile("^(\\d{4})\\d?$");

  private static final String[] AGE_GROUPS = {"all_ages", "under_18", "18_to_64", "65_and_over"};
  /** Column of the "Total" cell for each age group; the four below-poverty cells follow it. */
  private static final int[] TOTAL_COL = {1, 6, 11, 16};
  private static final int[] BELOW_COL = {2, 7, 12, 17};

  @Override protected Pattern workbookLink() {
    return LINK;
  }

  @Override protected String resolveWorkbookUrl(String response, String pageUrl)
      throws IOException {
    Matcher m = TABLES_PAGE.matcher(response);
    int best = -1;
    String path = null;
    while (m.find()) {
      int n = Integer.parseInt(m.group(2));
      if (n > best) {
        best = n;
        path = m.group(1);
      }
    }
    if (path == null) {
      throw new IOException("no P60 data-tables link on " + pageUrl);
    }
    String tablesPage = "https://www.census.gov" + path;
    String html = new String(download(tablesPage), StandardCharsets.UTF_8);
    return super.resolveWorkbookUrl(html, tablesPage);
  }

  @Override protected ArrayNode parseWorkbook(XSSFWorkbook workbook) {
    Sheet sheet = workbook.getSheetAt(0);
    ArrayNode out = MAPPER.createArrayNode();
    String race = null;
    Set<Integer> seen = new HashSet<>();
    for (int r = 0; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      String a = row == null ? null : text(row.getCell(0));
      if (a == null || r < 6) {
        continue;
      }
      Matcher m = YEAR_CELL.matcher(a);
      if (!m.matches()) {
        if (a.equals(a.toUpperCase(java.util.Locale.ROOT)) && !a.matches(".*\\d.*")) {
          race = a.toLowerCase(java.util.Locale.ROOT);
          seen.clear();
        }
        continue;
      }
      if (race == null) {
        throw new IllegalStateException("year row " + a + " before any race block");
      }
      int year = Integer.parseInt(m.group(1));
      String vintage = seen.add(year) ? "primary" : "alternate";
      for (int g = 0; g < AGE_GROUPS.length; g++) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("year", year);
        node.put("vintage", vintage);
        node.put("race_group", race);
        node.put("age_group", AGE_GROUPS[g]);
        int t = TOTAL_COL[g];
        int b = BELOW_COL[g];
        put(node, "people_total", row.getCell(t), 0);
        put(node, "people_below_poverty", row.getCell(b), 0);
        put(node, "people_below_poverty_moe", row.getCell(b + 1), 0);
        put(node, "poverty_rate_pct", row.getCell(b + 2), 1);
        put(node, "poverty_rate_moe_pct", row.getCell(b + 3), 1);
        out.add(node);
      }
    }
    return out;
  }
}
