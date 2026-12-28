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

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.List;
import java.util.regex.Pattern;

/**
 * OHSS Yearbook Refugees Table 14, "Refugee Arrivals by Region and Country of Nationality", ten
 * fiscal years. The sheet has a REGION block then a COUNTRY block, both starting with a Total row.
 * Output is one row per fiscal year x geography. The configured source URL is the Yearbook index
 * page; the newest published refugees workbook is resolved from it and supersedes older ones.
 */
public class DhsRefugeeArrivalsByNationalityTransformer extends OhssLprTransformer {

  private static final Pattern REFUGEE_LINK = Pattern.compile(
      "href=\"(/[^\"]*yearbook_refugees_fy\\d{4}[^\"]*\\.xlsx)\"");
  private static final String TABLE = "Table 14";

  @Override public String transform(String response, RequestContext context) {
    String indexUrl = context.getUrl();
    try {
      String workbookUrl = findYearbookWorkbook(response, REFUGEE_LINK);
      LOGGER.info("OHSS refugees workbook: {}", workbookUrl);
      XSSFWorkbook workbook = openWorkbook(workbookUrl);
      try {
        ArrayNode rows = parse(sheet(workbook, TABLE));
        return rows.toString();
      } finally {
        workbook.close();
      }
    } catch (Exception e) {
      throw new RuntimeException("OHSS refugees: failed to read workbook via " + indexUrl, e);
    }
  }

  static ArrayNode parse(Sheet sheet) {
    ArrayNode out = MAPPER.createArrayNode();
    int header = headerRow(sheet, "Region and country of nationality");
    List<int[]> years = yearColumns(sheet, header);
    String level = null;
    int countries = 0;
    for (int r = header + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = row(sheet, r);
      String name = row == null ? null : label(row.getCell(0));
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
      if (level == null) {
        throw new IllegalStateException(
            "sheet '" + sheet.getSheetName() + "': '" + name + "' precedes the REGION block");
      }
      // Footnotes follow the last country row and carry no figures.
      if (!hasValues(row)) {
        break;
      }
      boolean total = "Total".equals(name);
      if (total && "country".equals(level)) {
        continue; // the country block repeats the grand total
      }
      if ("country".equals(level)) {
        countries++;
      }
      for (int[] year : years) {
        ObjectNode node = out.addObject();
        node.put("fiscal_year", year[0]);
        node.put("geo_level", total ? "total" : level);
        node.put("geography", name);
        put(node, "refugee_arrivals", count(row, year[1]));
      }
    }
    if (countries == 0) {
      throw new IllegalStateException("sheet '" + sheet.getSheetName() + "': no country rows");
    }
    return out;
  }
}
