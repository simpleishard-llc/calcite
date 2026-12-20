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
import org.apache.calcite.adapter.govdata.energy.EiaBulkXlsxTransformer;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transforms the NCES School Pulse Panel (SPP) staffing workbooks into
 * {@code edu.spp_staffing_indicators} rows.
 *
 * <p>Two national workbooks are read: {@code StaffVac.xlsx} (staff vacancies, topic
 * {@code staff_vacancies}) and {@code Staffing.xlsx} (difficulty filling positions, topic
 * {@code hiring_difficulty}). Both share one layout (verified live 2026-12-20): an "About" sheet,
 * one sheet per reporting group (All Schools, Poverty, Percent Students of Color, School Level,
 * Region, Locale, School Size) and one averages sheet. Each data sheet has a header row starting
 * with "Most Recent Month", then columns {@code <Mon><YY> Pct}, {@code <Mon><YY> SE} and
 * {@code <Mon><YY> Flag} per survey month. The wide months are unpivoted into one row per
 * (topic, group, subgroup, variable, category, month). A month whose value is the source's
 * "&mdash;" (question not asked that month) produces no row.
 */
public class SppStaffingTransformer extends EiaBulkXlsxTransformer {

  static final String BASE = "https://nces.ed.gov/surveys/spp/docs/release/";

  private static final Pattern PCT_HEADER = Pattern.compile("^([A-Z][a-z]{2})(\\d{2}) Pct$");

  private static final String[] MONTHS = {
      "jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec"
  };

  /** Topic -> workbook file, in the order rows are emitted. */
  private static final Map<String, String> WORKBOOKS = new LinkedHashMap<String, String>();
  static {
    WORKBOOKS.put("staff_vacancies", "StaffVac.xlsx");
    WORKBOOKS.put("hiring_difficulty", "Staffing.xlsx");
  }

