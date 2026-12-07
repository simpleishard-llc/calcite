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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * DataProvider for {@code econ.household_wealth_distribution}: the Federal Reserve Distributional
 * Financial Accounts (DFA), one row per (distribution, group, balance sheet item, quarter).
 *
 * <p>The DFA zip holds four CSVs per distribution: {@code levels} and {@code shares} (the headline
 * balance sheet) and {@code levels-detail} and {@code shares-detail} (the full instrument list,
 * household counts and, for the percentile distributions, group cutoffs). Rows come from the detail
 * files, plus the three headline lines the detail files do not carry: other assets, other
 * liabilities, and DC pension entitlements including annuities (printed in the headline files under
 * the same header as the detail files' DC line, which excludes annuities). The headline
 * "Unincorporated businesses" line equals the detail "Miscellaneous other equity" line and is not
 * repeated.
 *
 * <p>Every release restates the whole history, so one fetch returns the full table. A missing file,
 * header, group or quarter fails the run.
 */
public class HouseholdWealthDistributionProvider implements DataProvider {

  /** First quarter of the accounts. */
  private static final String FIRST_PERIOD = "1989Q3";

  /** Quarters 1989Q3 through 2026Q2; a later release only adds to this. */
  private static final int MIN_QUARTERS = 148;

  /** Detail-file header and the item code it is published under. */
  private static final String[][] DETAIL_ITEMS = {
      {"Net worth", "net_worth"},
      {"Assets", "assets"},
      {"Nonfinancial assets", "nonfinancial_assets"},
      {"Real estate", "real_estate"},
      {"Consumer durables", "consumer_durables"},
      {"Financial assets", "financial_assets"},
      {"Deposits", "deposits"},
      {"Money market fund shares", "money_market_fund_shares"},
      {"Debt securities", "debt_securities"},
      {"U.S. government and municipal securities", "us_government_and_municipal_securities"},
      {"Corporate and foreign bonds", "corporate_and_foreign_bonds"},
      {"Loans (Assets)", "loan_assets"},
      {"Other loans and advances (Assets)", "other_loan_assets"},
      {"Mortgages", "mortgage_assets"},
      {"Corporate equities and mutual fund shares", "corporate_equities_and_mutual_fund_shares"},
      {"Life insurance reserves", "life_insurance_reserves"},
      {"Annuities", "annuities"},
      {"DC pension entitlements", "dc_pension_entitlements"},
      {"DB pension entitlements", "db_pension_entitlements"},
      {"Miscellaneous other equity", "miscellaneous_other_equity"},
      {"Miscellaneous assets", "miscellaneous_assets"},
      {"Liabilities", "liabilities"},
      {"Loans (Liabilities)", "loan_liabilities"},
      {"Home mortgages", "home_mortgages"},
      {"Consumer credit", "consumer_credit"},
      {"Depository institutions loans n.e.c.", "depository_institution_loans"},
      {"Other loans and advances (Liabilities)", "other_loan_liabilities"},
      {"Deferred and unpaid life insurance premiums", "deferred_life_insurance_premiums"}
  };

  /** Headline-file header and item code, for the lines the detail files do not carry. */
  private static final String[][] HEADLINE_ITEMS = {
      {"DC pension entitlements", "dc_pension_entitlements_and_annuities"},
      {"Other assets", "other_assets"},
      {"Other liabilities", "other_liabilities"}
  };

  /** One distribution: file stem, published name, and source category with published group. */
  private static final class Distribution {
    private final String file;
    private final String name;
    private final Map<String, String> groups = new LinkedHashMap<String, String>();

    private Distribution(String file, String name, String... categoryAndGroup) {
      this.file = file;
      this.name = name;
      for (int i = 0; i < categoryAndGroup.length; i += 2) {
        groups.put(categoryAndGroup[i], categoryAndGroup[i + 1]);
      }
    }
  }

  private static final List<Distribution> DISTRIBUTIONS =
      Collections.unmodifiableList(
          Arrays.asList(
          new Distribution("generation", "generation",
              "Silent", "silent_and_earlier", "BabyBoom", "baby_boomer",
              "GenX", "gen_x", "Millennial", "millennial_and_later"),
          new Distribution("age", "age",
              "ageunder40", "under_40", "age40to54", "40_to_54",
              "age55to69", "55_to_69", "age70plus", "70_and_over"),
          new Distribution("networth", "wealth_percentile",
              "TopPt1", "top_0_1_pct", "RemainingTop1", "99_to_99_9_pct",
              "Next9", "90_to_99_pct", "Next40", "50_to_90_pct", "Bottom50", "bottom_50_pct"),
          new Distribution("income", "income_percentile",
              "pct99to100", "top_1_pct", "pct80to99", "80_to_99_pct", "pct60to80", "60_to_80_pct",
              "pct40to60", "40_to_60_pct", "pct20to40", "20_to_40_pct",
              "pct00to20", "bottom_20_pct"),
          new Distribution("education", "education",
              "College", "college_degree", "SomeCollege", "some_college",
              "HS", "high_school", "NoHS", "no_high_school_diploma"),
          new Distribution("race", "race",
              "White", "white", "Black", "black", "Hispanic", "hispanic", "Other", "other")));

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String url = config.getSource() != null ? config.getSource().getUrl() : null;
    if (url == null) {
      throw new IOException("DFA: source.url is required");
    }
    File zip = StagingDirectory.newTempFile("dfa-", ".zip");
    ZipDownloadUtils.downloadToFile(url, config.getSource().getHeaders(), zip);
    // storage-provider-guard: local staging file for the download, not warehouse storage
    try (InputStream in = Files.newInputStream(zip.toPath(), StandardOpenOption.DELETE_ON_CLOSE)) {
      return parse(in, MIN_QUARTERS).iterator();
    }
  }

  /** Parses the DFA zip into long-format rows. */
  static List<Map<String, Object>> parse(InputStream in, int minQuarters) throws IOException {
    Map<String, List<String>> files = new HashMap<String, List<String>>();
    ZipInputStream zis = new ZipInputStream(in);
    ZipEntry entry;
    while ((entry = zis.getNextEntry()) != null) {
      if (entry.getName().endsWith(".csv")) {
        BufferedReader reader =
            new BufferedReader(new InputStreamReader(zis, StandardCharsets.UTF_8));
        List<String> lines = new ArrayList<String>();
        String line;
        while ((line = reader.readLine()) != null) {
          if (!line.isEmpty()) {
            lines.add(line);
          }
        }
        files.put(entry.getName(), lines);
      }
    }

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (Distribution d : DISTRIBUTIONS) {
      String prefix = "dfa-" + d.file + "-";
      Map<String, Map<String, String>> levels = table(files, prefix + "levels-detail.csv", d);
      Map<String, Map<String, String>> shares = table(files, prefix + "shares-detail.csv", d);
      Map<String, Map<String, String>> headLevels = table(files, prefix + "levels.csv", d);
      Map<String, Map<String, String>> headShares = table(files, prefix + "shares.csv", d);
      requireAllQuarters(levels, d, minQuarters);
      if (!levels.keySet().equals(shares.keySet()) || !levels.keySet().equals(headLevels.keySet())
          || !levels.keySet().equals(headShares.keySet())) {
        throw new IOException("DFA: the four " + d.name
            + " files do not cover the same quarters and groups");
      }
      for (Map.Entry<String, Map<String, String>> e : levels.entrySet()) {
        String[] key = e.getKey().split("\\|");
        Map<String, String> level = e.getValue();
        emit(rows, d, key, DETAIL_ITEMS, level, shares.get(e.getKey()), level);
        emit(rows, d, key, HEADLINE_ITEMS, headLevels.get(e.getKey()),
            headShares.get(e.getKey()), level);
      }
    }
    return rows;
  }

  private static void emit(List<Map<String, Object>> rows, Distribution d, String[] key,
      String[][] items, Map<String, String> level, Map<String, String> share,
      Map<String, String> detail) throws IOException {
    String period = key[0];
    for (String[] item : items) {
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("distribution", d.name);
      row.put("group_code", d.groups.get(key[1]));
      row.put("item", item[1]);
      row.put("year", Integer.valueOf(period.substring(0, 4)));
      row.put("quarter", Integer.valueOf(period.substring(5)));
      row.put("period", period);
      Long amount = number(level, item[0]);
      if (amount == null) {
        throw new IOException("DFA: blank level for " + d.name + " " + key[1] + " " + item[0]
            + " " + period);
      }
      row.put("level_millions_usd", amount);
      // NA where the aggregate is zero (corporate and foreign bonds from 2016).
      String pct = required(share, item[0]);
      row.put("share_pct", "NA".equals(pct) ? null : Double.valueOf(pct));
      row.put("household_count", number(detail, "Household count"));
      // Cutoffs exist only in the percentile distributions, and only in survey quarters.
      row.put("min_wealth_cutoff_usd",
          "wealth_percentile".equals(d.name) ? number(detail, "Minimum Wealth Cutoff") : null);
      boolean income = "income_percentile".equals(d.name);
      row.put("min_income_cutoff_usd",
          income ? number(detail, "Minimum Income Cutoff") : null);
      row.put("max_income_cutoff_usd",
          income ? number(detail, "Maximum Income Cutoff") : null);
      rows.add(row);
    }
  }

  /** Reads one CSV into rows keyed by {@code period|category}, in file order. */
  private static Map<String, Map<String, String>> table(Map<String, List<String>> files,
      String name, Distribution d) throws IOException {
    List<String> lines = files.get(name);
    if (lines == null || lines.size() < 2) {
      throw new IOException("DFA: zip has no data file " + name);
    }
    String[] header = lines.get(0).split(",", -1);
    Map<String, Map<String, String>> out = new LinkedHashMap<String, Map<String, String>>();
    for (String line : lines.subList(1, lines.size())) {
      String[] cells = line.split(",", -1);
      if (cells.length != header.length || line.indexOf('"') >= 0) {
        throw new IOException("DFA: unexpected row shape in " + name + ": " + line);
      }
      Map<String, String> row = new HashMap<String, String>();
      for (int i = 0; i < header.length; i++) {
        row.put(header[i], cells[i]);
      }
      String date = required(row, "Date");
      String category = required(row, "Category");
      if (!date.matches("\\d{4}:Q[1-4]") || !d.groups.containsKey(category)) {
        throw new IOException("DFA: unknown date or category in " + name + ": " + line);
      }
      if (out.put(date.replace(":", "") + "|" + category, row) != null) {
        throw new IOException("DFA: repeated row in " + name + ": " + line);
      }
    }
    return out;
  }

  /** Fails unless every group has every quarter from the first to the latest. */
  private static void requireAllQuarters(Map<String, Map<String, String>> table, Distribution d,
      int minQuarters) throws IOException {
    TreeSet<String> periods = new TreeSet<String>();
    for (String key : table.keySet()) {
      periods.add(key.substring(0, 6));
    }
    String last = periods.last();
    int expected = (Integer.parseInt(last.substring(0, 4)) - 1989) * 4
        + Integer.parseInt(last.substring(5)) - 2;
    if (!FIRST_PERIOD.equals(periods.first()) || periods.size() != expected
        || periods.size() < minQuarters || table.size() != expected * d.groups.size()) {
      throw new IOException("DFA: incomplete " + d.name + " history: " + periods.size()
          + " quarters " + periods.first() + " to " + last + ", " + table.size() + " rows");
    }
  }

  private static String required(Map<String, String> row, String column) throws IOException {
    String v = row.get(column);
    if (v == null) {
      throw new IOException("DFA: column missing from file: " + column);
    }
    return v;
  }

  private static Long number(Map<String, String> row, String column) throws IOException {
    String v = required(row, column);
    return v.isEmpty() ? null : Long.valueOf(v);
  }
}
