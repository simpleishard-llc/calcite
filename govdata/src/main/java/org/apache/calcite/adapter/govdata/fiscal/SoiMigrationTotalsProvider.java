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

import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PushbackInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * DataProvider for {@code county_migration_totals}: the published per-county summary rows
 * of the IRS SOI county migration files, which {@link SoiMigrationProvider} drops.
 *
 * <p>Reads {@code countyoutflow{YYZZ}.csv} (focal county = Y1, bucket = Y2) and
 * {@code countyinflow{YYZZ}.csv} (focal county = Y2, bucket = Y1). In both files the focal
 * county is the first column pair and the bucket the second pair, so the same parse serves
 * both. Bucket rows are the totals (state FIPS 96/97/98), the regional "other flows" rows
 * (58/59), the foreign "other flows" rows (57) and the non-migrant row (bucket = focal
 * county). County-pair rows are not emitted (see {@code county_migration_flows}). State and
 * national rows (focal county 000) are not emitted. A cell the IRS suppresses (-1) is
 * emitted with null measures and {@code suppressed = true}. A bucket code this class does
 * not know fails the load.
 *
 * <p>The 2011-12 and 2012-13 files list "Foreign - other flows" twice for some counties; the two
 * rows are parts of that county's foreign total, so they are emitted as one row holding their sum
 * (a suppressed part contributes nothing). Those rows are therefore emitted after the other rows
 * of their file. A repeat with identical values is dropped in every bucket; a differing repeat in
 * any other bucket fails the load.
 */