  @Override
  public String transform(String response, RequestContext context) {
    ArrayNode result = MAPPER.createArrayNode();
    for (Map.Entry<String, String> wb : WORKBOOKS.entrySet()) {
      String url = BASE + wb.getValue();
      try {
        XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(downloadBytes(url)));
        try {
          parseTopic(workbook, wb.getKey(), result);
        } finally {
          workbook.close();
        }
      } catch (Exception e) {
        throw new RuntimeException("NCES SPP staffing: failed to read " + url, e);
      }
    }
    return result.toString();
  }

  @Override
  protected String parseWorkbook(XSSFWorkbook workbook, RequestContext context) {
    throw new UnsupportedOperationException("transform() reads both workbooks itself");
  }

  private void parseTopic(XSSFWorkbook workbook, String topic, ArrayNode result) {
    int emitted = 0;
    for (Sheet sheet : workbook) {
      if ("About".equals(sheet.getSheetName())) {
        continue;
      }
      emitted += parseSheet(sheet, topic, result);
    }
    if (emitted == 0) {
      throw new IllegalStateException(
          "NCES SPP " + topic + ": parsed zero rows — workbook layout may have changed");
    }
  }

  private int parseSheet(Sheet sheet, String topic, ArrayNode result) {
    boolean average = sheet.getSheetName().endsWith("Avg") || sheet.getSheetName().endsWith("average");
    String group = groupName(sheet.getSheetName(), average);
    Map<String, Integer> col = null;
    Map<String, int[]> months = new LinkedHashMap<String, int[]>();
    int emitted = 0;
    for (Row row : sheet) {
      if (col == null) {
        if ("Most Recent Month".equals(cellString(row.getCell(0)))) {
          col = new HashMap<String, Integer>();
          for (Cell c : row) {
            String h = cellString(c);
            if (h != null) {
              col.put(h.trim(), c.getColumnIndex());
              Matcher m = PCT_HEADER.matcher(h.trim());
              if (m.matches()) {
                String stem = m.group(1) + m.group(2);
                Integer se = null;
                Integer flag = null;
                for (Cell c2 : row) {
                  String h2 = cellString(c2);
                  if (h2 == null) {
                    continue;
                  }
                  if ((stem + " SE").equals(h2.trim())) {
                    se = c2.getColumnIndex();
                  } else if ((stem + " Flag").equals(h2.trim())) {
                    flag = c2.getColumnIndex();
                  }
                }
                months.put(stem, new int[] {c.getColumnIndex(), se == null ? -1 : se,
                    flag == null ? -1 : flag});
              }
            }
          }
          requireColumns(sheet, col);
          if (months.isEmpty()) {
            throw new IllegalStateException("NCES SPP sheet '" + sheet.getSheetName()
                + "': no '<Mon><YY> Pct' columns");
          }
        }
        continue;
      }
      String varName = cellString(row.getCell(col.get("VarName")));
      if (varName == null || varName.trim().isEmpty()) {
        continue;
      }
      for (Map.Entry<String, int[]> mo : months.entrySet()) {
        int[] idx = mo.getValue();
        Cell pct = row.getCell(idx[0]);
        String raw = cellString(pct);
        if (raw == null || raw.trim().isEmpty() || "\u2014".equals(raw.trim())) {
          continue;
        }
        ObjectNode out = result.addObject();
        out.put("topic", topic);
        out.put("survey_month", parseMonth(mo.getKey()).toString());
        out.put("reporting_group", group);
        out.put("subgroup", clean(cellString(row.getCell(col.get("Subgroup")))));
        out.put("var_name", varName.trim());
        out.put("description", clean(cellString(row.getCell(col.get("Description")))));
        out.put("category", clean(cellString(row.getCell(col.get("Category")))));
        out.put("respondents", clean(cellString(row.getCell(col.get("Respondents")))));
        out.put("value_type", average ? "average" : "percent");
        Double v = cellDouble(pct);
        if (v == null) {
          out.putNull("value");
        } else {
          out.put("value", v);
        }
        Double se = idx[1] < 0 ? null : cellDouble(row.getCell(idx[1]));
        if (se == null) {
          out.putNull("std_error");
        } else {
          out.put("std_error", se);
        }
        // A non-numeric estimate cell carries NCES's own suppression symbol ('‡', '†', '#');
        // otherwise the month's Flag column holds the CV caution mark.
        String flag = v == null ? raw.trim()
            : idx[2] < 0 ? null : clean(cellString(row.getCell(idx[2])));
        if (flag == null) {
          out.putNull("flag");
        } else {
          out.put("flag", flag);
        }
        emitted++;
      }
    }
    if (col == null) {
      throw new IllegalStateException(
          "NCES SPP sheet '" + sheet.getSheetName() + "': no 'Most Recent Month' header row");
    }
    return emitted;
  }

  private static void requireColumns(Sheet sheet, Map<String, Integer> col) {
    for (String name : new String[] {"Subgroup", "VarName", "Respondents", "Description",
        "Category"}) {
      if (!col.containsKey(name)) {
        throw new IllegalStateException(
            "NCES SPP sheet '" + sheet.getSheetName() + "': missing column '" + name + "'");
      }
    }
  }

  static String groupName(String sheetName, boolean average) {
    if (average) {
      return "averages";
    }
    return sheetName.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
  }

  static LocalDate parseMonth(String stem) {
    String abbr = stem.substring(0, 3).toLowerCase(Locale.ROOT);
    for (int i = 0; i < MONTHS.length; i++) {
      if (MONTHS[i].equals(abbr)) {
        return LocalDate.of(2000 + Integer.parseInt(stem.substring(3)), i + 1, 1);
      }
    }
    throw new IllegalStateException("NCES SPP: unrecognized month '" + stem + "'");
  }

  private static String clean(String s) {
    if (s == null) {
      return null;
    }
    String t = s.replaceAll("\\s+", " ").trim();
    return t.isEmpty() ? null : t;
  }
}
