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
package org.apache.calcite.adapter.govdata.fiscal;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code state_tax_collections}: the Census Bureau's historical database of
 * the Annual Survey of State Government Tax Collections (STC), one workbook holding every
 * fiscal year, one row per state and year with a column per tax item code.
 *
 * <p>Each state row is unpivoted to one row per item code. The workbook's subtotal columns
 * ({@code C105}, {@code C107}, ...) and its national total rows (state code 0) are not
 * emitted, so summing rows never counts a dollar twice. A cell holds an amount in thousands
 * of dollars, {@code X} (no such tax) or {@code -11111} (not published that year).
 *
 * <p>The workbook is re-released each year at the same URL, so it is read uncached.
 */
public class StateTaxCollectionsProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(StateTaxCollectionsProvider.class);

  private static final String TABLE = "state_tax_collections";
  private static final String NOT_PUBLISHED_FLAG = "-11111";
  private static final Pattern ITEM_CODE = Pattern.compile("T\\d{2}");
  /** Fiscal year end as MMDDYY with the month's leading zero dropped, e.g. 63025. */
  private static final Pattern FY_END = Pattern.compile("(\\d{1,2})(\\d{2})(\\d{2})");

  private static final Map<String, String> ABBR_TO_FIPS = buildAbbrToFips();

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String url = config.getSource().getUrl();
    HttpURLConnection conn = FiscalHttp.openGet(url);
    try (InputStream in = conn.getInputStream();
        Workbook workbook = new XSSFWorkbook(in)) {
      List<Map<String, Object>> rows = parse(workbook.getSheetAt(0));
      LOGGER.info("{}: parsed {} rows from {}", TABLE, Integer.valueOf(rows.size()), url);
      return rows.iterator();
    }
  }

  /** Unpivots the historical sheet: header row of codes, label row, then one row per state-year. */
  static List<Map<String, Object>> parse(Sheet sheet) throws IOException {
    Row codes = sheet.getRow(0);
    Row labels = sheet.getRow(1);
    if (codes == null || labels == null) {
      throw new IOException(TABLE + ": workbook lacks the code and label header rows");
    }
    Map<String, Integer> header = new HashMap<String, Integer>();
    List<Integer> itemColumns = new ArrayList<Integer>();
    for (Cell cell : codes) {
      String name = text(cell);
      header.put(name, Integer.valueOf(cell.getColumnIndex()));
      if (ITEM_CODE.matcher(name).matches()) {
        itemColumns.add(Integer.valueOf(cell.getColumnIndex()));
      }
    }
    if (itemColumns.isEmpty()) {
      throw new IOException(TABLE + ": no tax item code columns in the header row");
    }
    int yearCol = required(header, "Year");
    int stateCol = required(header, "State");
    int nameCol = required(header, "Name");
    int fyEndCol = required(header, "FY Ending Date");

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (int r = 2; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      if (row == null || text(row.getCell(yearCol)).isEmpty()) {
        continue;
      }
      // State code 0 is the all-states total.
      if (Integer.parseInt(text(row.getCell(stateCol))) == 0) {
        continue;
      }
      int year = Integer.parseInt(text(row.getCell(yearCol)));
      String name = text(row.getCell(nameCol));
      String abbr = name.length() < 2 ? name : name.substring(0, 2);
      String fips = ABBR_TO_FIPS.get(abbr);
      if (fips == null) {
        throw new IOException(TABLE + ": unknown state name '" + name + "' at sheet row " + r);
      }
      String fyEnd = fiscalYearEnd(text(row.getCell(fyEndCol)), year);
      for (Integer column : itemColumns) {
        String code = text(codes.getCell(column.intValue()));
        String raw = text(row.getCell(column.intValue()));
        Long amount = null;
        String status = "REPORTED";
        if ("X".equals(raw)) {
          status = "NOT_APPLICABLE";
        } else if (NOT_PUBLISHED_FLAG.equals(raw)) {
          status = "NOT_PUBLISHED";
        } else if (raw.matches("-?\\d+")) {
          amount = Long.valueOf(raw);
        } else {
          throw new IOException(TABLE + ": unreadable amount '" + raw + "' for " + abbr + " "
              + year + " " + code);
        }
        Map<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("year", Integer.valueOf(year));
        out.put("state_fips", fips);
        out.put("state_abbr", abbr);
        out.put("fiscal_year_end", fyEnd);
        out.put("item_code", code);
        out.put("item_name", itemName(text(labels.getCell(column.intValue())), code));
        out.put("tax_category", category(code));
        out.put("amount_thousands", amount);
        out.put("value_status", status);
        rows.add(out);
      }
    }
    if (rows.isEmpty()) {
      throw new IOException(TABLE + ": workbook has no state rows");
    }
    return rows;
  }

  /**
   * ISO date of the state's fiscal year end, from the workbook's MMDDYY number. The date falls
   * in the fiscal year's calendar year, or in the one before it for states whose year the
   * early volumes counted forward (Alabama, Texas and others through FY1955).
   */
  static String fiscalYearEnd(String raw, int year) throws IOException {
    Matcher m = FY_END.matcher(raw);
    if (m.matches()) {
      int yy = Integer.parseInt(m.group(3));
      for (int calendar = year; calendar >= year - 1; calendar--) {
        if (calendar % 100 == yy) {
          return String.format(Locale.ROOT, "%d-%02d-%s", Integer.valueOf(calendar),
              Integer.valueOf(m.group(1)), m.group(2));
        }
      }
    }
    throw new IOException(TABLE + ": unreadable fiscal year end '" + raw + "' for " + year);
  }

  /** The label row's text without its trailing "(T01)". */
  static String itemName(String label, String code) throws IOException {
    String suffix = "(" + code + ")";
    if (!label.endsWith(suffix)) {
      throw new IOException(TABLE + ": label '" + label + "' does not name item " + code);
    }
    return label.substring(0, label.length() - suffix.length()).trim();
  }

  /** The Census tax category an item code belongs to. */
  static String category(String code) {
    int n = Integer.parseInt(code.substring(1));
    if (n == 1) {
      return "PROPERTY";
    } else if (n == 9) {
      return "GENERAL_SALES";
    } else if (n >= 10 && n <= 19) {
      return "SELECTIVE_SALES";
    } else if (n >= 20 && n <= 29) {
      return "LICENSE";
    } else if (n == 40 || n == 41) {
      return "INCOME";
    } else if (n >= 50) {
      return "OTHER";
    }
    throw new IllegalArgumentException(TABLE + ": no tax category for item code " + code);
  }

  private static int required(Map<String, Integer> header, String name) throws IOException {
    Integer index = header.get(name);
    if (index == null) {
      throw new IOException(TABLE + ": column '" + name + "' missing from the header row");
    }
    return index.intValue();
  }

  /** A cell's value as text; whole numbers print without a decimal point. */
  private static String text(Cell cell) throws IOException {
    if (cell == null || cell.getCellType() == CellType.BLANK) {
      return "";
    }
    if (cell.getCellType() == CellType.STRING) {
      return cell.getStringCellValue().trim();
    }
    if (cell.getCellType() == CellType.NUMERIC) {
      return BigDecimal.valueOf(cell.getNumericCellValue())
          .stripTrailingZeros().toPlainString();
    }
    throw new IOException(TABLE + ": unexpected " + cell.getCellType() + " cell at "
        + cell.getAddress());
  }

  private static Map<String, String> buildAbbrToFips() {
    String pairs = "AL01 AK02 AZ04 AR05 CA06 CO08 CT09 DE10 FL12 GA13 HI15 ID16 IL17 IN18 IA19 "
        + "KS20 KY21 LA22 ME23 MD24 MA25 MI26 MN27 MS28 MO29 MT30 NE31 NV32 NH33 NJ34 NM35 "
        + "NY36 NC37 ND38 OH39 OK40 OR41 PA42 RI44 SC45 SD46 TN47 TX48 UT49 VT50 VA51 WA53 "
        + "WV54 WI55 WY56";
    Map<String, String> m = new HashMap<String, String>();
    for (String pair : pairs.split(" ")) {
      m.put(pair.substring(0, 2), pair.substring(2));
    }
    return m;
  }
}
