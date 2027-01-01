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
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DataProvider for {@code state_migration_by_income_class}: the IRS SOI gross migration file
 * {@code {YYZZ}inmigall.csv}, 2011-12 onward. The file has one row per state and AGI class
 * (0 = all classes) and one column per (return group, measure, age class of the primary
 * taxpayer; 0 = all ages). Each of those combinations becomes one output row.
 */
public class SoiStateMigrationIncomeProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(SoiStateMigrationIncomeProvider.class);

  private static final String[] AGI_CLASSES = {
      "All AGI classes", "$1 under $10,000", "$10,000 under $25,000", "$25,000 under $50,000",
      "$50,000 under $75,000", "$75,000 under $100,000", "$100,000 under $200,000",
      "$200,000 or more"};

  private static final String[] AGE_CLASSES = {
      "All ages", "Under 26", "26 under 35", "35 under 45", "45 under 55", "55 under 65",
      "65 and over"};

  /** Column prefix in the file, and the flow name it is loaded as. */
  private static final String[][] FLOWS = {
      {"total", "total"}, {"nonmig", "non_migrants"}, {"outflow", "outflow"},
      {"inflow", "inflow"}, {"samest", "same_state"}};

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String pair =
        SoiStateMigrationProvider.yearPair("state_migration_by_income_class", variables);
    String url = "https://www.irs.gov/pub/irs-soi/" + pair + "inmigall.csv";
    LOGGER.info("state_migration_by_income_class: fetching {}", url);
    BufferedReader reader;
    try {
      reader = SoiMigrationTotalsProvider.decode(rawCache.openStream(url));
    } catch (FileNotFoundException e) {
      throw new IOException("state_migration_by_income_class: HTTP 404 for " + url, e);
    }
    try {
      return parse(reader, url).iterator();
    } finally {
      reader.close();
    }
  }

  static List<Map<String, Object>> parse(BufferedReader reader, String url) throws IOException {
    String headerRecord = CsvRecordReader.readRecord(reader);
    if (headerRecord == null) {
      throw new IOException("state_migration_by_income_class: empty CSV at " + url);
    }
    Map<String, Integer> idx =
        FiscalHttp.headerIndex(CsvRecordReader.splitFields(headerRecord, ','));
    int stateCol = FiscalHttp.required(idx, "statefips", url);
    int stubCol = FiscalHttp.required(idx, "agi_stub", url);

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    String record;
    while ((record = CsvRecordReader.readRecord(reader)) != null) {
      List<String> cols = CsvRecordReader.splitFields(record, ',');
      String state = FiscalHttp.str(FiscalHttp.cell(cols, stateCol));
      if (state == null) {
        continue;  // blank trailing line
      }
      int stub = Integer.parseInt(FiscalHttp.str(FiscalHttp.cell(cols, stubCol)));
      if (stub < 0 || stub >= AGI_CLASSES.length) {
        throw new IllegalStateException("state_migration_by_income_class: " + url
            + " has an unknown agi_stub " + stub);
      }
      for (String[] flow : FLOWS) {
        for (int age = 0; age < AGE_CLASSES.length; age++) {
          Map<String, Object> row = new LinkedHashMap<String, Object>();
          row.put("state_fips", FiscalHttp.pad(state, 2));
          row.put("agi_stub", Integer.valueOf(stub));
          row.put("agi_class", AGI_CLASSES[stub]);
          row.put("age_stub", Integer.valueOf(age));
          row.put("age_class", AGE_CLASSES[age]);
          row.put("flow", flow[1]);
          row.put("num_returns",
              FiscalHttp.toLong(cell(cols, idx, flow[0] + "_n1_" + age, url)));
          row.put("num_individuals",
              FiscalHttp.toLong(cell(cols, idx, flow[0] + "_n2_" + age, url)));
          row.put("agi_year1",
              FiscalHttp.toDouble(cell(cols, idx, flow[0] + "_y1_agi_" + age, url)));
          row.put("agi_year2",
              FiscalHttp.toDouble(cell(cols, idx, flow[0] + "_y2_agi_" + age, url)));
          rows.add(row);
        }
      }
    }
    if (rows.isEmpty()) {
      throw new IOException("state_migration_by_income_class: no data rows at " + url);
    }
    return rows;
  }

  private static String cell(List<String> cols, Map<String, Integer> idx, String header,
      String url) throws IOException {
    return FiscalHttp.cell(cols, FiscalHttp.required(idx, header, url));
  }
}
