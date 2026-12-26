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
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Parses the USCIS "Number of Service-wide Forms" quarterly workbook into one row per
 * (fiscal_year, fiscal_quarter, benefit category, form number, form title).
 *
 * <p>Columns C-H are the quarter (received, approved, denied, total completions, pending,
 * processing time in months); columns I-L are the fiscal-year-to-date flows. The header is
 * verified and a mismatch fails the run. A quarter with no published workbook contributes no rows.
 */
public class UscisAllFormsTransformer implements StreamingResponseTransformer {

  static final String STEM = "quarterly_all_forms";
  private static final String[] HEADERS = {"forms received", "approved", "denied",
      "total completions", "pending", "processing time"};
  private static final String[] NAMES = {"forms_received", "approved", "denied",
      "total_completions", "pending", "processing_time_months", "fytd_forms_received",
      "fytd_approved", "fytd_denied", "fytd_total_completions"};
  /**
   * Form numbers USCIS lists. The workbooks append footnote numbers to some form numbers
   * ("N-40020", "I-5269"), so a code that is not itself a known form number is reduced to the
   * known form number it starts with when the rest is one or two footnote digits.
   */
  private static final Set<String> KNOWN_FORMS = new HashSet<>(Arrays.asList(
      "DS-230", "DS-230 (IV)", "G-325A", "I-102", "I-129", "I-129F", "I-130", "I-131", "I-140",
      "I-193", "I-290B", "I-360", "I-485", "I-526", "I-526E", "I-539", "I-589", "I-600",
      "I-601A", "I-730", "I-751", "I-765", "I-800", "I-817", "I-821", "I-821D", "I-824", "I-829",
      "I-870", "I-881", "I-899", "I-90", "I-914", "I-918", "I-924", "I-924A", "I-929", "I-941",
      "I-956", "I-956F", "I-956G", "I-956H", "I-956K", "N-336", "N-400", "N-565", "N-600",
      "N-648", "Legalization", "EOIR Adjustment", "Waivers"));
  private static final int MAX_HEADING_LENGTH = 60;
  private static final int FIRST_COL = 2;
  private static final int FYTD_FIRST_COL = 8;

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        "uscis_all_forms is a StreamingResponseTransformer; call fetchAndTransform");
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context) {
    Map<String, String> dims = context.getDimensionValues();
    String yearStr = dims != null ? dims.get("year") : null;
    if (yearStr == null || yearStr.isEmpty()) {
      throw new IllegalStateException("uscis_all_forms: year dimension missing");
    }
    int fiscalYear = Integer.parseInt(yearStr);
    List<Map<String, Object>> rows = new ArrayList<>();
    for (int quarter = 1; quarter <= 4; quarter++) {
      InputStream xlsx = UscisWorkbookSource.open("uscis_all_forms", STEM, context.getParameters(),
          fiscalYear, quarter);
      if (xlsx == null) {
        continue;
      }
      try (InputStream in = xlsx; XSSFWorkbook wb = new XSSFWorkbook(in)) {
        parseSheet(wb.getSheetAt(0), fiscalYear, quarter, rows);
      } catch (IOException e) {
        throw new RuntimeException("uscis_all_forms: cannot read FY" + fiscalYear + " Q" + quarter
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
      if (first.startsWith("category and form number")) {
        headerRow = r;
        break;
      }
    }
    if (headerRow < 0) {
      throw new IllegalStateException("uscis_all_forms: header row not found for " + where);
    }
    Row header = sheet.getRow(headerRow);
    for (int c = 0; c < HEADERS.length; c++) {
      String h = fmt.formatCellValue(header.getCell(FIRST_COL + c)).trim().toLowerCase();
      if (!h.startsWith(HEADERS[c])) {
        throw new IllegalStateException("uscis_all_forms: column " + (FIRST_COL + c)
            + " header is '" + h + "', expected '" + HEADERS[c] + "...' for " + where
            + " - workbook layout changed");
      }
    }
    for (int c = 0; c < 4; c++) {
      String h = fmt.formatCellValue(header.getCell(FYTD_FIRST_COL + c)).trim().toLowerCase();
      if (!h.startsWith(HEADERS[c])) {
        throw new IllegalStateException("uscis_all_forms: fiscal-year-to-date column "
            + (FYTD_FIRST_COL + c) + " header is '" + h + "', expected '" + HEADERS[c]
            + "...' for " + where + " - workbook layout changed");
      }
    }

    String category = null;
    int forms = 0;
    for (int r = headerRow + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      String code = fmt.formatCellValue(row.getCell(0)).trim();
      if (code.isEmpty() || code.equalsIgnoreCase("TOTAL")) {
        continue;
      }
      if (code.endsWith(":")) {
        // "Notes:", "Source:", "References:", "Table Key:" start the footnotes below the table
        break;
      }
      Cell received = row.getCell(FIRST_COL);
      boolean numeric = received != null && received.getCellType() == CellType.NUMERIC;
      if (!numeric && isHeadingOnly(row, fmt)) {
        if (code.length() > MAX_HEADING_LENGTH) {
          // the source and footnote lines below the table
          break;
        }
        category = code;
        continue;
      }
      if (!numeric && fmt.formatCellValue(row.getCell(1)).trim().isEmpty()) {
        throw new IllegalStateException("uscis_all_forms: row '" + code
            + "' is neither a category heading nor a titled form row for " + where);
      }
      if (category == null) {
        throw new IllegalStateException("uscis_all_forms: form '" + code
            + "' appears before any category heading for " + where);
      }
      Map<String, Object> o = new LinkedHashMap<>();
      o.put("fiscal_year", fiscalYear);
      o.put("fiscal_quarter", quarter);
      o.put("category", category);
      o.put("form_number", formNumber(code));
      String title = fmt.formatCellValue(row.getCell(1)).trim();
      o.put("form_title", title.isEmpty() ? null : title);
      for (int c = 0; c < NAMES.length; c++) {
        if (NAMES[c] == null) {
          continue;
        }
        Cell cell = row.getCell(FIRST_COL + c);
        Object value = null;
        if (cell != null && cell.getCellType() == CellType.NUMERIC) {
          value = NAMES[c].equals("processing_time_months")
              ? (Object) cell.getNumericCellValue() : (Object) Math.round(cell.getNumericCellValue());
        }
        o.put(NAMES[c], value);
      }
      out.add(o);
      forms++;
    }
    if (forms == 0) {
      throw new IllegalStateException("uscis_all_forms: no form rows parsed for " + where);
    }
  }

  static String formNumber(String code) {
    if (KNOWN_FORMS.contains(code)) {
      return code;
    }
    for (int digits = 1; digits <= 2; digits++) {
      if (code.length() > digits) {
        String base = code.substring(0, code.length() - digits);
        if (KNOWN_FORMS.contains(base)
            && code.substring(code.length() - digits).matches("\\d+")) {
          return base;
        }
      }
    }
    return code;
  }

  private static boolean isHeadingOnly(Row row, DataFormatter fmt) {
    for (int c = 1; c <= 12; c++) {
      if (!fmt.formatCellValue(row.getCell(c)).trim().isEmpty()) {
        return false;
      }
    }
    return true;
  }
}
