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
package org.apache.calcite.adapter.govdata.crime;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * OHSS Yearbook "DHS Removals by Known Criminal Status and Region and Country of
 * Nationality". The sheet is wide: a fiscal year spans three columns (Total, Criminal,
 * Non-Criminal) and rows run through a REGION block then a COUNTRY block, each starting with a
 * Total row. Output is one row per fiscal year x geography, with geo_level 'total', 'region' or
 * 'country'.
 *
 * <p>Each OHSS edition drops its oldest fiscal year (the 2026-12-23 workbook starts at FY2015
 * where the 2026-08-06 one started at FY2014), and the table is overwritten on every load. The
 * fiscal years the current workbook no longer carries are taken from {@value #CARRIED_RESOURCE},
 * rows copied from the last edition that had them, and every row records the workbook file it
 * came from in {@code source_edition}.
 */
public class DhsRemovalsByCriminalStatusTransformer extends OhssEnforcementXlsxTransformer {

  static final String CARRIED_RESOURCE = "/crime/dhs_removals_fy2014_carried.json";
  static final String CARRIED_EDITION = "2026_0806_ohss_yearbook_enforcement_fy2023.xlsx";

  @Override protected String parseWorkbook(XSSFWorkbook workbook, String workbookUrl)
      throws Exception {
    String edition = workbookUrl.substring(workbookUrl.lastIndexOf('/') + 1);
    ArrayNode rows = (ArrayNode) MAPPER.readTree(parseWorkbook(workbook));
    Set<Integer> present = new HashSet<>();
    for (JsonNode row : rows) {
      ((ObjectNode) row).put("source_edition", edition);
      present.add(row.get("fiscal_year").asInt());
    }
    for (JsonNode row : carriedRows()) {
      if (!present.contains(row.get("fiscal_year").asInt())) {
        ((ObjectNode) row).put("source_edition", CARRIED_EDITION);
        rows.add(row);
      }
    }
    return rows.toString();
  }

  static ArrayNode carriedRows() throws IOException {
    try (InputStream in =
        DhsRemovalsByCriminalStatusTransformer.class.getResourceAsStream(CARRIED_RESOURCE)) {
      if (in == null) {
        throw new IllegalStateException("missing resource " + CARRIED_RESOURCE);
      }
      return (ArrayNode) MAPPER.readTree(in);
    }
  }

  @Override protected String parseWorkbook(XSSFWorkbook workbook) {
    Sheet sheet = sheetTitled(workbook, "DHS REMOVALS BY KNOWN CRIMINAL STATUS");
    int yearRow = -1;
    for (int r = 0; r <= sheet.getLastRowNum(); r++) {
      Row row = row(sheet, r);
      if (row != null && "Region and country of nationality".equals(text(row.getCell(0)))) {
        yearRow = r;
        break;
      }
    }
    if (yearRow < 0) {
      throw new IllegalStateException("removals by criminal status: no header row");
    }
    // Each year heads a Total/Criminal/Non-Criminal triple; record the year's first column.
    List<int[]> years = new ArrayList<>();
    Row headRow = row(sheet, yearRow);
    for (int c = 1; c < headRow.getLastCellNum(); c++) {
      Long y = number(headRow.getCell(c));
      if (y != null) {
        years.add(new int[] {y.intValue(), c});
      }
    }
    if (years.isEmpty()) {
      throw new IllegalStateException("removals by criminal status: no fiscal-year columns");
    }
    ArrayNode out = MAPPER.createArrayNode();
    String level = null;
    for (int r = yearRow + 2; r <= sheet.getLastRowNum(); r++) {
      Row row = row(sheet, r);
      String name = row == null ? null : text(row.getCell(0));
      if (name == null) {
        continue;
      }
      if ("REGION".equals(name)) {
        level = "region";
        continue;
      }
      if ("COUNTRY".equals(name)) {
        level = "country";
        continue;
      }
      // Footnotes follow the last country row and carry no figures.
      if (level == null || row.getCell(1) == null || text(row.getCell(1)) == null
          && number(row.getCell(1)) == null) {
        if (level != null) {
          break;
        }
        continue;
      }
      if ("Total".equals(name)) {
        if ("country".equals(level)) {
          continue; // the country block repeats the grand total
        }
        emit(out, years, row, "total", "Total");
      } else {
        emit(out, years, row, level, name);
      }
    }
    if (out.size() == 0) {
      throw new IllegalStateException("removals by criminal status: no rows parsed");
    }
    return out.toString();
  }

  private static void emit(ArrayNode out, List<int[]> years, Row row, String level, String name) {
    for (int[] y : years) {
      ObjectNode node = MAPPER.createObjectNode();
      node.put("fiscal_year", y[0]);
      node.put("geo_level", level);
      node.put("geography", name);
      put(node, "removals_total", number(row.getCell(y[1])));
      put(node, "removals_criminal", number(row.getCell(y[1] + 1)));
      put(node, "removals_non_criminal", number(row.getCell(y[1] + 2)));
      out.add(node);
    }
  }
}