public class SoiMigrationTotalsProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(SoiMigrationTotalsProvider.class);

  private static final String[] REQUIRED = {
      "y1_statefips", "y1_countyfips", "y2_statefips", "y2_countyfips", "n1", "n2", "agi"};

  private static final String[] LEGACY_HEADERS = {
      "state_code_origin", "county_code_origin", "state_code_dest", "county_code_dest",
      "state_abbrv", "county_name", "return_num", "exmpt_num", "aggr_agi"};

  private static final String[] LEGACY_ALIASES = {
      "state_code_origin", "y1_statefips",
      "county_code_origin", "y1_countyfips",
      "state_code_dest", "y2_statefips",
      "county_code_dest", "y2_countyfips",
      "county_name", "y2_countyname",
      "return_num", "n1",
      "exmpt_num", "n2",
      "aggr_agi", "agi"};

  private static final byte[] UTF8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

  private static final String BASE = "https://www.irs.gov/pub/irs-soi/county";

  /** Bucket code ("SS/CCC") to bucket name. */
  private static final Map<String, String> BUCKETS = new HashMap<String, String>();

  static {
    BUCKETS.put("96/000", "total_us_and_foreign");
    BUCKETS.put("97/000", "total_us");
    BUCKETS.put("97/001", "total_same_state");
    BUCKETS.put("97/003", "total_different_state");
    BUCKETS.put("98/000", "total_foreign");
    BUCKETS.put("58/000", "other_flows_same_state");
    BUCKETS.put("59/000", "other_flows_different_state");
    BUCKETS.put("59/001", "other_flows_northeast");
    BUCKETS.put("59/003", "other_flows_midwest");
    BUCKETS.put("59/005", "other_flows_south");
    BUCKETS.put("59/007", "other_flows_west");
    BUCKETS.put("57/001", "foreign_overseas");
    BUCKETS.put("57/003", "foreign_puerto_rico");
    BUCKETS.put("57/005", "foreign_apo_fpo");
    BUCKETS.put("57/007", "foreign_virgin_islands");
    BUCKETS.put("57/009", "foreign_other_flows");
  }

  /** The one bucket a file may list as two parts. */
  private static final String SPLIT_BUCKET = "foreign_other_flows";

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String year = variables.get("effective_year");
    if (year == null || year.isEmpty()) {
      year = variables.get("year");
    }
    if (year == null || year.isEmpty()) {
      throw new IOException("county_migration_totals: no year in dimension variables " + variables);
    }
    int yr = Integer.parseInt(year.trim());
    final String pair = FiscalHttp.twoDigitYear(String.valueOf(yr - 1))
        + FiscalHttp.twoDigitYear(String.valueOf(yr));
    final String[] urls = {BASE + "outflow" + pair + ".csv", BASE + "inflow" + pair + ".csv"};
    final String[] directions = {"outflow", "inflow"};
    LOGGER.info("county_migration_totals: fetching {} and {}", urls[0], urls[1]);

    return new Iterator<Map<String, Object>>() {
      private int fileIndex = -1;
      private BufferedReader reader;
      private Map<String, Integer> idx;
      private Map<String, Object> nextRow;
      private final Map<String, String> seen = new HashMap<String, String>();
      /** {@link #SPLIT_BUCKET} rows of the open file, held until all their parts are read. */
      private final Map<String, Map<String, Object>> held =
          new LinkedHashMap<String, Map<String, Object>>();
      private Iterator<Map<String, Object>> draining;
      private boolean done;

      private boolean openNext() throws IOException {
        if (reader != null) {
          reader.close();
          reader = null;
        }
        fileIndex++;
        if (fileIndex >= urls.length) {
          return false;
        }
        reader = decode(open(rawCache, urls[fileIndex]));
        String headerRecord = CsvRecordReader.readRecord(reader);
        if (headerRecord == null) {
          throw new IOException("county_migration_totals: empty CSV at " + urls[fileIndex]);
        }
        idx = canonicalIndex(FiscalHttp.headerIndex(CsvRecordReader.splitFields(headerRecord, ',')));
        for (String req : REQUIRED) {
          FiscalHttp.required(idx, req, urls[fileIndex]);
        }
        return true;
      }

      private void advance() {
        if (nextRow != null || done) {
          return;
        }
        try {
          while (true) {
            if (draining != null) {
              if (draining.hasNext()) {
                nextRow = draining.next();
                return;
              }
              draining = null;
              held.clear();
            }
            if (reader == null && !openNext()) {
              done = true;
              return;
            }
            String record;
            while ((record = CsvRecordReader.readRecord(reader)) != null) {
              List<String> cols = CsvRecordReader.splitFields(record, ',');
              if (record.isEmpty()) {
                continue;  // the 2007-08 .. 2009-10 files end with an empty line
              }
              Map<String, Object> row =
                  toRow(cols, idx, directions[fileIndex], urls[fileIndex]);
              if (row != null && !isRepeat(row, urls[fileIndex])) {
                if (SPLIT_BUCKET.equals(row.get("bucket"))) {
                  hold(row);
                  continue;
                }
                nextRow = row;
                return;
              }
            }
            reader.close();
            reader = null;
            draining = held.values().iterator();
          }
        } catch (IOException e) {
          throw new RuntimeException("county_migration_totals: streaming failed at "
              + (fileIndex >= 0 && fileIndex < urls.length ? urls[fileIndex] : "?"), e);
        }
      }

      /** True for a row already read with identical values; a differing repeat may fail. */
      private boolean isRepeat(Map<String, Object> row, String url) {
        String key = row.get("county_fips") + "|" + row.get("direction") + "|" + row.get("bucket");
        String signature = row.get("num_returns") + "|" + row.get("num_individuals") + "|"
            + row.get("agi");
        String previous = seen.put(key, signature);
        if (previous == null) {
          return false;
        }
        if (previous.equals(signature)) {
          return true;
        }
        if (SPLIT_BUCKET.equals(row.get("bucket"))) {
          return false;
        }
        throw new IllegalStateException("county_migration_totals: " + url + " lists " + key
            + " twice with different values (" + previous + " vs " + signature + ")");
      }

      private void hold(Map<String, Object> row) {
        String county = (String) row.get("county_fips");
        Map<String, Object> part = held.get(county);
        if (part == null || Boolean.TRUE.equals(part.get("suppressed"))) {
          held.put(county, row);
        } else if (!Boolean.TRUE.equals(row.get("suppressed"))) {
          part.put("num_returns", (Long) part.get("num_returns") + (Long) row.get("num_returns"));
          part.put("num_individuals",
              (Long) part.get("num_individuals") + (Long) row.get("num_individuals"));
          part.put("agi", (Double) part.get("agi") + (Double) row.get("agi"));
        }
      }

      @Override public boolean hasNext() {
        advance();
        return nextRow != null;
      }

      @Override public Map<String, Object> next() {
        advance();
        if (nextRow == null) {
          throw new NoSuchElementException();
        }
        Map<String, Object> row = nextRow;
        nextRow = null;
        return row;
      }
    };
  }

  private static InputStream open(RawCache rawCache, String url) throws IOException {
    try {
      return rawCache.openStream(url);
    } catch (FileNotFoundException e) {
      throw new IOException("county_migration_totals: HTTP 404 for " + url, e);
    }
  }

  private static BufferedReader decode(InputStream raw) throws IOException {
    PushbackInputStream in = new PushbackInputStream(raw, UTF8_BOM.length);
    byte[] head = new byte[UTF8_BOM.length];
    int n = in.readNBytes(head, 0, head.length);
    if (n == UTF8_BOM.length && Arrays.equals(head, UTF8_BOM)) {
      return new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
    }
    in.unread(head, 0, n);
    return new BufferedReader(new InputStreamReader(in, StandardCharsets.ISO_8859_1));
  }

  /** Maps the 2007-08 .. 2010-11 header set onto the canonical names (see SoiMigrationProvider). */
  static Map<String, Integer> canonicalIndex(Map<String, Integer> idx) {
    for (String legacy : LEGACY_HEADERS) {
      if (!idx.containsKey(legacy)) {
        return idx;
      }
    }
    Map<String, Integer> canonical = new HashMap<String, Integer>();
    for (int i = 0; i < LEGACY_ALIASES.length; i += 2) {
      canonical.put(LEGACY_ALIASES[i + 1], idx.get(LEGACY_ALIASES[i]));
    }
    return canonical;
  }

  /** Returns null for a state/national row or a county-pair row. */
  private static Map<String, Object> toRow(List<String> cols, Map<String, Integer> idx,
      String direction, String url) {
    boolean outflow = "outflow".equals(direction);
    String focalPrefix = outflow ? "y1_" : "y2_";
    String bucketPrefix = outflow ? "y2_" : "y1_";
    String fSt = FiscalHttp.str(FiscalHttp.cell(cols, FiscalHttp.col(idx, focalPrefix + "statefips")));
    String fCo = FiscalHttp.str(FiscalHttp.cell(cols, FiscalHttp.col(idx, focalPrefix + "countyfips")));
    String bSt = FiscalHttp.str(FiscalHttp.cell(cols, FiscalHttp.col(idx, bucketPrefix + "statefips")));
    String bCo = FiscalHttp.str(FiscalHttp.cell(cols, FiscalHttp.col(idx, bucketPrefix + "countyfips")));
    if (fSt == null || fCo == null || bSt == null || bCo == null) {
      throw new IllegalStateException("county_migration_totals: " + url + " row with a blank FIPS: " + cols);
    }
    fSt = FiscalHttp.pad(fSt, 2);
    fCo = FiscalHttp.pad(fCo, 3);
    bSt = FiscalHttp.pad(bSt, 2);
    bCo = FiscalHttp.pad(bCo, 3);
    if (Integer.parseInt(fSt) >= 57 || "000".equals(fCo)) {
      return null;  // state or national summary row
    }
    String bucket;
    if (Integer.parseInt(bSt) >= 57) {
      bucket = BUCKETS.get(bSt + "/" + bCo);
      if (bucket == null) {
        throw new IllegalStateException("county_migration_totals: " + url
            + " has an unknown bucket code " + bSt + "/" + bCo + " for county " + fSt + fCo);
      }
    } else if (fSt.equals(bSt) && fCo.equals(bCo)) {
      if (!outflow) {
        return null;  // the non-migrant row is identical in both files; keep the outflow copy
      }
      bucket = "non_migrants";
    } else {
      return null;  // county-pair row
    }
    Long n1 = FiscalHttp.toLong(FiscalHttp.cell(cols, FiscalHttp.col(idx, "n1")));
    Long n2 = FiscalHttp.toLong(FiscalHttp.cell(cols, FiscalHttp.col(idx, "n2")));
    Double agi = FiscalHttp.toDouble(FiscalHttp.cell(cols, FiscalHttp.col(idx, "agi")));
    boolean suppressed = n1 != null && n1.longValue() < 0;
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("state_fips", fSt);
    row.put("county_fips", fSt + fCo);
    row.put("direction", direction);
    row.put("bucket", bucket);
    row.put("num_returns", suppressed ? null : n1);
    row.put("num_individuals", suppressed ? null : n2);
    row.put("agi", suppressed ? null : agi);
    row.put("suppressed", Boolean.valueOf(suppressed));
    return row;
  }
}
