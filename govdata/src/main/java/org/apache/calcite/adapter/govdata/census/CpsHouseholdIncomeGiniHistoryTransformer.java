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
 * Gini index of household income by race and Hispanic origin of householder, 1967 to present
 * (CPS ASEC historical Table H-4, {@code h04.xlsx}). Column headers are checked by content: a
 * reshuffled workbook fails the run.
 */
public class CpsHouseholdIncomeGiniHistoryTransformer extends CpsHistoricalXlsxTransformer {

  private static final Pattern LINK = Pattern.compile(
      "href=\"((?:https:)?//www2\\.census\\.gov/[^\"]*/h04\\.xlsx)\"");
  private static final int HEADER_ROW = 5;
  private static final String[] HEADERS = {
      "Year", "All races", "White alone", "White (", "White alone, Not Hispanic",
      "White, Not Hispanic", "Black A.O.I.C.", "Black alone", "Black (", "Asian A.O.I.C.",
      "Asian alone", "Hispanic"};
  private static final String[] FIELDS = {
      null, "gini_all_races", "gini_white_alone", "gini_white", "gini_white_alone_not_hispanic",
      "gini_white_not_hispanic", "gini_black_aoic", "gini_black_alone", "gini_black",
      "gini_asian_aoic", "gini_asian_alone", "gini_hispanic"};

  @Override protected Pattern workbookLink() {
    return LINK;
  }

  @Override protected ArrayNode parseWorkbook(XSSFWorkbook workbook) {
    Sheet sheet = workbook.getSheetAt(0);
    for (int c = 0; c < HEADERS.length; c++) {
      requireHeader(sheet, HEADER_ROW, c, HEADERS[c]);
    }
    return yearRows(sheet, (row, node) -> {
      for (int c = 1; c < FIELDS.length; c++) {
        put(node, FIELDS[c], row.getCell(c), 3);
      }
    });
  }
}
