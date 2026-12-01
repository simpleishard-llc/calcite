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
package org.apache.calcite.adapter.govdata.energy;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.file.etl.SkippedBatchException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Streams one year of the EAGLE-I county customers-out time series published by Oak Ridge
 * National Laboratory.
 *
 * <p>{@code source.url} is the Figshare article API for the dataset, whose file list gives the
 * download location, size and MD5 of {@code eaglei_outages_<year>.csv}. ORNL adds a year by
 * publishing a new article version, so a year absent from the list and later than every listed
 * year is not published yet. The raw-cache entry is keyed by the file's MD5.
 *
 * <p>Files hold up to about 26 million rows, so rows are parsed as they are consumed. The customer
 * count column is named {@code customers_out}, except in 2023 where it is {@code sum};
 * {@code total_customers} exists only in some years.
 */
public class EagleiCountyOutageProvider implements CachingDataProvider {

  private static final Pattern DATA_FILE = Pattern.compile("^eaglei_outages_(\\d{4})\\.csv$");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String effectiveYear = variables.get("effective_year");
    if (effectiveYear == null || effectiveYear.isEmpty()) {
      throw new IOException("EAGLE-I: effective_year dimension missing for " + config.getName());
    }
    int year = Integer.parseInt(effectiveYear);
    JsonNode file = dataFile(readArticle(config.getSource().getUrl()), year);
    String url = file.path("download_url").asText();
    String md5 = file.path("computed_md5").asText();
    long size = file.path("size").asLong();
    if (url.isEmpty() || md5.isEmpty() || size <= 0) {
      throw new IOException("EAGLE-I: incomplete file entry for " + year + ": " + file);
    }
    InputStream in = rawCache.openStream(url + "?md5=" + md5, () -> download(url, size));
    return new CsvRows(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)), year);
  }

  private static JsonNode readArticle(String url) throws IOException {
    HttpURLConnection conn = OutageDownloads.request(url, "GET");
    try (InputStream in = conn.getInputStream()) {
      return new ObjectMapper().readTree(in);
    }
  }

  /**
   * Returns the article's entry for the data file of {@code year}.
   *
   * @throws SkippedBatchException if {@code year} is later than every listed year
   * @throws IOException if the article lists no data file, or skips {@code year}
   */
  static JsonNode dataFile(JsonNode article, int year) throws IOException {
    int newest = 0;
    for (JsonNode file : article.path("files")) {
      Matcher m = DATA_FILE.matcher(file.path("name").asText());
      if (m.matches()) {
        int listed = Integer.parseInt(m.group(1));
        if (listed == year) {
          return file;
        }
        newest = Math.max(newest, listed);
      }
    }
    if (newest == 0) {
      throw new IOException("EAGLE-I: the article lists no eaglei_outages_<year>.csv file");
    }
    if (year > newest) {
      throw new SkippedBatchException("EAGLE-I: " + year + " is not published yet (newest is "
          + newest + ")");
    }
    throw new IOException("EAGLE-I: the article lists no data file for " + year);
  }

  /** Opens the file, failing at end of stream if fewer or more than {@code size} bytes came. */
  private static InputStream download(String url, final long size) throws IOException {
    return new FilterInputStream(OutageDownloads.request(url, "GET").getInputStream()) {
      private long count;

      @Override public int read() throws IOException {
        int b = super.read();
        check(b < 0 ? -1 : 1);
        return b;
      }

      @Override public int read(byte[] buf, int off, int len) throws IOException {
        int n = super.read(buf, off, len);
        check(n);
        return n;
      }

      private void check(int n) throws IOException {
        if (n >= 0) {
          count += n;
        } else if (count != size) {
          throw new IOException("EAGLE-I: received " + count + " of " + size + " bytes");
        }
      }
    };
  }

  /** Splits one CSV line, honouring double-quoted fields. */
  static List<String> split(String line) {
    List<String> fields = new ArrayList<String>();
    StringBuilder field = new StringBuilder();
    boolean quoted = false;
    for (int i = 0; i < line.length(); i++) {
      char c = line.charAt(i);
      if (c == '"') {
        if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
          field.append('"');
          i++;
        } else {
          quoted = !quoted;
        }
      } else if (c == ',' && !quoted) {
        fields.add(field.toString());
        field.setLength(0);
      } else {
        field.append(c);
      }
    }
    fields.add(field.toString());
    return fields;
  }

  /** Lazily parsed rows of one year's file. */
  static final class CsvRows implements Iterator<Map<String, Object>>, Closeable {
    private final BufferedReader reader;
    private final int year;
    private final int width;
    private final int fips;
    private final int county;
    private final int state;
    private final int customersOut;
    private final int startTime;
    private final int totalCustomers;
    private long lineNumber = 1;
    private String line;

    CsvRows(BufferedReader reader, int year) throws IOException {
      this.reader = reader;
      this.year = year;
      String headerLine = reader.readLine();
      if (headerLine == null) {
        reader.close();
        throw new IOException("EAGLE-I " + year + ": empty file");
      }
      List<String> header = split(headerLine.replace("﻿", ""));
      width = header.size();
      fips = require(header, "fips_code");
      county = require(header, "county");
      state = require(header, "state");
      startTime = require(header, "run_start_time");
      customersOut = require(header, header.contains("sum") ? "sum" : "customers_out");
      totalCustomers = header.indexOf("total_customers");
      line = reader.readLine();
      if (line == null) {
        reader.close();
        throw new IOException("EAGLE-I " + year + ": no data rows");
      }
    }

    private int require(List<String> header, String name) throws IOException {
      int i = header.indexOf(name);
      if (i < 0) {
        reader.close();
        throw new IOException("EAGLE-I " + year + ": no '" + name + "' column in " + header);
      }
      return i;
    }

    @Override public boolean hasNext() {
      return line != null;
    }

    @Override public Map<String, Object> next() {
      if (line == null) {
        throw new NoSuchElementException();
      }
      lineNumber++;
      List<String> f = split(line);
      if (f.size() != width) {
        throw new IllegalStateException("EAGLE-I " + year + ": line " + lineNumber + " has "
            + f.size() + " fields, expected " + width);
      }
      String code = f.get(fips);
      if (code.length() == 4) {
        code = "0" + code;
      }
      if (code.length() != 5) {
        throw new IllegalStateException(
            "EAGLE-I " + year + ": line " + lineNumber + " has county FIPS '" + code + "'");
      }
      Map<String, Object> out = new LinkedHashMap<String, Object>();
      out.put("county_fips", code);
      out.put("county_name", f.get(county));
      out.put("state_fips", code.substring(0, 2));
      out.put("state_abbr", OutageStates.abbrForFips(code.substring(0, 2)));
      out.put("state_name", f.get(state));
      out.put("run_start_time", f.get(startTime));
      out.put("outage_date", f.get(startTime).substring(0, 10));
      out.put("customers_out", count(f.get(customersOut)));
      out.put("total_customers", totalCustomers < 0 ? null : count(f.get(totalCustomers)));
      try {
        line = reader.readLine();
        if (line == null) {
          reader.close();
        }
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
      return out;
    }

    /** Returns a whole customer count, or null where the file leaves the field empty. */
    private Long count(String text) {
      if (text.isEmpty()) {
        return null;
      }
      double d = Double.parseDouble(text);
      if (d != Math.rint(d)) {
        throw new IllegalStateException(
            "EAGLE-I " + year + ": line " + lineNumber + " has fractional count " + text);
      }
      return (long) d;
    }

    @Override public void close() throws IOException {
      line = null;
      reader.close();
    }
  }
}
