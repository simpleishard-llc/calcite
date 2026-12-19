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
// storage-provider-guard:ignore-file — downloads into a transient local temp artifact
package org.apache.calcite.adapter.govdata.ag;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.CurlDownload;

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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code ag.fed_ag_credit_survey}: the Federal Reserve Bank of Kansas City's
 * compilation of the district agricultural credit surveys, one worksheet per district.
 *
 * <p>The workbook holds the whole history, so the table does one fetch and partitions by each
 * row's {@code year}. Its file name carries the quarter, so the link is read from the landing
 * page on every run and the raw cache is keyed on that URL.
 */
public class FedAgCreditSurveyProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(FedAgCreditSurveyProvider.class);

  private static final String HOST = "https://www.kansascityfed.org";

  private static final Pattern WORKBOOK_LINK = Pattern.compile(
      "href=\"(/documents/[0-9]+/"
          + "FederalReserveDistrictSurveysofAgCreditConditionsTablesQ[1-4][0-9]{4}\\.xlsx)\"");

  /** Worksheet name and Federal Reserve district number, in workbook order. */
  private static final String[] DISTRICTS = {
      "Chicago", "Dallas", "Kansas City", "Minneapolis", "Richmond", "San Francisco", "St. Louis"
  };
  private static final int[] DISTRICT_NUMBERS = {7, 11, 10, 9, 5, 12, 8};

  /** Marker for data not collected in the period. */
  private static final String NOT_COLLECTED = "---";
  /** Marker for data withheld, e.g. for a small sample. */
  private static final String NOT_AVAILABLE = "n/a";

  private static final int FIRST_VALUE_COLUMN = 2;

  /**
   * The value columns, C through V: column title (footnote asterisks removed), category,
   * indicator and unit.
   */
  private static final String[][] COLUMNS = {
      {"Demand for Loans", "credit_condition", "loan_demand", "diffusion_index"},
      {"Loan Fund Availability", "credit_condition", "fund_availability", "diffusion_index"},
      {"Loan Repayment Rates", "credit_condition", "repayment_rates", "diffusion_index"},
      {"Renewals or Extensions", "credit_condition", "renewals_extensions", "diffusion_index"},
      {"Collateral Required", "credit_condition", "collateral_required", "diffusion_index"},
      {"Farm Income", "credit_condition", "farm_income", "diffusion_index"},
      {"Household Spending", "credit_condition", "household_spending", "diffusion_index"},
      {"Capital Spending", "credit_condition", "capital_spending", "diffusion_index"},
      {"NonIrrigated", "farmland_value_change_year_ago", "nonirrigated", "percent"},
      {"Irrigated", "farmland_value_change_year_ago", "irrigated", "percent"},
      {"Ranchland", "farmland_value_change_year_ago", "ranchland", "percent"},
      {"NonIrrigated", "farmland_value_change_prior_quarter", "nonirrigated", "percent"},
      {"Irrigated", "farmland_value_change_prior_quarter", "irrigated", "percent"},
      {"Ranchland", "farmland_value_change_prior_quarter", "ranchland", "percent"},
      {"Operating", "fixed_interest_rate", "operating", "percent"},
      {"Intermediate", "fixed_interest_rate", "intermediate_term", "percent"},
      {"Real Estate", "fixed_interest_rate", "real_estate", "percent"},
      {"Operating", "variable_interest_rate", "operating", "percent"},
      {"Intermediate", "variable_interest_rate", "intermediate_term", "percent"},
      {"Real Estate", "variable_interest_rate", "real_estate", "percent"}
  };

  /** Zero-based column of each group heading in row 12 or 9, and the text it starts with. */
  private static final int[] GROUP_COLUMNS = {10, 13, 16, 19};
  private static final String[] GROUP_HEADINGS = {
      "Farmland Values--Annual", "Farmland Values--Quarterly",
      "Average Fixed Interest", "Average Variable Interest"
  };
  private static final int GROUP_ROW = 8;
  private static final int TITLE_ROW = 13;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String landingUrl = config.getSource().getUrl();
    final String workbookUrl = workbookUrl(landingPage(landingUrl), landingUrl);
    LOGGER.info("Fed ag credit survey: current workbook resolved to {}", workbookUrl);
    try (InputStream in = rawCache.openStream(workbookUrl, () -> download(workbookUrl));
        Workbook workbook = new XSSFWorkbook(in)) {
      return rows(workbook).iterator();
    }
  }

  /** Downloads {@code url} to a temporary file that is deleted when the stream closes. */
  private static InputStream download(String url) throws IOException {
    Path file = Files.createTempFile("fed-ag-credit", ".download");
    boolean opened = false;
    try {
      CurlDownload.download(url, null, file);
      InputStream in = Files.newInputStream(file, StandardOpenOption.DELETE_ON_CLOSE);
      opened = true;
      return in;
    } finally {
      if (!opened) {
        Files.delete(file);
      }
    }
  }

  /** The landing page is never cached, so a new quarter's workbook is discovered. */
  private static String landingPage(String landingUrl) throws IOException {
    try (InputStream in = download(landingUrl)) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  static String workbookUrl(String html, String landingUrl) throws IOException {
    Set<String> links = new LinkedHashSet<String>();
    Matcher m = WORKBOOK_LINK.matcher(html);
    while (m.find()) {
      links.add(m.group(1));
    }
    if (links.size() != 1) {
      throw new IOException("Fed ag credit survey: expected one district workbook link on "
          + landingUrl + ", found " + links);
    }
    return HOST + links.iterator().next();
  }

  static List<Map<String, Object>> rows(Workbook workbook) throws IOException {
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    for (int i = 0; i < DISTRICTS.length; i++) {
      Sheet sheet = workbook.getSheet(DISTRICTS[i]);
      if (sheet == null) {
        throw new IOException("Fed ag credit survey: no worksheet '" + DISTRICTS[i] + "'");
      }
      checkLayout(sheet);
      int before = out.size();
      readSheet(sheet, DISTRICT_NUMBERS[i], out);
      if (out.size() == before) {
        throw new IOException("Fed ag credit survey: no values for " + DISTRICTS[i]);
      }
    }
    return out;
  }

  private static void checkLayout(Sheet sheet) throws IOException {
    for (int i = 0; i < GROUP_COLUMNS.length; i++) {
      String heading = text(sheet, GROUP_ROW, GROUP_COLUMNS[i]);
      if (!heading.startsWith(GROUP_HEADINGS[i])) {
        throw new IOException("Fed ag credit survey: " + sheet.getSheetName()
            + " expected heading '" + GROUP_HEADINGS[i] + "', found '" + heading + "'");
      }
    }
    for (int i = 0; i < COLUMNS.length; i++) {
      String title = text(sheet, TITLE_ROW, FIRST_VALUE_COLUMN + i).replace("*", "").trim();
      if (!title.equals(COLUMNS[i][0])) {
        throw new IOException("Fed ag credit survey: " + sheet.getSheetName() + " column "
            + (FIRST_VALUE_COLUMN + i) + " expected '" + COLUMNS[i][0] + "', found '" + title
            + "'");
      }
    }
  }

  private static String text(Sheet sheet, int rowIndex, int column) {
    Row row = sheet.getRow(rowIndex);
    Cell cell = row == null ? null : row.getCell(column);
    return cell == null || cell.getCellType() != CellType.STRING
        ? "" : cell.getStringCellValue().trim();
  }

  /**
   * Reads the data rows: those below the titles that carry a quarter number. Other rows are
   * blank lines and footnotes. Some year cells are formulas ({@code =A16+1}).
   */
  private static void readSheet(Sheet sheet, int districtNumber,
      List<Map<String, Object>> out) throws IOException {
    for (int r = TITLE_ROW + 1; r <= sheet.getLastRowNum(); r++) {
      Row row = sheet.getRow(r);
      Cell quarterCell = row == null ? null : row.getCell(1);
      if (quarterCell == null || type(quarterCell) != CellType.NUMERIC) {
        continue;
      }
      Cell yearCell = row.getCell(0);
      if (yearCell == null || type(yearCell) != CellType.NUMERIC) {
        throw new IOException("Fed ag credit survey: " + sheet.getSheetName() + " row "
            + (r + 1) + " has a quarter and no year");
      }
      int year = (int) yearCell.getNumericCellValue();
      int quarter = (int) quarterCell.getNumericCellValue();
      for (int i = 0; i < COLUMNS.length; i++) {
        Double value = value(sheet, row, FIRST_VALUE_COLUMN + i);
        if (value == null) {
          continue;
        }
        Map<String, Object> record = new LinkedHashMap<String, Object>();
        record.put("year", Integer.valueOf(year));
        record.put("quarter", Integer.valueOf(quarter));
        record.put("district", sheet.getSheetName());
        record.put("district_number", Integer.valueOf(districtNumber));
        record.put("category", COLUMNS[i][1]);
        record.put("indicator", COLUMNS[i][2]);
        record.put("unit", COLUMNS[i][3]);
        record.put("value", value);
        out.add(record);
      }
    }
  }

  /** The type of the cell's value: for a formula, that of its saved result. */
  private static CellType type(Cell cell) {
    return cell.getCellType() == CellType.FORMULA
        ? cell.getCachedFormulaResultType() : cell.getCellType();
  }

  /** The cell's number, or null where the workbook publishes no value. */
  private static Double value(Sheet sheet, Row row, int column) throws IOException {
    Cell cell = row.getCell(column);
    if (cell == null || type(cell) == CellType.BLANK) {
      return null;
    }
    if (type(cell) == CellType.NUMERIC) {
      return Double.valueOf(cell.getNumericCellValue());
    }
    if (type(cell) == CellType.STRING) {
      String s = cell.getStringCellValue().trim();
      if (s.isEmpty() || NOT_COLLECTED.equals(s) || NOT_AVAILABLE.equals(s)) {
        return null;
      }
    }
    throw new IOException("Fed ag credit survey: " + sheet.getSheetName() + " unexpected cell "
        + cell.getAddress() + ": " + cell);
  }
}
