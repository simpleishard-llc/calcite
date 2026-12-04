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

import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * DataProvider for {@code ag.ers_farm_income_forecast_history}: the ERS "Farm Income and Wealth
 * Statistics Data Archive", a compendium of the U.S. net farm income, net cash income and cash
 * receipts values published by each release since February 1977.
 *
 * <p>ERS updates the zip in place at a stable URL with each release, so it is not raw-cached.
 */
public class ErsFarmIncomeForecastHistoryProvider implements DataProvider {

  private static final String HEADER = "year,release_year,release_month,release_number,item,"
      + "amount,item_description,unit_desc,source";

  private static final List<String> MONTHS = Arrays.asList("jan", "feb", "mar", "apr", "may",
      "jun", "jul", "aug", "sep", "oct", "nov", "dec");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String url = config.getSource().getUrl();
    try (ZipInputStream zis =
        new ZipInputStream(CompleteBody.of(ErsFarmIncomeReleaseIndex.open(url)))) {
      ZipEntry entry;
      while ((entry = zis.getNextEntry()) != null) {
        if (entry.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
          return parse(new BufferedReader(
              new InputStreamReader(zis, StandardCharsets.ISO_8859_1))).iterator();
        }
      }
    }
    throw new IOException("ERS: no .csv entry inside " + url);
  }

  static List<Map<String, Object>> parse(BufferedReader reader) throws IOException {
    String header = reader.readLine();
    if (header == null || !HEADER.equals(header.trim())) {
      throw new IOException("ERS: unexpected data archive header: " + header);
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    String line;
    while ((line = reader.readLine()) != null) {
      if (line.isEmpty()) {
        continue;
      }
      String[] f = ErsFarmIncomeProvider.parseCsvLine(line);
      if (f.length != 9) {
        throw new IOException("ERS: data archive row with " + f.length + " fields: " + line);
      }
      int month = MONTHS.indexOf(f[2].trim().toLowerCase(Locale.ROOT)) + 1;
      if (month == 0) {
        throw new IOException("ERS: unknown release_month in data archive row: " + line);
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", Integer.valueOf(f[0].trim()));
      row.put("release_year", Integer.valueOf(f[1].trim()));
      row.put("release_month", month);
      row.put("release_number", Integer.valueOf(f[3].trim()));
      row.put("item", f[4].trim());
      row.put("amount", f[5].trim().isEmpty() ? null : Double.valueOf(f[5].trim()));
      row.put("item_description", f[6].trim());
      row.put("unit_desc", f[7].trim());
      row.put("source_publication", f[8].trim().isEmpty() ? null : f[8].trim());
      rows.add(row);
    }
    if (rows.isEmpty()) {
      throw new IOException("ERS: data archive holds no rows");
    }
    return rows;
  }
}
