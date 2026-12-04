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

import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Cell reading shared by the OHSS lawful permanent resident (LPR) tables. Unlike the enforcement
 * workbook, any value this class does not recognise is an error rather than NULL.
 */
public abstract class OhssLprTransformer extends OhssXlsxTransformer {

  private static final Pattern WHOLE_NUMBER = Pattern.compile("\\d+");
  private static final Pattern YEAR = Pattern.compile("(?:19|20)\\d\\d");
  /** A footnote marker, which OHSS sets directly after a word or at the end of a label. */
  private static final Pattern FOOTNOTE = Pattern.compile("(?<=[a-z])\\d+|\\s+\\d$");

  /** A row label without its footnote marker. */
  protected static String label(Cell cell) {
    String s = text(cell);
    if (s == null) {
      return null;
    }
    return FOOTNOTE.matcher(s).replaceAll("").replaceAll("\\s+", " ").trim();
  }

  /**
   * A count of persons. "D" is OHSS's marker for a value withheld to limit disclosure (NULL), and
   * "-" its marker for zero.
   *
   * @throws IllegalStateException for a blank cell or any other text
   */
  protected static Long count(Row row, int column) {
    Cell cell = row.getCell(column);
    if (cell != null && cell.getCellType() == CellType.NUMERIC) {
      return Long.valueOf(Math.round(cell.getNumericCellValue()));
    }
    String s = text(cell);
    if ("D".equals(s)) {
      return null;
    }
    if ("-".equals(s)) {
      return Long.valueOf(0L);
    }
    if (s != null && WHOLE_NUMBER.matcher(s).matches()) {
      return Long.valueOf(s);
    }
    throw new IllegalStateException("sheet '" + row.getSheet().getSheetName() + "' row "
        + (row.getRowNum() + 1) + " column " + (column + 1) + ": unreadable count '" + s + "'");
  }

  /** Whether the row has anything in its first value column. */
  protected static boolean hasValues(Row row) {
    return text(row.getCell(1)) != null;
  }

  /** The index of the first row whose first cell is {@code heading}. */
  protected static int headerRow(Sheet sheet, String heading) {
    for (int r = 0; r <= sheet.getLastRowNum(); r++) {
      Row row = row(sheet, r);
      if (row != null && heading.equals(label(row.getCell(0)))) {
        return r;
      }
    }
    throw new IllegalStateException(
        "sheet '" + sheet.getSheetName() + "' has no '" + heading + "' header row");
  }

  /** The {fiscal year, column} pairs of a table whose header row lists one year per column. */
  protected static List<int[]> yearColumns(Sheet sheet, int headerIndex) {
    Row header = row(sheet, headerIndex);
    List<int[]> years = new ArrayList<>();
    for (int c = 1; c < header.getLastCellNum(); c++) {
      String s = text(header.getCell(c));
      if (s == null) {
        continue;
      }
      if (!YEAR.matcher(s).matches()) {
        throw new IllegalStateException(
            "sheet '" + sheet.getSheetName() + "': header '" + s + "' is not a fiscal year");
      }
      years.add(new int[] {Integer.parseInt(s), c});
    }
    if (years.isEmpty()) {
      throw new IllegalStateException(
          "sheet '" + sheet.getSheetName() + "' has no fiscal-year columns");
    }
    return years;
  }
}
