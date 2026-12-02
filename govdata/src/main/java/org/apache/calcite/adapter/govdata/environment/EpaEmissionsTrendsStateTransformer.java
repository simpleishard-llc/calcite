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
package org.apache.calcite.adapter.govdata.environment;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.HashMap;
import java.util.Map;

/**
 * Parses {@code state_tier1_1990_*_ktons.xlsx}, sheet "State Trends": columns {@code State
 * FIPS, State, Tier 1 Code, Tier 1 Description, Pollutant, emissions<year>...}. Wide year
 * columns are unpivoted to one row per state, Tier 1 category, pollutant and year with a
 * value (blank cells omitted). Units are thousand short tons.
 */
public class EpaEmissionsTrendsStateTransformer extends EpaEmissionsTrendsTransformer {

  private static final String SHEET = "State Trends";

  @Override String workbookStem() {
    return "state_tier1_";
  }

  @Override ArrayNode parseWorkbook(XSSFWorkbook workbook) {
    FormulaEvaluator ev = workbook.getCreationHelper().createFormulaEvaluator();
    Sheet sheet = requireSheet(workbook, SHEET);
    Row header = sheet.getRow(0);
    if (header == null) {
      throw new IllegalStateException("EPA emissions trends: empty '" + SHEET + "' sheet");
    }
    Map<String, Integer> fixed = new HashMap<>();
    Map<Integer, Integer> yearCols = new HashMap<>();
    for (int c = 0; c < header.getLastCellNum(); c++) {
      String h = cellLabel(header, c, ev);
      if (h == null) {
        continue;
      }
      if (h.startsWith("emissions") && h.length() == "emissions".length() + 4) {
        yearCols.put(c, Integer.parseInt(h.substring("emissions".length())));
      } else {
        fixed.put(h, c);
      }
    }
    int fips = col(fixed, "State FIPS");
    int state = col(fixed, "State");
    int code = col(fixed, "Tier 1 Code");
    int desc = col(fixed, "Tier 1 Description");
    int pol = col(fixed, "Pollutant");
    if (yearCols.isEmpty()) {
      throw new IllegalStateException("EPA emissions trends: no emissions<year> columns");
    }

    ArrayNode out = MAPPER.createArrayNode();
    for (int r = 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      String pollutant = cellLabel(row, pol, ev);
      if (pollutant == null) {
        continue;
      }
      Double fipsNum = number(row.getCell(fips), ev);
      if (fipsNum == null) {
        throw new IllegalStateException(
            "EPA emissions trends: missing State FIPS at row " + (r + 1));
      }
      for (Map.Entry<Integer, Integer> y : yearCols.entrySet()) {
        Double value = number(row.getCell(y.getKey()), ev);
        if (value == null) {
          continue;
        }
        ObjectNode o = newRow();
        o.put("year", y.getValue());
        o.put("state_fips", String.format("%02d", fipsNum.intValue()));
        o.put("state", cellLabel(row, state, ev));
        o.put("tier1_code", cellLabel(row, code, ev));
        o.put("tier1_description", cellLabel(row, desc, ev));
        o.put("pollutant", pollutant);
        o.put("emissions_kt", value);
        out.add(o);
      }
    }
    return out;
  }

  private static int col(Map<String, Integer> fixed, String name) {
    Integer c = fixed.get(name);
    if (c == null) {
      throw new IllegalStateException("EPA emissions trends: column '" + name + "' not found");
    }
    return c;
  }
}
