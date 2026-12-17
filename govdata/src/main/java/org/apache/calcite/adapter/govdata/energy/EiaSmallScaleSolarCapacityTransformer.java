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
package org.apache.calcite.adapter.govdata.energy;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Electric Power Monthly Table 6.1.B: estimated net summer small-scale solar photovoltaic
 * capacity (MW) by sector. The sheet holds an "Annual Totals" block (year-end values from 2016)
 * followed by one "Year YYYY" block of twelve monthly rows for each of the latest years. For the
 * requested year this emits the monthly rows when a monthly block exists and otherwise the
 * year-end (December) value from the annual block.
 */
public class EiaSmallScaleSolarCapacityTransformer extends EiaBulkXlsxTransformer {

  private static final List<String> SECTORS =
      Arrays.asList("residential", "commercial", "industrial", "total");
  private static final List<String> MONTHS = Arrays.asList(
      "jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec");

  @Override
  protected String parseWorkbook(XSSFWorkbook workbook, RequestContext context) {
    int year = Integer.parseInt(context.getDimensionValues().get("effective_year"));
    Sheet sheet = workbook.getSheetAt(0);

    int headerRow = -1;
    for (int r = 0; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row != null && "Period".equals(cellString(row.getCell(0)))) {
        headerRow = r;
        break;
      }
    }
    if (headerRow < 0) {
      throw new IllegalStateException("EIA table 6.1.B: no 'Period' header row; layout changed");
    }
    Row header = sheet.getRow(headerRow);
    for (int c = 0; c < SECTORS.size(); c++) {
      String name = cellString(header.getCell(c + 1));
      if (name == null || !name.trim().toLowerCase(Locale.ROOT).equals(SECTORS.get(c))) {
        throw new IllegalStateException(
            "EIA table 6.1.B: column " + (c + 1) + " is '" + name + "', expected "
                + SECTORS.get(c));
      }
    }

    ArrayNode monthly = MAPPER.createArrayNode();
    ArrayNode annual = MAPPER.createArrayNode();
    boolean inAnnual = false;
    int blockYear = -1;
    for (int r = headerRow + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row == null) {
        continue;
      }
      String label = cellString(row.getCell(0));
      if (label == null) {
        continue;
      }
      label = label.trim();
      if (label.equals("Annual Totals")) {
        inAnnual = true;
        blockYear = -1;
        continue;
      }
      if (label.startsWith("Year ")) {
        inAnnual = false;
        blockYear = Integer.parseInt(label.substring(5).trim());
        continue;
      }
      Double first = cellDouble(row.getCell(1));
      if (first == null) {
        continue; // footnote or blank spacer row
      }
      if (inAnnual) {
        if (Integer.parseInt(label) == year) {
          addRows(annual, row, year, 12, "annual_year_end");
        }
      } else if (blockYear == year) {
        int month = MONTHS.indexOf(label.substring(0, 3).toLowerCase(Locale.ROOT)) + 1;
        if (month == 0) {
          throw new IllegalStateException("EIA table 6.1.B: unrecognised month '" + label + "'");
        }
        addRows(monthly, row, year, month, "monthly");
      }
    }
    return (monthly.size() > 0 ? monthly : annual).toString();
  }

  private void addRows(ArrayNode out, Row row, int year, int month, String resolution) {
    for (int c = 0; c < SECTORS.size(); c++) {
      Double mw = cellDouble(row.getCell(c + 1));
      if (mw == null) {
        throw new IllegalStateException(
            "EIA table 6.1.B: missing value for " + year + "-" + month + " " + SECTORS.get(c));
      }
      ObjectNode node = MAPPER.createObjectNode();
      node.put("capacity_year", year);
      node.put("capacity_month", month);
      node.put("sector", SECTORS.get(c));
      node.put("sector_is_rollup", "total".equals(SECTORS.get(c)));
      node.put("capacity_mw", mw);
      node.put("resolution", resolution);
      out.add(node);
    }
  }
}
