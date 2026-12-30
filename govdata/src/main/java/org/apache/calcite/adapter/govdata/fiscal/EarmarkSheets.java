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
package org.apache.calcite.adapter.govdata.fiscal;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Reads the single-sheet earmark workbooks published by the House Committee on Appropriations.
 * The header row must match the expected one exactly, so a changed layout fails the run.
 */
final class EarmarkSheets {

  private static final Pattern STATE_CODE = Pattern.compile("[A-Z]{2}");

  private EarmarkSheets() {
  }

  /** One data row: the 1-based sheet row it was read from and its cells as text. */
  static final class SheetRow {
    final int rowNumber;
    final String[] cells;

    SheetRow(int rowNumber, String[] cells) {
      this.rowNumber = rowNumber;
      this.cells = cells;
    }
  }

  /** Reads every non-empty data row of the first sheet; blank cells are null. */
  static List<SheetRow> read(byte[] xlsx, List<String> expectedHeader, String source)
      throws IOException {
    try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(xlsx))) {
      Sheet sheet = wb.getSheetAt(0);
      Row header = sheet.getRow(0);
      for (int c = 0; c < expectedHeader.size(); c++) {
        String actual = header == null ? null : text(header.getCell(c));
        if (!expectedHeader.get(c).equals(actual)) {
          throw new IOException(source + ": column " + (c + 1) + " header is '" + actual
              + "', expected '" + expectedHeader.get(c) + "'");
        }
      }
      List<SheetRow> rows = new ArrayList<SheetRow>();
      for (int r = 1; r <= sheet.getLastRowNum(); r++) {
        Row row = sheet.getRow(r);
        if (row == null) {
          continue;
        }
        String[] cells = new String[expectedHeader.size()];
        boolean any = false;
        for (int c = 0; c < cells.length; c++) {
          cells[c] = text(row.getCell(c));
          any |= cells[c] != null;
        }
        if (any) {
          rows.add(new SheetRow(r + 1, cells));
        }
      }
      if (rows.isEmpty()) {
        throw new IOException(source + ": no data rows");
      }
      return rows;
    }
  }

  private static String text(Cell cell) throws IOException {
    if (cell == null || cell.getCellType() == CellType.BLANK) {
      return null;
    }
    // A few cells are formulas (member-page hyperlinks, an amount typed as a sum); the workbook
    // stores each one's computed result, which is what the committee displays.
    CellType type = cell.getCellType() == CellType.FORMULA
        ? cell.getCachedFormulaResultType() : cell.getCellType();
    if (type == CellType.NUMERIC) {
      return BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
    }
    if (type != CellType.STRING) {
      throw new IOException("Unexpected " + type + " cell at " + cell.getAddress());
    }
    return clean(cell.getStringCellValue());
  }

  /** Collapses runs of whitespace, including non-breaking spaces; empty becomes null. */
  static String clean(String value) {
    String s = value.replace(' ', ' ').replaceAll("\\s+", " ").trim();
    return s.isEmpty() ? null : s;
  }

  /** A dollar amount that every row must carry. */
  static double amount(String value, String where) throws IOException {
    if (value == null) {
      throw new IOException(where + ": blank amount");
    }
    try {
      return Double.parseDouble(value.replace(",", "").replace("$", "").trim());
    } catch (NumberFormatException e) {
      throw new IOException(where + ": unparseable amount '" + value + "'", e);
    }
  }

  /** The value when it is exactly a two-letter postal code, otherwise null. */
  static String stateCode(String value) {
    return value != null && STATE_CODE.matcher(value).matches() ? value : null;
  }
}
