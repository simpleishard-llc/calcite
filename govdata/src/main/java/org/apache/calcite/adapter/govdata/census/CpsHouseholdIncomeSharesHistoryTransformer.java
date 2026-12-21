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

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.regex.Pattern;

/**
 * Share of aggregate household income received by each income quintile and the top 5 percent,
 * all households, 1967 to present (CPS ASEC historical Table H-2, {@code h02ar.xlsx}). Column
 * headers are checked by content: a reshuffled workbook fails the run.
 */
public class CpsHouseholdIncomeSharesHistoryTransformer extends CpsHistoricalXlsxTransformer {

  private static final Pattern LINK = Pattern.compile(
      "href=\"((?:https:)?//www2\\.census\\.gov/[^\"]*/h02ar\\.xlsx)\"");
  private static final int HEADER_ROW = 7;
  private static final String[] HEADERS = {
      "Lowest quintile", "Second quintile", "Third quintile", "Fourth quintile",
      "Highest quintile", "Top 5 percent"};
  private static final String[] FIELDS = {
      "share_lowest_quintile", "share_second_quintile", "share_third_quintile",
      "share_fourth_quintile", "share_highest_quintile", "share_top_5_percent"};

  @Override protected Pattern workbookLink() {
    return LINK;
  }

  @Override protected ArrayNode parseWorkbook(XSSFWorkbook workbook) {
    Sheet sheet = workbook.getSheetAt(0);
    requireHeader(sheet, HEADER_ROW - 1, 0, "Year");
    for (int c = 0; c < HEADERS.length; c++) {
      requireHeader(sheet, HEADER_ROW, 2 + c, HEADERS[c]);
    }
    return yearRows(sheet, (row, node) -> {
      put(node, "households_thousands", row.getCell(1), 0);
      for (int c = 0; c < FIELDS.length; c++) {
        put(node, FIELDS[c], row.getCell(2 + c), 1);
      }
    });
  }
}
