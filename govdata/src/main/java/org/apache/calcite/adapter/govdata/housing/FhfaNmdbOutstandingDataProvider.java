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
package org.apache.calcite.adapter.govdata.housing;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * FHFA National Mortgage Database (NMDB) Outstanding Residential Mortgage Statistics: the
 * quarterly "all" CSV (national, census region/division, rural/non-rural and state geographies,
 * 2013Q1 onward) published as a ~3.8 MB zip with a single ~55 MB CSV inside. The file is long
 * format; each CSV line becomes one row. Header is
 * {@code SOURCE,FREQUENCY,GEOLEVEL,GEOID,GEONAME,MARKET,PERIOD,YEAR,QUARTER,MONTH,SUPPRESSED,
 * SERIESID,VALUE1,VALUE2} and is checked exactly; the CSV has no quoted fields.
 */
public class FhfaNmdbOutstandingDataProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(FhfaNmdbOutstandingDataProvider.class);

  private static final String URL =
      "https://www.fhfa.gov/document/d/nmdb/nmdb-outstanding-mortgage-statistics-all-quarterly.zip";
  private static final String REFERER = "https://www.fhfa.gov/data/nmdb";
  private static final String HEADER =
      "SOURCE,FREQUENCY,GEOLEVEL,GEOID,GEONAME,MARKET,PERIOD,YEAR,QUARTER,MONTH,SUPPRESSED,"
          + "SERIESID,VALUE1,VALUE2";
  private static final int FIELDS = 14;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    LOGGER.info("FhfaNmdbOutstandingDataProvider: fetching {} from {}", config.getName(), URL);
    File tmp = FhfaDownload.toTempFile(URL, ".zip", REFERER);
    final List<Object[]> rows = new ArrayList<Object[]>(560_000);
    try {
      readZip(tmp, rows);
    } finally {
      Files.deleteIfExists(tmp.toPath());
    }
    if (rows.isEmpty()) {
      throw new IOException("fhfa nmdb outstanding: CSV parsed to zero rows");
    }
    LOGGER.info("FhfaNmdbOutstandingDataProvider: {} rows", rows.size());
    final Iterator<Object[]> it = rows.iterator();
    return new Iterator<Map<String, Object>>() {
      @Override public boolean hasNext() {
        return it.hasNext();
      }

      @Override public Map<String, Object> next() {
        Object[] r = it.next();
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("type", "nmdb_outstanding_mortgages");
        row.put("geo_level", r[0]);
        row.put("geo_id", r[1]);
        row.put("geo_name", r[2]);
        row.put("market", r[3]);
        row.put("period", r[4]);
        row.put("data_year", r[5]);
        row.put("quarter", r[6]);
        row.put("month", r[7]);
        row.put("suppressed", r[8]);
        row.put("series_id", r[9]);
        row.put("value_loan_weighted", r[10]);
        row.put("value_upb_weighted", r[11]);
        return row;
      }
    };
  }

  private static void readZip(File zip, List<Object[]> out) throws IOException {
    try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zip.toPath()))) {
      ZipEntry entry;
      while ((entry = zis.getNextEntry()) != null) {
        if (entry.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".csv")) {
          BufferedReader reader =
              new BufferedReader(new InputStreamReader(zis, StandardCharsets.UTF_8));
          readCsv(reader, out);
          return;
        }
      }
    }
    throw new IOException("fhfa nmdb outstanding: no .csv entry in " + URL);
  }

  private static void readCsv(BufferedReader reader, List<Object[]> out) throws IOException {
    String header = reader.readLine();
    if (header == null || !HEADER.equals(header.replace("\uFEFF", "").trim())) {
      throw new IOException("fhfa nmdb outstanding: unexpected CSV header '" + header + "'");
    }
    String line;
    int lineNo = 1;
    while ((line = reader.readLine()) != null) {
      lineNo++;
      if (line.trim().isEmpty()) {
        continue;
      }
      String[] f = line.split(",", -1);
      if (f.length != FIELDS) {
        throw new IOException("fhfa nmdb outstanding: line " + lineNo + " has " + f.length
            + " fields, expected " + FIELDS);
      }
      String where = "line " + lineNo;
      out.add(new Object[] {f[2], f[3], f[4], f[5], f[6],
          Integer.valueOf(f[7].trim()), Integer.valueOf(f[8].trim()),
          Integer.valueOf(f[9].trim()), Integer.valueOf(f[10].trim()), f[11],
          FhfaDownload.number(f[12], "VALUE1 on " + where),
          FhfaDownload.number(f[13], "VALUE2 on " + where)});
    }
  }
}
