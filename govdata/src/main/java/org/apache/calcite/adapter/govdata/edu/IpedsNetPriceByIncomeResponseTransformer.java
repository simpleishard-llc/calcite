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
package org.apache.calcite.adapter.govdata.edu;

import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Transformer for the IPEDS average net price by family-income band, from the NCES
 * {@code SFA{yy1}{yy2}.zip} bulk file (academic years up to 2022-23) and from
 * {@code COST2_{year}.zip} beside it (2023-24 on, the same split as
 * {@link IpedsFinancialAidResponseTransformer}).
 *
 * <p>The survey year's net price for students awarded Title IV aid is reported in five income
 * bands. NCES reports it under two column families that never overlap: {@code NPIS4{band}2} for
 * public institutions and {@code NPT4{band}2} for private not-for-profit and for-profit ones.
 * The row's {@code price_basis} records which family the institution reported. An institution
 * that reported neither (no first-time full-time Title IV cohort) produces no row. An
 * institution reporting both families fails the load, because the table cannot say which one is
 * the price. A file lacking a column it is expected to carry fails the load.
 */
public class IpedsNetPriceByIncomeResponseTransformer implements StreamingResponseTransformer {

  /** First academic-year-ending vintage whose net prices are in the COST2 file. */
  static final int FIRST_COST2_YEAR = IpedsFinancialAidResponseTransformer.FIRST_COST2_YEAR;

  private static final String[] BAND_COLUMNS = {
      "net_price_income_0_30k", "net_price_income_30k_48k", "net_price_income_48k_75k",
      "net_price_income_75k_110k", "net_price_income_110k_plus"};

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String yearStr = context.getDimensionValues().get("effective_year");
    if (yearStr == null || yearStr.isEmpty()) {
      yearStr = context.getDimensionValues().get("year");
    }
    final int year = Integer.parseInt(yearStr);
    String url = context.getUrl();
    String prefix;
    if (year >= FIRST_COST2_YEAR) {
      url = url.substring(0, url.lastIndexOf('/') + 1) + "COST2_" + year + ".zip";
      prefix = "cost2_" + year;
    } else {
      prefix = String.format(Locale.ROOT, "sfa%02d%02d", (year - 1) % 100, year % 100);
    }

    File tempZip = IpedsFinancialsResponseTransformer.downloadToTemp(url);
    try {
      String entryName = findCsvEntry(tempZip, prefix);
      if (entryName == null) {
        throw new IOException("No " + prefix + ".csv in ZIP from " + url);
      }
      try (ZipFile zf = new ZipFile(tempZip);
           BufferedReader reader = new BufferedReader(
               new InputStreamReader(zf.getInputStream(zf.getEntry(entryName)),
                   StandardCharsets.UTF_8))) {
        return readRows(reader, year, entryName).iterator();
      }
    } finally {
      tempZip.delete();
    }
  }

  private static List<Map<String, Object>> readRows(BufferedReader reader, int year, String file)
      throws IOException {
    String headerLine = CsvRecordReader.readRecord(reader);
    if (headerLine == null) {
      throw new IOException("Empty IPEDS CSV " + file);
    }
    if (!headerLine.isEmpty() && headerLine.charAt(0) == '\uFEFF') {
      headerLine = headerLine.substring(1);
    }
    String[] header = IpedsFinancialsResponseTransformer.parseCsvLine(headerLine);
    Map<String, Integer> index = new HashMap<String, Integer>();
    for (int i = 0; i < header.length; i++) {
      index.put(header[i].trim().toUpperCase(Locale.ROOT), i);
    }
    List<String> missing = new ArrayList<String>();
    missing.add("UNITID");
    for (int band = 1; band <= BAND_COLUMNS.length; band++) {
      missing.add("NPIS4" + band + "2");
      missing.add("NPT4" + band + "2");
    }
    missing.removeAll(index.keySet());
    if (!missing.isEmpty()) {
      throw new IOException("IPEDS file " + file + " has no column " + missing);
    }

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    String line;
    while ((line = CsvRecordReader.readRecord(reader)) != null) {
      String[] values = IpedsFinancialsResponseTransformer.parseCsvLine(line);
      String unitid = cell(values, index.get("UNITID"));
      if (unitid == null) {
        continue;
      }
      Map<String, Object> publicPrices = prices(values, index, "NPIS4");
      Map<String, Object> privatePrices = prices(values, index, "NPT4");
      if (publicPrices != null && privatePrices != null) {
        throw new IOException("IPEDS file " + file + " unitid " + unitid
            + " reports net price by income under both NPIS4 and NPT4");
      }
      Map<String, Object> prices = publicPrices != null ? publicPrices : privatePrices;
      if (prices == null) {
        continue;
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", year);
      row.put("unitid", Integer.valueOf(unitid));
      row.put("price_basis", publicPrices != null ? "public" : "private");
      row.putAll(prices);
      rows.add(row);
    }
    return rows;
  }

  /** The five band prices of one column family, or null when every band is blank. */
  private static Map<String, Object> prices(String[] values, Map<String, Integer> index,
      String family) {
    Map<String, Object> out = new LinkedHashMap<String, Object>();
    boolean any = false;
    for (int band = 1; band <= BAND_COLUMNS.length; band++) {
      String raw = cell(values, index.get(family + band + "2"));
      out.put(BAND_COLUMNS[band - 1], raw == null ? null : Integer.valueOf(raw));
      any |= raw != null;
    }
    return any ? out : null;
  }

  /** The trimmed cell, or null for IPEDS "not reported" (blank or dot). */
  private static String cell(String[] values, int position) {
    if (position >= values.length) {
      return null;
    }
    String raw = values[position].trim();
    return raw.isEmpty() || ".".equals(raw) ? null : raw;
  }

  private static String findCsvEntry(File tempZip, String prefix) throws IOException {
    String preferred = null;
    String base = null;
    try (ZipFile zf = new ZipFile(tempZip)) {
      Enumeration<? extends ZipEntry> entries = zf.entries();
      while (entries.hasMoreElements()) {
        String name = entries.nextElement().getName();
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.equals(prefix + "_rv.csv")) {
          preferred = name;
        } else if (lower.equals(prefix + ".csv")) {
          base = name;
        }
      }
    }
    return preferred != null ? preferred : base;
  }
}
