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
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFRichTextString;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Parses the USCIS quarterly "Number of Service-wide Forms by Quarter, Form Status, and
 * Processing Time" workbooks (all application and petition form types) into one row per
 * (fiscal year, fiscal quarter, report line), including the service-wide TOTAL line.
 *
 * <p>USCIS publishes one workbook per fiscal quarter under the {@code data/} or {@code reports/}
 * folder with an irregular revision suffix, and only the newest quarter is linked from its index
 * page, so each quarter is located by probing, highest revision first, through the headed browser
 * session ({@link UscisBrowserSession}). A quarter for which no file exists is not yet published
 * and contributes no rows.
 *
 * <p>Footnote markers are superscript runs inside the label cells and are removed. Count cells
 * holding {@code D} (disclosure standards not met), {@code H} (withheld so a {@code D} value
 * cannot be deduced) or {@code N/A} become NULL and are named in {@code withheld_values}. The
 * title period, column headers and every cell value are checked, and anything unexpected fails
 * the run.
 */
public class UscisAllFormsTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(UscisAllFormsTransformer.class);

  private static final String BASE_URL = "https://www.uscis.gov/sites/default/files/document/";
  private static final String[] FOLDERS = {"data", "reports"};
  private static final String[] SUFFIXES = {"_v3", "_v2", "_v1", ""};

  /** Columns C..M of the report: output column and the header it must carry. */
  private static final String[][] VALUE_COLUMNS = {
      {"forms_received", "forms received"},
      {"approved", "approved"},
      {"denied", "denied"},
      {"total_completions", "total completions"},
      {"pending", "pending"},
      {"processing_time_months", "processing time"},
      {"ytd_forms_received", "forms received"},
      {"ytd_approved", "approved"},
      {"ytd_denied", "denied"},
      {"ytd_total_completions", "total completions"},
      // Column M repeats the end-of-period pending count and is not emitted.
      {null, "pending"}};
  private static final int FIRST_VALUE_COL = 2;
  private static final String PROCESSING_TIME = "processing_time_months";
  private static final String TOTAL = "TOTAL";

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
      InputStream xlsx = locate(context.getParameters(), fiscalYear, quarter);
      if (xlsx == null) {
        LOGGER.info("uscis_all_forms: FY{} Q{} workbook not published", fiscalYear, quarter);
        continue;
      }
      try (InputStream in = xlsx; XSSFWorkbook wb = new XSSFWorkbook(in)) {
        rows.addAll(parseSheet(wb.getSheetAt(0), fiscalYear, quarter));
      } catch (IOException e) {
        throw new RuntimeException("uscis_all_forms: cannot read FY" + fiscalYear + " Q" + quarter
            + " workbook", e);
      }
    }
    return rows.iterator();
  }

  private static InputStream locate(Map<String, String> settings, int fiscalYear, int quarter) {
    for (String suffix : SUFFIXES) {
      for (String folder : FOLDERS) {
        String url = workbookUrl(folder, fiscalYear, quarter, suffix);
        InputStream xlsx = UscisBrowserSession.fetch(settings, url);
        if (xlsx != null) {
          LOGGER.info("uscis_all_forms: FY{} Q{} workbook served from {}", fiscalYear, quarter,
              url);
          return xlsx;
        }
      }
    }
    return null;
  }

  static String workbookUrl(String folder, int fiscalYear, int quarter, String suffix) {
    return BASE_URL + folder + "/"
        + String.format(Locale.ROOT, "quarterly_all_forms_fy%d_q%d%s.xlsx", fiscalYear, quarter,
            suffix);
  }

  /** The last day of the federal fiscal quarter as the report title writes it. */
  static String periodEnd(int fiscalYear, int quarter) {
    switch (quarter) {
    case 1:
      return "December 31, " + (fiscalYear - 1);
    case 2:
      return "March 31, " + fiscalYear;
    case 3:
      return "June 30, " + fiscalYear;
    case 4:
      return "September 30, " + fiscalYear;
    default:
      throw new IllegalArgumentException("uscis_all_forms: no such quarter: " + quarter);
    }
  }

  static List<Map<String, Object>> parseSheet(Sheet sheet, int fiscalYear, int quarter) {
    String where = "FY" + fiscalYear + " Q" + quarter;
    int headerRow = -1;
    boolean periodSeen = false;
    for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 10); r++) {
      String first = label(sheet.getRow(r), 0);
      if (first.endsWith(periodEnd(fiscalYear, quarter))) {
        periodSeen = true;
      }
      if (first.toLowerCase(Locale.ROOT).startsWith("category and form")) {
        headerRow = r;
        break;
      }
    }
    if (headerRow < 0) {
      throw new IllegalStateException("uscis_all_forms: header row not found for " + where);
    }
    if (!periodSeen) {
      throw new IllegalStateException("uscis_all_forms: workbook for " + where
          + " does not state a period ending " + periodEnd(fiscalYear, quarter));
    }
    Row header = sheet.getRow(headerRow);
    for (int i = 0; i < VALUE_COLUMNS.length; i++) {
      String h = label(header, FIRST_VALUE_COL + i);
      if (!h.toLowerCase(Locale.ROOT).startsWith(VALUE_COLUMNS[i][1])) {
        throw new IllegalStateException("uscis_all_forms: column " + (FIRST_VALUE_COL + i)
            + " header is '" + h + "', expected '" + VALUE_COLUMNS[i][1] + "' for " + where
            + " — workbook layout changed");
      }
    }

    List<Map<String, Object>> rows = new ArrayList<>();
    String section = null;
    boolean keySeen = false;
    for (int r = headerRow + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      String formNumber = label(row, 0);
      if (formNumber.startsWith("Table Key")) {
        keySeen = true;
        break;
      }
      if (!hasValues(row)) {
        if (!formNumber.isEmpty()) {
          section = formNumber;
        }
        continue;
      }
      boolean total = TOTAL.equals(formNumber);
      if (formNumber.isEmpty() || (!total && section == null)) {
        throw new IllegalStateException("uscis_all_forms: data row " + (r + 1)
            + " has no form number or section for " + where);
      }
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("fiscal_quarter", quarter);
      out.put("line_number", rows.size() + 1);
      out.put("form_category", total ? TOTAL : section);
      out.put("form_number", formNumber);
      String title = label(row, 1);
      out.put("form_title", title.isEmpty() ? null : title);
      StringBuilder withheld = new StringBuilder();
      for (int i = 0; i < VALUE_COLUMNS.length; i++) {
        String name = VALUE_COLUMNS[i][0];
        if (name == null) {
          continue;
        }
        Cell cell = row.getCell(FIRST_VALUE_COL + i);
        if (cell != null && cell.getCellType() == CellType.NUMERIC) {
          double v = cell.getNumericCellValue();
          // Some counts are stored unrounded and displayed as whole forms.
          out.put(name, PROCESSING_TIME.equals(name)
              ? (Object) (Math.round(v * 10) / 10.0) : (Object) Math.round(v));
          continue;
        }
        String marker = label(row, FIRST_VALUE_COL + i);
        if (!"D".equals(marker) && !"H".equals(marker) && !"N/A".equals(marker)) {
          throw new IllegalStateException("uscis_all_forms: unrecognised value '" + marker
              + "' in row " + (r + 1) + " column " + name + " for " + where);
        }
        out.put(name, null);
        if (withheld.length() > 0) {
          withheld.append(';');
        }
        withheld.append(name).append('=').append(marker);
      }
      out.put("withheld_values", withheld.length() == 0 ? null : withheld.toString());
      rows.add(out);
    }
    if (!keySeen) {
      throw new IllegalStateException("uscis_all_forms: end of table ('Table Key') not found for "
          + where);
    }
    if (rows.isEmpty() || !TOTAL.equals(rows.get(0).get("form_number"))) {
      throw new IllegalStateException("uscis_all_forms: service-wide TOTAL line not found for "
          + where);
    }
    return rows;
  }

  private static boolean hasValues(Row row) {
    if (row == null) {
      return false;
    }
    for (int i = 0; i < VALUE_COLUMNS.length; i++) {
      if (!label(row, FIRST_VALUE_COL + i).isEmpty()) {
        return true;
      }
    }
    return false;
  }

  /** The cell's text without superscript footnote markers, whitespace collapsed. */
  private static String label(Row row, int col) {
    Cell cell = row == null ? null : row.getCell(col);
    if (cell == null || cell.getCellType() == CellType.BLANK) {
      return "";
    }
    if (cell.getCellType() == CellType.NUMERIC) {
      return Double.toString(cell.getNumericCellValue());
    }
    XSSFRichTextString rich = (XSSFRichTextString) cell.getRichStringCellValue();
    String text = rich.getString();
    StringBuilder kept = new StringBuilder(text);
    for (int i = rich.numFormattingRuns() - 1; i >= 0; i--) {
      XSSFFont font = (XSSFFont) rich.getFontOfFormattingRun(i);
      if (font != null && font.getTypeOffset() == Font.SS_SUPER) {
        int start = rich.getIndexOfFormattingRun(i);
        kept.delete(start, start + rich.getLengthOfFormattingRun(i));
      }
    }
    return kept.toString().replace(' ', ' ').replaceAll("\\s+", " ").trim();
  }
}
