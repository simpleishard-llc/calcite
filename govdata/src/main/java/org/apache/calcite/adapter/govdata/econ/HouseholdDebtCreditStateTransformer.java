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
// storage-provider-guard:ignore-file - audited: only local temp files holding the downloaded workbook.
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.SkippedBatchException;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the New York Fed "State Level Household Debt Statistics" workbook
 * ({@code area_report_by_year.xlsx}) and emits the {@code econ.household_debt_credit_state}
 * rows for one calendar year.
 *
 * <p>The workbook carries one sheet per measure. Each sheet has a header row whose first cell is
 * {@code state} followed by one {@code Q4_<YYYY>} column per year (the fourth-quarter snapshot of
 * each year, 2003 onward), then one row per state: the 50 states, DC and PR, and an {@code allUS}
 * row that this transformer leaves out (the national series is {@code household_debt_credit}).
 * Ten sheets are read: the consumer-panel population, per-capita balance for auto, credit card,
 * mortgage (excluding HELOC), student loan and all debt, and the percent of balance 90+ days
 * delinquent for the same four loan types. A year the workbook does not yet have a column for is
 * a skipped batch, not an error.
 */
public class HouseholdDebtCreditStateTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(HouseholdDebtCreditStateTransformer.class);

  static final String WORKBOOK = "area_report_by_year.xlsx";
  private static final String RATE_LIMIT_KEY = "www.newyorkfed.org";

  private static final Pattern YEAR_HEADER = Pattern.compile("^Q4_(\\d{4})$");
  private static final Pattern STATE_CODE = Pattern.compile("^[A-Z]{2}$");

  /** One sheet: what it measures and how its values are labelled in the output. */
  static final class SheetSpec {
    final String sheet;
    final String metric;
    final String loanType;
    final String unit;

    SheetSpec(String sheet, String metric, String loanType, String unit) {
      this.sheet = sheet;
      this.metric = metric;
      this.loanType = loanType;
      this.unit = unit;
    }
  }

  static final List<SheetSpec> SHEETS;

  static {
    List<SheetSpec> l = new ArrayList<SheetSpec>();
    l.add(new SheetSpec("population", "panel_consumers", "total", "consumers"));
    l.add(new SheetSpec("auto", "balance_per_capita", "auto", "usd"));
    l.add(new SheetSpec("creditcard", "balance_per_capita", "credit_card", "usd"));
    l.add(new SheetSpec("mortgage", "balance_per_capita", "mortgage", "usd"));
    l.add(new SheetSpec("studentloan", "balance_per_capita", "student_loan", "usd"));
    l.add(new SheetSpec("total", "balance_per_capita", "total", "usd"));
    l.add(new SheetSpec("auto_delinq", "pct_balance_90plus_delinquent", "auto", "percent"));
    l.add(new SheetSpec("creditcard_delinq", "pct_balance_90plus_delinquent", "credit_card",
        "percent"));
    l.add(new SheetSpec("mortgage_delinq", "pct_balance_90plus_delinquent", "mortgage",
        "percent"));
    l.add(new SheetSpec("studentloan_delinq", "pct_balance_90plus_delinquent", "student_loan",
        "percent"));
    SHEETS = java.util.Collections.unmodifiableList(l);
  }

  /** The workbook, downloaded once per JVM. */
  private static Path cachedWorkbook;

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String yearText = context.getDimensionValues().get("year");
    if (yearText == null) {
      throw new IllegalStateException(
          "household_debt_credit_state: the year dimension is required to select the column");
    }
    int year = Integer.parseInt(yearText);
    File workbook = ensureWorkbook(context.getUrl(), context.getHeaders()).toFile();
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    int sheetsWithYear = 0;
    for (SheetSpec spec : SHEETS) {
      SheetCollector collector = new SheetCollector(spec, year);
      HouseholdDebtCreditTransformer.readRows(workbook, spec.sheet, collector::accept);
      collector.finish();
      if (collector.yearColumn != null) {
        sheetsWithYear++;
      }
      rows.addAll(collector.rows);
    }
    if (sheetsWithYear == 0) {
      throw new SkippedBatchException("household_debt_credit_state: " + WORKBOOK
          + " has no Q4_" + year + " column yet");
    }
    if (sheetsWithYear != SHEETS.size()) {
      throw new IllegalStateException("household_debt_credit_state: Q4_" + year
          + " is present on " + sheetsWithYear + " of " + SHEETS.size() + " sheets of "
          + WORKBOOK);
    }
    LOGGER.debug("household_debt_credit_state {}: {} rows from {}", year, rows.size(), workbook);
    return rows.iterator();
  }

  private static synchronized Path ensureWorkbook(String baseUrl, Map<String, String> headers)
      throws IOException {
    if (cachedWorkbook != null && Files.exists(cachedWorkbook)) {
      return cachedWorkbook;
    }
    String base = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
    String url = base + WORKBOOK;
    Path target = org.apache.calcite.adapter.file.StagingDirectory
        .newTempFile("hhdc-state-", ".xlsx").toPath();
    if (!HouseholdDebtCreditTransformer.download(url, headers, target)) {
      Files.deleteIfExists(target);
      throw new IOException("household_debt_credit_state: " + url
          + " was not found (404 or redirect); the New York Fed may have moved the workbook");
    }
    cachedWorkbook = target;
    return target;
  }

  // ---------------------------------------------------------------------------------------

  /** Converts one sheet's rows to output rows for the requested year. */
  static final class SheetCollector {
    private final SheetSpec spec;
    private final int year;
    final List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    /** Column of the requested year, null while the header is unread or the year is absent. */
    Integer yearColumn;
    private boolean headerSeen;
    private int stateRows;

    SheetCollector(SheetSpec spec, int year) {
      this.spec = spec;
      this.year = year;
    }

    void accept(List<String> cells) {
      String first = cells.isEmpty() || cells.get(0) == null ? "" : cells.get(0).trim();
      if (!headerSeen) {
        if ("state".equals(first)) {
          readHeader(cells);
        }
        return;
      }
      if (!STATE_CODE.matcher(first).matches()) {
        return;
      }
      stateRows++;
      if (yearColumn == null) {
        return;
      }
      int col = yearColumn.intValue();
      String raw = col < cells.size() ? cells.get(col) : null;
      if (raw == null || raw.trim().isEmpty()) {
        return;
      }
      double value;
      try {
        value = Double.parseDouble(raw.trim().replace(",", ""));
      } catch (NumberFormatException e) {
        throw new IllegalStateException("household_debt_credit_state " + spec.sheet
            + ": non-numeric value '" + raw + "' for " + first + " Q4_" + year, e);
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("state", first);
      row.put("metric", spec.metric);
      row.put("loan_type", spec.loanType);
      row.put("year", Integer.valueOf(year));
      row.put("value", Double.valueOf(value));
      row.put("unit", spec.unit);
      rows.add(row);
    }

    private void readHeader(List<String> cells) {
      headerSeen = true;
      int years = 0;
      for (int i = 1; i < cells.size(); i++) {
        String h = cells.get(i);
        if (h == null) {
          continue;
        }
        Matcher m = YEAR_HEADER.matcher(h.trim());
        if (!m.matches()) {
          throw new IllegalStateException("household_debt_credit_state " + spec.sheet
              + ": unrecognised column header '" + h + "'; expected Q4_<YYYY>");
        }
        years++;
        if (Integer.parseInt(m.group(1)) == year) {
          yearColumn = Integer.valueOf(i);
        }
      }
      if (years == 0) {
        throw new IllegalStateException("household_debt_credit_state " + spec.sheet
            + ": header row has no Q4_<YYYY> columns");
      }
    }

    void finish() {
      if (!headerSeen) {
        throw new IllegalStateException("household_debt_credit_state " + spec.sheet
            + ": header row (first cell 'state') not found");
      }
      if (stateRows == 0) {
        throw new IllegalStateException("household_debt_credit_state " + spec.sheet
            + ": no state rows found");
      }
    }
  }
}
