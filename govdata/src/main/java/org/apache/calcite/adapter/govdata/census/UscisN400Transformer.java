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
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parses the USCIS quarterly Form N-400 (Application for Naturalization) performance workbooks
 * into one row per (fiscal_year, fiscal_quarter, field office, category).
 *
 * <p>The workbook lists USCIS field offices grouped under state-name rows. Each office has
 * Receipt / Approved / Denied / Pending counts for three categories: Naturalization,
 * Naturalization (Military) and Total. The layout is verified against the header rows and a
 * mismatch fails the run. A quarter with no published workbook contributes no rows.
 */
public class UscisN400Transformer implements StreamingResponseTransformer {

  static final String STEM = "n400_performance_data";
  private static final String[] CATEGORIES = {"Naturalization", "Naturalization (Military)",
      "Total"};
  private static final int FIRST_COUNT_COL = 2;
  private static final int COLS_PER_CATEGORY = 4;
  private static final String[] COUNT_HEADERS = {"applications received", "approved", "denied",
      "pending"};
  private static final String[] COUNT_NAMES = {"receipts", "approvals", "denials", "pending"};

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        "uscis_n400 is a StreamingResponseTransformer; call fetchAndTransform");
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context) {
    Map<String, String> dims = context.getDimensionValues();
    String yearStr = dims != null ? dims.get("year") : null;
    if (yearStr == null || yearStr.isEmpty()) {
      throw new IllegalStateException("uscis_n400: year dimension missing");
    }
    int fiscalYear = Integer.parseInt(yearStr);
    List<Map<String, Object>> rows = new ArrayList<>();
    for (int quarter = 1; quarter <= 4; quarter++) {
      InputStream xlsx = UscisWorkbookSource.open("uscis_n400", STEM, context.getParameters(),
          fiscalYear, quarter);
      if (xlsx == null) {
        continue;
      }
      try (InputStream in = xlsx; XSSFWorkbook wb = new XSSFWorkbook(in)) {
        parseSheet(wb.getSheetAt(0), fiscalYear, quarter, rows);
      } catch (IOException e) {
        throw new RuntimeException("uscis_n400: cannot read FY" + fiscalYear + " Q" + quarter
            + " workbook", e);
      }
    }
    return rows.iterator();
  }

  static void parseSheet(Sheet sheet, int fiscalYear, int quarter, List<Map<String, Object>> out) {
    DataFormatter fmt = new DataFormatter();
    String where = "FY" + fiscalYear + " Q" + quarter;
    int headerRow = -1;
    for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 12); r++) {
      Row row = sheet.getRow(r);
      String first = row == null ? "" : fmt.formatCellValue(row.getCell(0)).trim().toLowerCase();
      if (first.startsWith("field office by state")) {
        headerRow = r;
        break;
      }
    }
    if (headerRow < 1) {
      throw new IllegalStateException("uscis_n400: header row not found for " + where);
    }
    Row groups = sheet.getRow(headerRow - 1);
    Row header = sheet.getRow(headerRow);
    for (int i = 0; i < CATEGORIES.length; i++) {
      String label = groups == null ? ""
          : fmt.formatCellValue(groups.getCell(FIRST_COUNT_COL + i * COLS_PER_CATEGORY)).trim();
      if (!label.toLowerCase().startsWith(CATEGORIES[i].toLowerCase())) {
        throw new IllegalStateException("uscis_n400: category group " + i + " header is '" + label
            + "', expected '" + CATEGORIES[i] + "' for " + where + " - workbook layout changed");
      }
    }
    for (int c = 0; c < CATEGORIES.length * COLS_PER_CATEGORY; c++) {
      String h = fmt.formatCellValue(header.getCell(FIRST_COUNT_COL + c)).trim().toLowerCase();
      if (!h.startsWith(COUNT_HEADERS[c % COLS_PER_CATEGORY])) {
        throw new IllegalStateException("uscis_n400: column " + (FIRST_COUNT_COL + c)
            + " header is '" + h + "', expected '" + COUNT_HEADERS[c % COLS_PER_CATEGORY]
            + "...' for " + where + " - workbook layout changed");
      }
    }

    String state = null;
    int offices = 0;
    for (int r = headerRow + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      String name = fmt.formatCellValue(row.getCell(0)).trim();
      String code = fmt.formatCellValue(row.getCell(1)).trim();
      if (name.isEmpty()) {
        continue;
      }
      if (name.equalsIgnoreCase("Source:")) {
        break;
      }
      if (code.isEmpty()) {
        // a state-name row (its count cells are blank) or the TOTAL row
        if (name.equalsIgnoreCase("TOTAL")) {
          state = null;
        } else {
          state = name;
        }
        continue;
      }
      if (state == null) {
        throw new IllegalStateException("uscis_n400: field office '" + name
            + "' appears before any state row for " + where);
      }
      for (int i = 0; i < CATEGORIES.length; i++) {
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("fiscal_year", fiscalYear);
        o.put("fiscal_quarter", quarter);
        o.put("state", state);
        o.put("field_office", name);
        o.put("field_office_code", code);
        o.put("category", CATEGORIES[i]);
        int base = FIRST_COUNT_COL + i * COLS_PER_CATEGORY;
        for (int k = 0; k < COUNT_NAMES.length; k++) {
          o.put(COUNT_NAMES[k], count(row.getCell(base + k)));
        }
        out.add(o);
      }
      offices++;
    }
    if (offices == 0) {
      throw new IllegalStateException("uscis_n400: no field office rows parsed for " + where);
    }
  }

  /** The count, or null for a suppressed cell (USCIS marks small counts "D"). */
  private static Object count(Cell cell) {
    if (cell != null && cell.getCellType() == CellType.NUMERIC) {
      return (long) cell.getNumericCellValue();
    }
    return null;
  }
}
