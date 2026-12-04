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

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.List;

/**
 * OHSS Yearbook LPR Table 6, "Persons Obtaining Lawful Permanent Resident Status by Type and
 * Major Class of Admission", ten fiscal years. The sheet has a TOTAL, an ADJUSTMENTS OF STATUS and
 * a NEW ARRIVALS section.
 */
public class DhsLprByClassTransformer extends OhssLprYearbookTransformer {

  @Override protected ArrayNode parseWorkbook(XSSFWorkbook workbook) {
    Sheet sheet = sheet(workbook, "Table 6");
    int header = headerRow(sheet, "Type and class of admission");
    List<int[]> years = yearColumns(sheet, header);
    OhssAdmissionClasses classes = new OhssAdmissionClasses();
    ArrayNode out = MAPPER.createArrayNode();
    String type = null;
    int sections = 0;
    for (int r = header + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = row(sheet, r);
      String name = row == null ? null : label(row.getCell(0));
      if (name == null) {
        continue;
      }
      String section = section(name);
      if (section != null) {
        type = section;
        sections++;
        classes.reset();
        continue;
      }
      // Footnotes follow the last row and carry no figures.
      if (!hasValues(row)) {
        break;
      }
      if (type == null) {
        throw new IllegalStateException("Table 6: '" + name + "' precedes the first section");
      }
      ObjectNode described = MAPPER.createObjectNode();
      classes.describe(name, described);
      for (int[] year : years) {
        ObjectNode node = out.addObject();
        node.put("fiscal_year", year[0]);
        node.put("admission_type", type);
        node.setAll(described);
        put(node, "lpr_count", count(row, year[1]));
      }
    }
    if (sections != 3) {
      throw new IllegalStateException("Table 6: expected 3 admission-type sections, " + sections);
    }
    return out;
  }

  private static String section(String name) {
    if ("TOTAL".equals(name)) {
      return "total";
    }
    if ("ADJUSTMENTS OF STATUS".equals(name)) {
      return "adjustment_of_status";
    }
    return "NEW ARRIVALS".equals(name) ? "new_arrival" : null;
  }
}
