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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * DataProvider for {@code ag.ers_meat_supply_disappearance}: the supply-and-disappearance CSV
 * inside USDA ERS's "Livestock and Meat Domestic Data" machine-readable zip.
 *
 * <p>The zip holds the whole history (annual from 1970, quarterly from 1989), so the table does
 * one fetch and partitions by each row's {@code year}. The landing page link carries a
 * {@code ?v=} version that changes with each release; the raw cache is keyed on that full URL.
 */
public class ErsMeatSupplyDisappearanceProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(ErsMeatSupplyDisappearanceProvider.class);

  private static final String HOST = "https://www.ers.usda.gov";
  private static final String ENTRY_NAME = "Meat-Supply-Disappearance.csv";

  /**
   * The file's marker for a series it does not publish: veal imports and exports from 1989,
   * which are counted in beef from that year.
   */
  private static final String NOT_PUBLISHED = "NA";

  private static final Pattern ZIP_LINK = Pattern.compile(
      "href=\"(/media/[0-9]+/livestock-domestic-data-machine-readable-files\\.zip[^\"]*)\"",
      Pattern.CASE_INSENSITIVE);

  private static final String[] HEADER = {
      "commodity_desc", "attribute_desc", "unit_desc", "year_id", "timeperiod_id",
      "timeperiod_desc", "amount"
  };

  /** ERS time-period codes: 13-16 are quarters 1-4, 17 is the calendar year. */
  private static final int FIRST_QUARTER_CODE = 13;
  private static final int LAST_QUARTER_CODE = 16;
  private static final int ANNUAL_CODE = 17;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String landingUrl = config.getSource().getUrl();
    final String zipUrl = resolveZipUrl(landingUrl);
    LOGGER.info("ERS meat supply: current release zip resolved to {}", zipUrl);
    try (InputStream raw = rawCache.openStream(zipUrl,
        () -> CompleteBody.of(ErsFarmIncomeReleaseIndex.open(zipUrl)))) {
      ZipInputStream zis = new ZipInputStream(raw);
      ZipEntry entry;
      while ((entry = zis.getNextEntry()) != null) {
        if (entry.getName().endsWith("/" + ENTRY_NAME) || entry.getName().equals(ENTRY_NAME)) {
          return rows(new BufferedReader(new InputStreamReader(zis, StandardCharsets.UTF_8)))
              .iterator();
        }
      }
    }
    throw new IOException("ERS meat supply: no " + ENTRY_NAME + " inside " + zipUrl);
  }

  /** Reads the landing page (never cached, so a new release is discovered) for the zip link. */
  private static String resolveZipUrl(String landingUrl) throws IOException {
    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    try (InputStream in = CompleteBody.of(ErsFarmIncomeReleaseIndex.open(landingUrl))) {
      byte[] chunk = new byte[8192];
      int n;
      while ((n = in.read(chunk)) != -1) {
        buf.write(chunk, 0, n);
      }
    }
    Matcher m = ZIP_LINK.matcher(new String(buf.toByteArray(), StandardCharsets.UTF_8));
    if (!m.find()) {
      throw new IOException("ERS meat supply: no machine-readable zip link on " + landingUrl);
    }
    return HOST + m.group(1);
  }

  static List<Map<String, Object>> rows(BufferedReader reader) throws IOException {
    String header = reader.readLine();
    if (header == null) {
      throw new IOException("ERS meat supply: empty " + ENTRY_NAME);
    }
    if (header.startsWith("﻿")) {
      header = header.substring(1);
    }
    String[] names = ErsFarmIncomeProvider.parseCsvLine(header);
    Map<String, Integer> columns = new HashMap<String, Integer>();
    for (int i = 0; i < names.length; i++) {
      columns.put(names[i].trim(), i);
    }
    for (String required : HEADER) {
      if (!columns.containsKey(required)) {
        throw new IOException("ERS meat supply: column '" + required + "' missing, header="
            + header);
      }
    }
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    String line;
    while ((line = reader.readLine()) != null) {
      if (line.isEmpty()) {
        continue;
      }
      String[] fields = ErsFarmIncomeProvider.parseCsvLine(line);
      if (fields.length != names.length) {
        throw new IOException("ERS meat supply: expected " + names.length + " fields: " + line);
      }
      int code = Integer.parseInt(fields[columns.get("timeperiod_id")].trim());
      boolean quarter = code >= FIRST_QUARTER_CODE && code <= LAST_QUARTER_CODE;
      if (!quarter && code != ANNUAL_CODE) {
        throw new IOException("ERS meat supply: unexpected time period code " + code + ": " + line);
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", Integer.valueOf(fields[columns.get("year_id")].trim()));
      row.put("period_type", quarter ? "quarter" : "annual");
      row.put("quarter", quarter ? Integer.valueOf(code - FIRST_QUARTER_CODE + 1) : null);
      row.put("commodity", fields[columns.get("commodity_desc")].trim());
      row.put("attribute", fields[columns.get("attribute_desc")].trim());
      row.put("unit", fields[columns.get("unit_desc")].trim());
      String amount = fields[columns.get("amount")].trim();
      row.put("value", NOT_PUBLISHED.equals(amount) ? null : Double.valueOf(amount));
      out.add(row);
    }
    if (out.isEmpty()) {
      throw new IOException("ERS meat supply: " + ENTRY_NAME + " has a header and no rows");
    }
    return out;
  }
}
