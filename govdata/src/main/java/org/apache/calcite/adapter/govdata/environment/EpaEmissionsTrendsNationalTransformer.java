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

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Parses {@code national_tier1_caps_*.xlsx}: one worksheet per pollutant, a header row
 * {@code Source Category, 1970, 1975, ..., <latest>} (1970/75/80/85 then every year from
 * 1990), then three blocks separated by blank rows: Tier 1 source categories ({@code
 * tier1}), totals incl. wildfire variants ({@code total}), and the four summary groups
 * ({@code group}). Emits one row per pollutant, block, label and year with a value; the
 * source's "NA" cells are omitted. Units are thousand short tons.
 */
public class EpaEmissionsTrendsNationalTransformer extends EpaEmissionsTrendsTransformer {

  /** Worksheet name -> pollutant code (state workbook codes). */
  private static final Map<String, String> SHEETS = buildSheets();
  private static final String[] BLOCKS = {"tier1", "total", "group"};

  @Override String workbookStem() {
    return "national_tier1_caps";
  }

  @Override ArrayNode parseWorkbook(XSSFWorkbook workbook) {
    FormulaEvaluator ev = workbook.getCreationHelper().createFormulaEvaluator();
    ArrayNode out = MAPPER.createArrayNode();
    for (Map.Entry<String, String> e : SHEETS.entrySet()) {
      parseSheet(requireSheet(workbook, e.getKey()), e.getValue(), out, ev);
    }
    return out;
  }

  private void parseSheet(Sheet sheet, String pollutant, ArrayNode out,
      FormulaEvaluator ev) {
    int headerIdx = -1;
    for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 12); r++) {
      if ("Source Category".equalsIgnoreCase(cellLabel(sheet.getRow(r), 0, ev))) {
        headerIdx = r;
        break;
      }
    }
    if (headerIdx < 0) {
      throw new IllegalStateException(
          "EPA emissions trends: no 'Source Category' header in sheet for " + pollutant);
    }
    Row header = sheet.getRow(headerIdx);
    int block = 0;
    boolean inBlock = true;
    for (int r = headerIdx + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      String label = cellLabel(row, 0, ev);
      if (label == null) {
        if (inBlock) {
          block++;
          inBlock = false;
        }
        continue;
      }
      inBlock = true;
      if (block >= BLOCKS.length) {
        throw new IllegalStateException("EPA emissions trends: unexpected extra block at row "
            + (r + 1) + " of sheet for " + pollutant);
      }
      for (int c = 1; c < header.getLastCellNum(); c++) {
        Double year = number(header.getCell(c), ev);
        if (year == null) {
          continue;
        }
        Double value = number(row.getCell(c), ev);
        if (value == null) {
          continue;
        }
        ObjectNode o = newRow();
        o.put("year", year.intValue());
        o.put("pollutant", pollutant);
        o.put("row_kind", BLOCKS[block]);
        o.put("source_category", label);
        o.put("emissions_kt", value);
        out.add(o);
      }
    }
  }

  private static Map<String, String> buildSheets() {
    Map<String, String> m = new LinkedHashMap<>();
    m.put("CO", "CO");
    m.put("NOX", "NOX");
    m.put("PM10Primary", "PM10-PRI");
    m.put("PM25Primary", "PM25-PRI");
    m.put("SO2", "SO2");
    m.put("VOC", "VOC");
    m.put("NH3", "NH3");
    m.put("Black Carbon", "Black Carbon");
    m.put("Organic Carbon", "Organic Carbon");
    return m;
  }
}
