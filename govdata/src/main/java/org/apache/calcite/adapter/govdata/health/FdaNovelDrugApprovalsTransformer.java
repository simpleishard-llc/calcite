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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.govdata.energy.EiaBulkXlsxTransformer;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Transforms FDA CDER's "Novel Drug Approvals" compilation workbook (new molecular entities and
 * new therapeutic biologics, 1985 on; one sheet, one row per approval) into
 * {@code health.fda_novel_drug_approvals} rows.
 *
 * <p>The workbook carries bare application numbers ({@code 20240}) and a separate NDA/BLA column;
 * they are joined into the {@code NDA020240} form {@code fda_drug_approvals} uses. Dates arrive as
 * Excel date serials in most rows and as {@code M/d/yyyy} text in others; both are read.
 * Columns are located by header text, and a missing required header fails the run rather than
 * shifting every later column.
 */
public class FdaNovelDrugApprovalsTransformer extends EiaBulkXlsxTransformer {

  private static final DateTimeFormatter TEXT_DATE = DateTimeFormatter.ofPattern("M/d/uuuu");

  @Override
  protected String parseWorkbook(XSSFWorkbook workbook, RequestContext context) {
    return parse(workbook.getSheetAt(0)).toString();
  }

  /** Rows of the compilation sheet. */
  ArrayNode parse(Sheet sheet) {
    Row header = sheet.getRow(0);
    if (header == null) {
      throw new IllegalStateException("FDA novel drug approvals: sheet has no header row");
    }
    Map<String, Integer> col = new HashMap<String, Integer>();
    for (Cell c : header) {
      String h = cellString(c);
      if (h != null) {
        col.put(h.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " "), c.getColumnIndex());
      }
    }
    ArrayNode result = MAPPER.createArrayNode();
    for (int r = 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row == null || text(row, col, "proprietary name") == null) {
        continue;
      }
      String kind = text(row, col, "nda/bla");
      if (kind == null) {
        throw new IllegalStateException("FDA novel drug approvals: row " + (r + 1)
            + " has no NDA/BLA value");
      }
      ObjectNode o = MAPPER.createObjectNode();
      String app1 = appNumber(kind, text(row, col, "application number(1)"), r);
      if (app1 == null) {
        throw new IllegalStateException("FDA novel drug approvals: row " + (r + 1)
            + " has no application number");
      }
      put(o, "application_number", app1);
      put(o, "application_type", kind.toUpperCase(Locale.ROOT));
      put(o, "application_number_2", appNumber(kind, text(row, col, "application number(2)"), r));
      put(o, "application_number_3", appNumber(kind, text(row, col, "application number(3)"), r));
      put(o, "proprietary_name", text(row, col, "proprietary name"));
      put(o, "active_ingredient", text(row, col, "active ingredient/moiety"));
      put(o, "applicant", text(row, col, "applicant"));
      for (int i = 1; i <= 3; i++) {
        put(o, "dosage_form_" + i, text(row, col, "dosage form(" + i + ")"));
        put(o, "route_of_administration_" + i,
            text(row, col, "route of administration(" + i + ")"));
      }
      LocalDate receipt = date(row, col, "fda receipt date", r);
      LocalDate approval = date(row, col, "fda approval date", r);
      put(o, "receipt_date", receipt == null ? null : receipt.toString());
      put(o, "approval_date", approval == null ? null : approval.toString());
      if (receipt != null && approval != null) {
        o.put("review_days", ChronoUnit.DAYS.between(receipt, approval));
      } else {
        o.putNull("review_days");
      }
      String year = text(row, col, "approval year");
      if (year == null) {
        o.putNull("approval_year");
      } else {
        o.put("approval_year", Integer.parseInt(year));
      }
      put(o, "abbreviated_indications", text(row, col, "abbreviated indication(s)"));
      put(o, "approved_uses", text(row, col, "approved use(s)"));
      String designation = text(row, col, "review designation");
      put(o, "review_designation", designation);
      if (designation == null) {
        o.putNull("review_priority");
      } else {
        o.put("review_priority",
            designation.toLowerCase(Locale.ROOT).startsWith("priority") ? "PRIORITY" : "STANDARD");
      }
      put(o, "orphan_drug_designation", text(row, col, "orphan drug designation"));
      put(o, "accelerated_approval", text(row, col, "accelerated approval"));
      put(o, "breakthrough_therapy_designation",
          text(row, col, "breakthrough therapy designation"));
      put(o, "fast_track_designation", text(row, col, "fast track designation"));
      put(o, "qualified_infectious_disease_product",
          text(row, col, "qualified infectious disease product"));
      put(o, "issued_priority_review_voucher", text(row, col, "issued a priority review voucher"));
      put(o, "redeemed_priority_review_voucher",
          text(row, col, "redeemed a priority review voucher"));
      put(o, "notes", text(row, col, "notes"));
      result.add(o);
    }
    if (result.size() == 0) {
      throw new IllegalStateException("FDA novel drug approvals: workbook has no data rows");
    }
    return result;
  }

  private static void put(ObjectNode o, String name, String value) {
    if (value == null) {
      o.putNull(name);
    } else {
      o.put(name, value);
    }
  }

  /** Trimmed text of the named column; null when blank. A header that is absent throws. */
  private String text(Row row, Map<String, Integer> col, String header) {
    Integer idx = col.get(header);
    if (idx == null) {
      throw new IllegalStateException("FDA novel drug approvals: header '" + header
          + "' not found in " + col.keySet());
    }
    String s = cellString(row.getCell(idx));
    if (s == null) {
      return null;
    }
    s = s.trim();
    return s.isEmpty() ? null : s;
  }

  /** {@code NDA020240}: type plus the number zero-padded to six digits. */
  private static String appNumber(String kind, String number, int rowIndex) {
    if (number == null) {
      return null;
    }
    if (!number.matches("\\d{1,6}")) {
      throw new IllegalStateException("FDA novel drug approvals: row " + (rowIndex + 1)
          + " application number '" + number + "' is not numeric");
    }
    return String.format(Locale.ROOT, "%s%06d", kind.toUpperCase(Locale.ROOT),
        Integer.parseInt(number));
  }

  private LocalDate date(Row row, Map<String, Integer> col, String header, int rowIndex) {
    Integer idx = col.get(header);
    if (idx == null) {
      throw new IllegalStateException("FDA novel drug approvals: header '" + header
          + "' not found in " + col.keySet());
    }
    Cell cell = row.getCell(idx);
    if (cell == null || cell.getCellType() == CellType.BLANK) {
      return null;
    }
    if (cell.getCellType() == CellType.NUMERIC) {
      return DateUtil.getLocalDateTime(cell.getNumericCellValue()).toLocalDate();
    }
    String s = text(row, col, header);
    if (s == null) {
      return null;
    }
    try {
      return LocalDate.parse(s, TEXT_DATE);
    } catch (java.time.format.DateTimeParseException e) {
      throw new IllegalStateException("FDA novel drug approvals: row " + (rowIndex + 1) + " "
          + header + " '" + s + "' is not a date", e);
    }
  }
}
