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
package org.apache.calcite.adapter.govdata.edu;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.Month;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses Federal Student Aid's "Nonpayment Rates by Institution" workbook (nonpayment-rates.xlsx)
 * into one row per school. Layout verified live 2026-12-29: sheet "School-Level Nonpayment Rates",
 * row 0 the title ending "(as of Month YYYY)", row 2 the headers (OPE ID, School Name, School Type,
 * State, Total Borrowers Evaluated, Nonpayment Rate), data from row 3.
 *
 * <p>FSA redacts small cells: borrower counts are rounded to the nearest 100 and shown as text
 * ("&lt;100") when below that, and the rate is text ("Not Calculated", "&lt;10%") when a numeric
 * value could reveal a count under 10. Numeric cells become numbers; text cells become null in the
 * numeric column and are kept verbatim in the matching _label column.
 */
public class FsaNonpaymentRatesTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String SHEET = "School-Level Nonpayment Rates";
  private static final int TITLE_ROW = 0;
  private static final int HEADER_ROW = 2;
  private static final Pattern AS_OF = Pattern.compile("\\(as of ([A-Za-z]+) (\\d{4})\\)");
  private static final String[] HEADERS = {
      "OPE ID", "School Name", "School Type", "State", "Total Borrowers Evaluated",
      "Nonpayment Rate"};

  @Override
  public String transform(String response, RequestContext context) {
    // The response body is binary corrupted by text decoding — ignore it and re-download.
    String url = context.getUrl();
    try {
      byte[] bytes = FsaLoanPortfolioTransformer.download(url);
      try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
        Sheet sheet = workbook.getSheet(SHEET);
        if (sheet == null) {
          throw new IllegalStateException("sheet '" + SHEET + "' not found — layout may have changed");
        }
        return parse(sheet).toString();
      }
    } catch (Exception e) {
      throw new RuntimeException("FSA nonpayment rates workbook: failed to parse from " + url, e);
    }
  }

  static ArrayNode parse(Sheet sheet) {
    Row title = sheet.getRow(TITLE_ROW);
    String asOfText = title == null ? "" : text(title.getCell(0));
    Matcher m = AS_OF.matcher(asOfText);
    if (!m.find()) {
      throw new IllegalStateException("title row has no '(as of Month YYYY)': '" + asOfText + "'");
    }
    Month month = Month.valueOf(m.group(1).toUpperCase(Locale.ROOT));
    String asOf = LocalDate.of(Integer.parseInt(m.group(2)), month, 1).toString();

    Row header = sheet.getRow(HEADER_ROW);
    for (int c = 0; c < HEADERS.length; c++) {
      String got = header == null ? "" : text(header.getCell(c));
      if (!HEADERS[c].equals(got)) {
        throw new IllegalStateException("header column " + c + " is '" + got + "', expected '"
            + HEADERS[c] + "' — layout may have changed");
      }
    }

    ArrayNode result = MAPPER.createArrayNode();
    for (int r = HEADER_ROW + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      String opeId = text(row.getCell(0));
      if (opeId.isEmpty()) {
        continue;
      }
      ObjectNode out = MAPPER.createObjectNode();
      out.put("as_of_date", asOf);
      out.put("ope_id", opeId);
      out.put("school_name", text(row.getCell(1)));
      out.put("school_type", text(row.getCell(2)));
      out.put("state", text(row.getCell(3)));
      putNumberOrLabel(out, row.getCell(4), "borrowers_evaluated", "borrowers_evaluated_label");
      putNumberOrLabel(out, row.getCell(5), "nonpayment_rate", "nonpayment_rate_label");
      result.add(out);
    }
    if (result.size() == 0) {
      throw new IllegalStateException("parsed zero rows — layout may have changed");
    }
    return result;
  }

  private static void putNumberOrLabel(ObjectNode out, Cell cell, String numField,
      String labelField) {
    if (cell != null && cell.getCellType() == CellType.NUMERIC) {
      double v = cell.getNumericCellValue();
      if ("borrowers_evaluated".equals(numField)) {
        out.put(numField, Math.round(v));
      } else {
        out.put(numField, v);
      }
      out.putNull(labelField);
    } else {
      out.putNull(numField);
      String label = text(cell);
      if (label.isEmpty()) {
        throw new IllegalStateException("blank " + numField + " cell at row "
            + (cell == null ? "?" : String.valueOf(cell.getRowIndex() + 1)));
      }
      out.put(labelField, label);
    }
  }

  private static String text(Cell cell) {
    if (cell == null || cell.getCellType() != CellType.STRING) {
      return "";
    }
    return cell.getStringCellValue().trim();
  }
}
