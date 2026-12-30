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
package org.apache.calcite.adapter.govdata.ag;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DataProvider for {@code ag.ers_fertilizer_prices}: Table 7, "Average U.S. farm prices of
 * selected fertilizers", of USDA ERS's Fertilizer Use and Price workbook.
 *
 * <p>The series ends at March 2014: NASS stopped publishing fertilizer prices paid in April
 * 2014. A year has one row per survey month; a cell marked NA has no row.
 */
public class ErsFertilizerPriceProvider implements CachingDataProvider {

  private static final String SHEET = "Table7";
  private static final String NOT_PUBLISHED = "NA";

  private static final Map<String, Integer> MONTHS = new HashMap<String, Integer>();
  private static final Map<String, String> PRODUCTS = new HashMap<String, String>();

  static {
    MONTHS.put("Mar.", 3);
    MONTHS.put("Apr.", 4);
    MONTHS.put("May", 5);
    MONTHS.put("Sept.", 9);
    MONTHS.put("Oct.", 10);
    MONTHS.put("Nov.", 11);
    MONTHS.put("Dec.", 12);

    PRODUCTS.put("Anhydrous ammonia", "Anhydrous ammonia");
    PRODUCTS.put("Nitrogen solutions (30%)", "Nitrogen solution (30% N)");
    PRODUCTS.put("Urea 44-46% nitrogen", "Urea (44-46% N)");
    PRODUCTS.put("Ammonium nitrate", "Ammonium nitrate");
    PRODUCTS.put("Sulfate of ammonium", "Ammonium sulfate");
    PRODUCTS.put("Super-phosphate 20% phosphate", "Superphosphate (20% P2O5)");
    PRODUCTS.put("Super-phosphate 44-46% phosphate", "Superphosphate (44-46% P2O5)");
    PRODUCTS.put("Diammonium phosphate (18-46-0)", "DAP (18-46-0)");
    PRODUCTS.put("Potassium chloride 60% potassium", "Potash (potassium chloride 60% K2O)");
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    final String url = config.getSource().getUrl();
    try (InputStream raw = rawCache.openStream(url,
        () -> CompleteBody.of(ErsFarmIncomeReleaseIndex.open(url)));
         Workbook workbook = WorkbookFactory.create(raw)) {
      Sheet sheet = workbook.getSheet(SHEET);
      if (sheet == null) {
        throw new IOException("ERS fertilizer: no sheet " + SHEET + " in " + url);
      }
      return rows(sheet).iterator();
    }
  }

  static List<Map<String, Object>> rows(Sheet sheet) throws IOException {
    Map<Integer, String> columns = new LinkedHashMap<Integer, String>();
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    for (Row row : sheet) {
      if (columns.isEmpty()) {
        if ("Year".equals(text(row, 0))) {
          for (int i = 2; i < row.getLastCellNum(); i++) {
            String header = text(row, i).replaceAll("\\s+", " ");
            if (header.isEmpty()) {
              continue;
            }
            String product = PRODUCTS.get(header);
            if (product == null) {
              throw new IOException("ERS fertilizer: unknown product column '" + header + "'");
            }
            columns.put(i, product);
          }
        }
        continue;
      }
      Cell yearCell = row.getCell(0);
      if (yearCell == null || yearCell.getCellType() != CellType.NUMERIC) {
        continue; // unit banner, blank and footnote rows
      }
      int year = (int) yearCell.getNumericCellValue();
      Integer month = MONTHS.get(text(row, 1));
      if (month == null) {
        throw new IOException("ERS fertilizer: unknown month '" + text(row, 1) + "' in " + year);
      }
      for (Map.Entry<Integer, String> column : columns.entrySet()) {
        Cell cell = row.getCell(column.getKey());
        if (cell == null || cell.getCellType() != CellType.NUMERIC) {
          if (!NOT_PUBLISHED.equals(text(row, column.getKey()))) {
            throw new IOException("ERS fertilizer: " + year + " " + column.getValue()
                + " is neither a number nor NA: '" + text(row, column.getKey()) + "'");
          }
          continue;
        }
        Map<String, Object> record = new LinkedHashMap<String, Object>();
        record.put("year", year);
        record.put("month", month);
        record.put("product", column.getValue());
        record.put("price_usd_per_short_ton", cell.getNumericCellValue());
        out.add(record);
      }
    }
    if (out.isEmpty()) {
      throw new IOException("ERS fertilizer: no price rows in " + SHEET);
    }
    return out;
  }

  private static String text(Row row, int index) {
    Cell cell = row.getCell(index);
    return cell == null || cell.getCellType() != CellType.STRING
        ? "" : cell.getStringCellValue().trim();
  }
}
