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

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DataProvider for {@code state_migration_flows}: the IRS SOI state-to-state migration files
 * {@code stateinflow{YYZZ}.csv} (focal state = Y2) and {@code stateoutflow{YYZZ}.csv} (focal
 * state = Y1), 2011-12 onward.
 *
 * <p>Each file lists, per focal state, its totals (state codes 96, 97, 98), the non-migrant row
 * (partner = focal state) and one row per partner state. Rules:
 * <ul>
 *   <li>The non-migrant row is identical in both files; the outflow copy is kept.</li>
 *   <li>Code 97 is both the US total and the "Same State" total (from 2013-14); the published
 *       name tells them apart.</li>
 *   <li>Code 57 ("Foreign") repeats the foreign total (98). It is not emitted, and the load fails
 *       if the two differ.</li>
 *   <li>A cell the IRS suppresses (-1) is emitted with null measures and
 *       {@code suppressed = true}.</li>
 *   <li>Any other code fails the load, except the one stray row documented at
 *       {@link #isStrayRow}.</li>
 * </ul>
 */
public class SoiStateMigrationProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(SoiStateMigrationProvider.class);

  private static final String BASE = "https://www.irs.gov/pub/irs-soi/state";

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String pair = yearPair("state_migration_flows", variables);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (String direction : new String[] {"outflow", "inflow"}) {
      String url = BASE + direction + pair + ".csv";
      LOGGER.info("state_migration_flows: fetching {}", url);
      BufferedReader reader;
      try {
        reader = SoiMigrationTotalsProvider.decode(rawCache.openStream(url));
      } catch (FileNotFoundException e) {
        throw new IOException("state_migration_flows: HTTP 404 for " + url, e);
      }
      try {
        rows.addAll(parse(reader, direction, url));
      } finally {
        reader.close();
      }
    }
    return rows.iterator();
  }

  /** The two-digit year pair of the file for this batch, e.g. effective year 2024 is "2324". */
  static String yearPair(String table, Map<String, String> variables) throws IOException {
    String year = variables.get("effective_year");
    if (year == null || year.isEmpty()) {
      year = variables.get("year");
    }
    if (year == null || year.isEmpty()) {
      throw new IOException(table + ": no year in dimension variables " + variables);
    }
    int yr = Integer.parseInt(year.trim());
    return FiscalHttp.twoDigitYear(String.valueOf(yr - 1))
        + FiscalHttp.twoDigitYear(String.valueOf(yr));
  }

  static List<Map<String, Object>> parse(BufferedReader reader, String direction, String url)
      throws IOException {
    boolean outflow = "outflow".equals(direction);
    String focalPrefix = outflow ? "y1_" : "y2_";
    String partnerPrefix = outflow ? "y2_" : "y1_";
    String headerRecord = CsvRecordReader.readRecord(reader);
    if (headerRecord == null) {
      throw new IOException("state_migration_flows: empty CSV at " + url);
    }
    Map<String, Integer> idx =
        FiscalHttp.headerIndex(CsvRecordReader.splitFields(headerRecord, ','));
    int focalCol = FiscalHttp.required(idx, focalPrefix + "statefips", url);
    int partnerCol = FiscalHttp.required(idx, partnerPrefix + "statefips", url);
    int nameCol = FiscalHttp.required(idx, partnerPrefix + "state_name", url);
    int n1Col = FiscalHttp.required(idx, "n1", url);
    int n2Col = FiscalHttp.required(idx, "n2", url);
    int agiCol = FiscalHttp.required(idx, "agi", url);

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Map<String, String> seen = new HashMap<String, String>();
    // Focal state to the measures of its code 98 and code 57 rows, compared after the file is read.
    Map<String, String> foreignTotals = new HashMap<String, String>();
    Map<String, String> foreignRows = new HashMap<String, String>();
    String record;
    while ((record = CsvRecordReader.readRecord(reader)) != null) {
      List<String> cols = CsvRecordReader.splitFields(record, ',');
      String focal = FiscalHttp.str(FiscalHttp.cell(cols, focalCol));
      String partner = FiscalHttp.str(FiscalHttp.cell(cols, partnerCol));
      if (focal == null && partner == null) {
        continue;  // blank trailing line
      }
      String name = FiscalHttp.str(FiscalHttp.cell(cols, nameCol));
      if (focal == null || partner == null || name == null) {
        throw new IllegalStateException("state_migration_flows: " + url
            + " row with a blank state code or name: " + cols);
      }
      focal = FiscalHttp.pad(focal, 2);
      partner = FiscalHttp.pad(partner, 2);
      Long n1 = FiscalHttp.toLong(FiscalHttp.cell(cols, n1Col));
      Long n2 = FiscalHttp.toLong(FiscalHttp.cell(cols, n2Col));
      Double agi = FiscalHttp.toDouble(FiscalHttp.cell(cols, agiCol));
      String signature = n1 + "|" + n2 + "|" + agi;

      String bucket;
      String partnerFips = null;
      int code = Integer.parseInt(partner);
      if (partner.equals(focal)) {
        if (!outflow) {
          continue;  // identical to the outflow file's row
        }
        bucket = "non_migrants";
      } else if (code <= 56) {
        bucket = "state";
        partnerFips = partner;
      } else if (code == 96) {
        bucket = "total_us_and_foreign";
      } else if (code == 97) {
        bucket = name.endsWith("Same State") ? "total_same_state" : "total_us";
      } else if (code == 98) {
        bucket = "total_foreign";
        foreignTotals.put(focal, signature);
      } else if (code == 57) {
        foreignRows.put(focal, signature);
        continue;
      } else if (isStrayRow(url, focal, partner, n1)) {
        LOGGER.warn("state_migration_flows: {} dropped the stray row {}", url, cols);
        continue;
      } else {
        throw new IllegalStateException("state_migration_flows: " + url
            + " has an unknown state code " + partner + " for state " + focal);
      }

      if (seen.put(focal + "|" + bucket + "|" + partnerFips, signature) != null) {
        throw new IllegalStateException("state_migration_flows: " + url + " lists "
            + focal + "/" + bucket + "/" + partnerFips + " twice");
      }
      boolean suppressed = n1 != null && n1.longValue() < 0;
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("state_fips", focal);
      row.put("direction", direction);
      row.put("bucket", bucket);
      row.put("partner_state_fips", partnerFips);
      row.put("num_returns", suppressed ? null : n1);
      row.put("num_individuals", suppressed ? null : n2);
      row.put("agi", suppressed ? null : agi);
      row.put("suppressed", Boolean.valueOf(suppressed));
      rows.add(row);
    }
    for (Map.Entry<String, String> e : foreignRows.entrySet()) {
      if (!e.getValue().equals(foreignTotals.get(e.getKey()))) {
        throw new IllegalStateException("state_migration_flows: " + url + " state " + e.getKey()
            + " code 57 (" + e.getValue() + ") differs from the foreign total ("
            + foreignTotals.get(e.getKey()) + ")");
      }
    }
    if (rows.isEmpty()) {
      throw new IOException("state_migration_flows: no data rows at " + url);
    }
    return rows;
  }

  /**
   * {@code stateinflow1112.csv} carries one row with partner code 72 (labelled "MA", name "72")
   * and 1 return, below the file's 10-return disclosure threshold. No other file has it.
   */
  private static boolean isStrayRow(String url, String focal, String partner, Long n1) {
    return url.endsWith("stateinflow1112.csv") && "44".equals(focal) && "72".equals(partner)
        && n1 != null && n1.longValue() == 1L;
  }
}
