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

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * OHSS Yearbook LPR Table 1, "Persons Obtaining Lawful Permanent Resident Status", FY1820 onward.
 * The sheet lays the series out as four side-by-side (year, number) column pairs.
 */
public class DhsLprByYearTransformer extends OhssLprYearbookTransformer {

  private static final int FIRST_YEAR = 1820;
  /** A year cell; FY1976 carries a footnote marker after the year. */
  private static final Pattern YEAR_CELL = Pattern.compile("((?:18|19|20)\\d\\d)(?:\\s*1)?");

  @Override protected ArrayNode parseWorkbook(XSSFWorkbook workbook) {
    Sheet sheet = sheet(workbook, "Table 1");
    Map<Integer, Long> series = new TreeMap<>();
    for (int r = headerRow(sheet, "Year") + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = row(sheet, r);
      if (row == null) {
        continue;
      }
      for (int c = 0; c + 1 < row.getLastCellNum(); c += 2) {
        String cell = text(row.getCell(c));
        Matcher year = cell == null ? null : YEAR_CELL.matcher(cell);
        if (year != null && year.matches()
            && series.put(Integer.valueOf(year.group(1)), count(row, c + 1)) != null) {
          throw new IllegalStateException("Table 1: fiscal year " + year.group(1) + " repeats");
        }
      }
    }
    ArrayNode out = MAPPER.createArrayNode();
    int expected = FIRST_YEAR;
    for (Map.Entry<Integer, Long> e : series.entrySet()) {
      if (e.getKey().intValue() != expected++) {
        throw new IllegalStateException("Table 1: fiscal year " + (expected - 1) + " is missing");
      }
      ObjectNode node = out.addObject();
      node.put("fiscal_year", e.getKey().intValue());
      put(node, "lpr_count", e.getValue());
    }
    return out;
  }
}
