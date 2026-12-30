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
 * OHSS Yearbook LPR Tables 2 (region and country of last residence) and 3 (region and country of
 * birth), ten fiscal years each. Each sheet has a REGION block then a COUNTRY block, both starting
 * with a Total row. Output is one row per fiscal year x country basis x geography.
 */
public class DhsLprByCountryTransformer extends OhssLprYearbookTransformer {

  @Override protected ArrayNode parseWorkbook(XSSFWorkbook workbook) {
    ArrayNode out = MAPPER.createArrayNode();
    parse(sheet(workbook, "Table 2"), "Region and country of last residence", "last_residence",
        out);
    parse(sheet(workbook, "Table 3"), "Region and country of birth", "birth", out);
    return out;
  }

  private static void parse(Sheet sheet, String heading, String basis, ArrayNode out) {
    int header = headerRow(sheet, heading);
    List<int[]> years = yearColumns(sheet, header);
    String level = null;
    int countries = 0;
    for (int r = header + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = row(sheet, r);
      String name = row == null ? null : label(row.getCell(0));
      if (name == null) {
        continue;
      }
      if ("REGION".equals(name)) {
        level = "region";
        continue;
      }
      if ("COUNTRY".equals(name)) {
        level = "country";
        continue;
      }
      if (level == null) {
        throw new IllegalStateException(
            "sheet '" + sheet.getSheetName() + "': '" + name + "' precedes the REGION block");
      }
      // Footnotes follow the last country row and carry no figures.
      if (!hasValues(row)) {
        break;
      }
      boolean total = "Total".equals(name);
      if (total && "country".equals(level)) {
        continue; // the country block repeats the grand total
      }
      if ("country".equals(level)) {
        countries++;
      }
      for (int[] year : years) {
        ObjectNode node = out.addObject();
        node.put("fiscal_year", year[0]);
        node.put("country_basis", basis);
        node.put("geo_level", total ? "total" : level);
        node.put("geography", name);
        put(node, "lpr_count", count(row, year[1]));
      }
    }
    if (countries == 0) {
      throw new IllegalStateException(
          "sheet '" + sheet.getSheetName() + "': no country rows parsed");
    }
  }
}
