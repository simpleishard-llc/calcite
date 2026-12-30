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

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Table 1B, "Persons Obtaining Lawful Permanent Resident Status by Type and Major Class of
 * Admission", of every workbook of the OHSS Legal Immigration and Adjustment of Status Report. The
 * configured source URL is the report's page, which links one cumulative workbook per fiscal year.
 * Columns come in three groups (total, adjustments of status, new arrivals), each a year total
 * followed by the quarters published so far. Output is one row per fiscal year x admission type x
 * class.
 */
public class DhsLprQuarterlyByClassTransformer extends OhssLprTransformer {

  private static final Pattern WORKBOOK_LINK = Pattern.compile("href=\"(/[^\"]+\\.xlsx)\"");
  private static final Pattern TITLE_YEAR = Pattern.compile("FISCAL YEAR (20\\d\\d)");
  private static final Pattern QUARTER = Pattern.compile("Quarter ([1-4])");
  private static final String[] TYPES = {"total", "adjustment_of_status", "new_arrival"};

  @Override public String transform(String response, RequestContext context) {
    Set<String> links = new LinkedHashSet<>();
    Matcher m = WORKBOOK_LINK.matcher(response);
    while (m.find()) {
      links.add(HOST + m.group(1));
    }
    if (links.isEmpty()) {
      throw new IllegalStateException(
          "OHSS LPR quarterly: no workbook links on " + context.getUrl());
    }
    ArrayNode out = MAPPER.createArrayNode();
    Set<Integer> years = new HashSet<>();
    for (String url : links) {
      try {
        XSSFWorkbook workbook = openWorkbook(url);
        try {
          int year = parse(sheet(workbook, "Table 1B"), out);
          if (!years.add(year)) {
            throw new IllegalStateException("a second workbook for fiscal year " + year);
          }
          LOGGER.info("OHSS LPR quarterly: fiscal year {} from {}", year, url);
        } finally {
          workbook.close();
        }
      } catch (IOException | RuntimeException e) {
        throw new IllegalStateException("OHSS LPR quarterly: failed to read " + url, e);
      }
    }
    return out.toString();
  }

  /** Appends the sheet's rows to {@code out} and returns its fiscal year. */
  static int parse(Sheet sheet, ArrayNode out) {
    int fiscalYear = fiscalYear(sheet);
    int header = quarterHeader(sheet);
    List<int[]> groups = columnGroups(row(sheet, header));
    OhssAdmissionClasses[] classes = {
        new OhssAdmissionClasses(), new OhssAdmissionClasses(), new OhssAdmissionClasses()};
    int before = out.size();
    for (int r = header + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = row(sheet, r);
      String name = row == null ? null : label(row.getCell(0));
      // A second header row follows the quarter header in some years.
      if (name == null || "Type and class of admission".equals(name)) {
        continue;
      }
      // Footnotes follow the last row and carry no figures.
      if (!hasValues(row)) {
        break;
      }
      for (int g = 0; g < TYPES.length; g++) {
        int[] columns = groups.get(g);
        ObjectNode node = out.addObject();
        node.put("fiscal_year", fiscalYear);
        node.put("admission_type", TYPES[g]);
        classes[g].describe(name, node);
        put(node, "lpr_count", count(row, columns[0]));
        for (int q = 1; q <= 4; q++) {
          put(node, "quarter_" + q + "_count", columns[q] < 0 ? null : count(row, columns[q]));
        }
      }
    }
    if (out.size() == before) {
      throw new IllegalStateException("Table 1B: no rows parsed for fiscal year " + fiscalYear);
    }
    return fiscalYear;
  }

  private static int fiscalYear(Sheet sheet) {
    for (int r = 0; r <= sheet.getLastRowNum() && r < 8; r++) {
      Row row = row(sheet, r);
      String s = row == null ? null : text(row.getCell(0));
      Matcher m = s == null ? null : TITLE_YEAR.matcher(s);
      if (m != null && m.find()) {
        return Integer.parseInt(m.group(1));
      }
    }
    throw new IllegalStateException("Table 1B: no 'FISCAL YEAR nnnn' title");
  }

  private static int quarterHeader(Sheet sheet) {
    for (int r = 0; r <= sheet.getLastRowNum(); r++) {
      Row row = row(sheet, r);
      if (row != null && "Total".equals(text(row.getCell(1)))
          && "Quarter 1".equals(text(row.getCell(2)))) {
        return r;
      }
    }
    throw new IllegalStateException("Table 1B: no quarter header row");
  }

  /** For each admission type: {year total column, quarter 1..4 columns or -1}. */
  private static List<int[]> columnGroups(Row header) {
    List<int[]> groups = new ArrayList<>();
    for (int c = 1; c < header.getLastCellNum(); c++) {
      String s = text(header.getCell(c));
      if (s == null) {
        continue;
      }
      if ("Total".equals(s)) {
        groups.add(new int[] {c, -1, -1, -1, -1});
        continue;
      }
      Matcher quarter = QUARTER.matcher(s);
      if (!quarter.matches() || groups.isEmpty()) {
        throw new IllegalStateException("Table 1B: unexpected column header '" + s + "'");
      }
      groups.get(groups.size() - 1)[Integer.parseInt(quarter.group(1))] = c;
    }
    if (groups.size() != TYPES.length) {
      throw new IllegalStateException("Table 1B: expected 3 column groups, " + groups.size());
    }
    return groups;
  }
}
