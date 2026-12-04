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
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * DataProvider for {@code ag.ers_farm_income_releases}: the full data file of one ERS Farm Income
 * and Wealth Statistics release, selected by the {@code release_date} dimension.
 *
 * <p>Releases through November 2017 are plain CSV files, later ones are zips holding one CSV; all
 * are latin-1. Layout differences handled here:
 * <ul>
 *   <li>the November 2015 file has no {@code State} column; the state is read from characters 4-5
 *       of {@code artificialKey}, which equal {@code State} in every file that has both;</li>
 *   <li>the November 2015 and February 2016 files carry no GDP deflator, so it is null;</li>
 *   <li>the July 2018 revision of the February 2018 file repeats rows, identical except for the
 *       publication stamp; the first copy is kept. Repeats that disagree on a value fail.</li>
 * </ul>
 */
public class ErsFarmIncomeReleasesProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(ErsFarmIncomeReleasesProvider.class);

  private static final String[] REQUIRED = {
      "Year", "artificialKey", "VariableDescriptionTotal", "VariableDescriptionPart1",
      "VariableDescriptionPart2", "Amount", "unit_desc", "PublicationDate"
  };

  private static final Pattern STATE_CODE = Pattern.compile("[A-Z]{2}");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String releaseDate = variables.get("release_date");
    String url = ErsFarmIncomeReleaseIndex.fetch().get(releaseDate);
    if (url == null) {
      throw new IOException("ERS: no release file listed for release_date " + releaseDate);
    }
    LOGGER.info("ERS: release {} is {}", releaseDate, url);
    InputStream raw = rawCache.openStream(url,
        () -> CompleteBody.of(ErsFarmIncomeReleaseIndex.open(url)));
    return rows(openCsv(raw, url), releaseDate, url.substring(url.lastIndexOf('/') + 1));
  }

  private static BufferedReader openCsv(InputStream raw, String url) throws IOException {
    if (url.endsWith(".csv")) {
      return new BufferedReader(new InputStreamReader(raw, StandardCharsets.ISO_8859_1));
    }
    ZipInputStream zis = new ZipInputStream(raw);
    ZipEntry entry;
    while ((entry = zis.getNextEntry()) != null) {
      if (entry.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".csv")) {
        return new BufferedReader(new InputStreamReader(zis, StandardCharsets.ISO_8859_1));
      }
    }
    zis.close();
    throw new IOException("ERS: no .csv entry inside " + url);
  }

  static Iterator<Map<String, Object>> rows(final BufferedReader reader, final String releaseDate,
      final String releaseFile) throws IOException {
    String header = reader.readLine();
    if (header == null) {
      throw new IOException("ERS: empty file " + releaseFile);
    }
    String[] names = ErsFarmIncomeProvider.parseCsvLine(header);
    final Map<String, Integer> columns = new HashMap<String, Integer>();
    for (int i = 0; i < names.length; i++) {
      columns.put(names[i].trim(), i);
    }
    for (String required : REQUIRED) {
      if (!columns.containsKey(required)) {
        throw new IOException("ERS: column '" + required + "' missing from " + releaseFile
            + " — header=" + header);
      }
    }

    return new Iterator<Map<String, Object>>() {
      private final Map<String, String> seen = new HashMap<String, String>();
      private Map<String, Object> nextRow;
      private boolean done;
      private int repeats;

      private void advance() {
        if (nextRow != null || done) {
          return;
        }
        try {
          String line;
          while ((line = reader.readLine()) != null) {
            if (line.isEmpty()) {
              continue;
            }
            Map<String, Object> row =
                toRow(ErsFarmIncomeProvider.parseCsvLine(line), columns, releaseDate, releaseFile);
            String key = row.get("year") + "|" + row.get("artificial_key");
            String values = row.get("state") + "|" + row.get("amount") + "|" + row.get("unit_desc")
                + "|" + row.get("gdp_deflator");
            String previous = seen.put(key, values);
            if (previous == null) {
              nextRow = row;
              return;
            }
            if (!previous.equals(values)) {
              throw new IOException("ERS: conflicting rows for " + key + " in " + releaseFile
                  + ": " + previous + " vs " + values);
            }
            repeats++;
          }
          done = true;
          reader.close();
          if (repeats > 0) {
            LOGGER.info("ERS: {} repeated rows dropped from {}", repeats, releaseFile);
          }
        } catch (IOException e) {
          throw new RuntimeException("ERS: failed reading " + releaseFile, e);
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

  private static Map<String, Object> toRow(String[] fields, Map<String, Integer> columns,
      String releaseDate, String releaseFile) throws IOException {
    if (fields.length != columns.size()) {
      throw new IOException("ERS: expected " + columns.size() + " fields, got " + fields.length
          + " in " + releaseFile);
    }
    String key = value(fields, columns, "artificialKey");
    String year = value(fields, columns, "Year");
    if (key == null || year == null) {
      throw new IOException("ERS: row without Year or artificialKey in " + releaseFile);
    }
    String state;
    if (columns.containsKey("State")) {
      state = value(fields, columns, "State");
    } else {
      if (key.length() < 5 || !STATE_CODE.matcher(key.substring(3, 5)).matches()) {
        throw new IOException("ERS: no state code in artificialKey '" + key + "' of "
            + releaseFile);
      }
      state = key.substring(3, 5);
    }
    String amount = value(fields, columns, "Amount");
    String deflator = columns.containsKey("ChainType_GDP_Deflator")
        ? value(fields, columns, "ChainType_GDP_Deflator") : null;

    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("release_date", releaseDate);
    row.put("release_file", releaseFile);
    row.put("year", Integer.valueOf(year));
    row.put("state", state);
    row.put("artificial_key", key);
    row.put("variable_description_total", value(fields, columns, "VariableDescriptionTotal"));
    row.put("category", value(fields, columns, "VariableDescriptionPart1"));
    row.put("subcategory", value(fields, columns, "VariableDescriptionPart2"));
    row.put("amount", amount == null ? null : Double.valueOf(amount));
    row.put("unit_desc", value(fields, columns, "unit_desc"));
    row.put("publication_date", value(fields, columns, "PublicationDate"));
    row.put("gdp_deflator", deflator == null ? null : Double.valueOf(deflator));
    return row;
  }

  /** Field text with ERS's space and non-breaking-space padding removed; blank is null. */
  private static String value(String[] fields, Map<String, Integer> columns, String name) {
    String s = fields[columns.get(name)].replace(' ', ' ').trim();
    return s.isEmpty() ? null : s;
  }
}
