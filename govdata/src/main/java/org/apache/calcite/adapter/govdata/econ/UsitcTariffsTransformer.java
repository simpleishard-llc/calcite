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

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Streaming transformer for {@code econ.usitc_tariffs}: imports for consumption with calculated
 * duties, one row per HTS-8 x partner country x year, read from the Census International Trade API
 * ({@code timeseries/intltrade/imports/hs}). These are the Census merchandise trade statistics that
 * USITC DataWeb reports, under the same country codes; countries are published under their DataWeb
 * names ({@value #COUNTRY_NAMES_RESOURCE}).
 *
 * <p>The year's figures are the December year-to-date measures {@code CON_VAL_YR} and
 * {@code CAL_DUT_YR}. The API answers a commodity wildcard over all countries too slowly to
 * complete, so the year is read <b>one country at a time</b>: first the per-country totals, then
 * each country's HS-10 lines, summed to HTS-8.
 *
 * <p>Fail-loud (rule #6): each country's HS-10 lines must add up exactly to that country's total,
 * and the country totals to the all-country total; a country code with trade and no name, an
 * unanswered request or a year Census does not publish throws. No partial year is committed.
 */
public class UsitcTariffsTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(UsitcTariffsTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String COUNTRY_NAMES_RESOURCE = "econ/usitc-country-names.json";
  /** Country code Census gives the all-country total row. */
  private static final String ALL_COUNTRIES_CODE = "-";

  private static final int CONNECT_TIMEOUT_MS = 60_000;
  private static final int READ_TIMEOUT_MS = 180_000;
  private static final int HTTP_ATTEMPTS = 5;
  private static final long RETRY_BASE_WAIT_MS = 5_000L;

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String url = context.getUrl();
    if (url == null || url.isEmpty()) {
      throw new IllegalStateException("UsitcTariffsTransformer: no URL in context");
    }
    String year = context.getDimensionValues().get("effective_year");
    if (year == null || year.isEmpty()) {
      throw new IllegalStateException(
          "UsitcTariffsTransformer: no effective_year in context for " + redact(url));
    }
    Map<String, String> names = countryNames();

    List<String[]> totals = fetchRows(url + "&get=CTY_CODE,CTY_NAME,CON_VAL_YR,CAL_DUT_YR",
        "CTY_CODE", "CTY_NAME", "CON_VAL_YR", "CAL_DUT_YR");
    if (totals == null) {
      throw new IOException("usitc_tariffs[" + year + "]: Census publishes no import data");
    }

    long[] published = null;
    long[] summed = new long[2];
    // Keyed by country code so the row order does not depend on the order Census answers in
    Map<String, long[]> countries = new TreeMap<String, long[]>();
    for (String[] row : totals) {
      long[] total = {Long.parseLong(row[2]), Long.parseLong(row[3])};
      if (ALL_COUNTRIES_CODE.equals(row[0])) {
        published = total;
        continue;
      }
      summed[0] += total[0];
      summed[1] += total[1];
      if (total[0] == 0 && total[1] == 0) {
        continue;
      }
      if (!names.containsKey(row[0])) {
        throw new IOException("usitc_tariffs[" + year + "]: no name for Census country code "
            + row[0] + " (" + row[1] + ") in " + COUNTRY_NAMES_RESOURCE);
      }
      countries.put(row[0], total);
    }
    requireEqual(year, "all countries", published, summed);
    LOGGER.info("usitc_tariffs[{}]: requesting HS-10 lines for {} countries",
        year, countries.size());

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (Map.Entry<String, long[]> country : countries.entrySet()) {
      String name = names.get(country.getKey());
      appendCountry(url, year, country.getKey(), name, country.getValue(), rows);
    }
    if (rows.isEmpty()) {
      throw new IOException("usitc_tariffs[" + year + "]: no rows from any country "
          + "— not committing an empty partition");
    }
    LOGGER.info("usitc_tariffs[{}]: {} rows from {} countries",
        year, rows.size(), countries.size());
    return rows.iterator();
  }

  /** Reads one country's HS-10 lines, checks them against its total and adds its HTS-8 rows. */
  private void appendCountry(String url, String year, String code, String name, long[] total,
      List<Map<String, Object>> rows) throws IOException {
    List<String[]> lines = fetchRows(
        url + "&get=I_COMMODITY,CON_VAL_YR,CAL_DUT_YR&COMM_LVL=HS10&CTY_CODE=" + code,
        "I_COMMODITY", "CON_VAL_YR", "CAL_DUT_YR");
    long[] summed = new long[2];
    Map<String, long[]> byHts8 = new TreeMap<String, long[]>();
    for (String[] line : lines == null ? Collections.<String[]>emptyList() : lines) {
      if (line[0].length() != 10) {
        throw new IOException("usitc_tariffs[" + year + "]: " + name
            + " returned a commodity code that is not HS-10: " + line[0]);
      }
      long value = Long.parseLong(line[1]);
      long duty = Long.parseLong(line[2]);
      summed[0] += value;
      summed[1] += duty;
      long[] sum = byHts8.computeIfAbsent(line[0].substring(0, 8), k -> new long[2]);
      sum[0] += value;
      sum[1] += duty;
    }
    requireEqual(year, name, total, summed);

    for (Map.Entry<String, long[]> entry : byHts8.entrySet()) {
      long value = entry.getValue()[0];
      long duty = entry.getValue()[1];
      // A line with neither value nor duty had no imports for consumption in the year
      if (value == 0 && duty == 0) {
        continue;
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("hts8", entry.getKey());
      row.put("hs6", entry.getKey().substring(0, 6));
      row.put("country_name", name);
      row.put("customs_value_usd", (double) value);
      row.put("calculated_duties_usd", (double) duty);
      row.put("ave_duty_rate", value != 0 ? (double) duty / value : null);
      rows.add(row);
    }
  }

  private static void requireEqual(String year, String scope, long[] published, long[] summed)
      throws IOException {
    if (published == null) {
      throw new IOException("usitc_tariffs[" + year + "]: no published total for " + scope);
    }
    if (published[0] != summed[0] || published[1] != summed[1]) {
      throw new IOException("usitc_tariffs[" + year + "]: " + scope + " adds up to value "
          + summed[0] + " and duties " + summed[1] + " but Census publishes " + published[0]
          + " and " + published[1]);
    }
  }

  /**
   * One API request, retried on transport errors, HTTP 429 and 5xx.
   *
   * @return the named columns of each data row, or null when the API has no data (HTTP 204)
   */
  private List<String[]> fetchRows(String url, String... columns) throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= HTTP_ATTEMPTS; attempt++) {
      try (InputStream in = open(url)) {
        return in == null ? null : parseRows(in, columns);
      } catch (PermanentFailure e) {
        throw e;
      } catch (IOException e) {
        last = e;
        if (attempt < HTTP_ATTEMPTS) {
          LOGGER.warn("usitc_tariffs: {} failed (attempt {}/{}): {}",
              redact(url), attempt, HTTP_ATTEMPTS, e.getMessage());
          sleep(RETRY_BASE_WAIT_MS * attempt);
        }
      }
    }
    throw new IOException("usitc_tariffs: " + redact(url) + " failed " + HTTP_ATTEMPTS
        + " times: " + last.getMessage(), last);
  }

  /** The response body of a GET, or null for HTTP 204. */
  InputStream open(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
    conn.setReadTimeout(READ_TIMEOUT_MS);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    conn.setRequestProperty("Accept", "application/json");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status == HttpURLConnection.HTTP_OK) {
      return conn.getInputStream();
    }
    conn.disconnect();
    if (status == HttpURLConnection.HTTP_NO_CONTENT) {
      return null;
    }
    String failure = "HTTP " + status + " from " + redact(url);
    if (status < 500 && status != 429) {
      throw new PermanentFailure(failure);
    }
    throw new IOException(failure);
  }

  /** A status that asking again cannot change. */
  static final class PermanentFailure extends IOException {
    PermanentFailure(String message) {
      super(message);
    }
  }

  /** Reads the API's array-of-arrays answer, whose first row names the columns. */
  private static List<String[]> parseRows(InputStream in, String[] columns) throws IOException {
    try (JsonParser parser = MAPPER.getFactory().createParser(in)) {
      JsonToken outer = parser.nextToken();
      JsonToken headerStart = parser.nextToken();
      if (outer != JsonToken.START_ARRAY || headerStart != JsonToken.START_ARRAY) {
        throw new IOException("Census answer is not a JSON array of rows");
      }
      List<String> header = readRow(parser);
      int[] positions = new int[columns.length];
      for (int i = 0; i < columns.length; i++) {
        positions[i] = header.indexOf(columns[i]);
        if (positions[i] < 0) {
          throw new IOException("Census answer has no " + columns[i] + " column: " + header);
        }
      }
      List<String[]> rows = new ArrayList<String[]>();
      while (parser.nextToken() == JsonToken.START_ARRAY) {
        List<String> row = readRow(parser);
        String[] picked = new String[columns.length];
        for (int i = 0; i < columns.length; i++) {
          picked[i] = row.get(positions[i]);
        }
        rows.add(picked);
      }
      if (parser.currentToken() != JsonToken.END_ARRAY) {
        throw new IOException("Census answer ends before its closing bracket");
      }
      return rows;
    }
  }

  private static List<String> readRow(JsonParser parser) throws IOException {
    List<String> row = new ArrayList<String>();
    for (JsonToken t = parser.nextToken(); t != JsonToken.END_ARRAY; t = parser.nextToken()) {
      if (t == null) {
        throw new IOException("Census answer ends inside a row");
      }
      row.add(parser.getValueAsString());
    }
    return row;
  }

  /** Census country code to DataWeb country name. */
  static Map<String, String> countryNames() throws IOException {
    try (InputStream in = UsitcTariffsTransformer.class.getClassLoader()
        .getResourceAsStream(COUNTRY_NAMES_RESOURCE)) {
      if (in == null) {
        throw new IOException("missing resource " + COUNTRY_NAMES_RESOURCE);
      }
      return MAPPER.readValue(in, new TypeReference<Map<String, String>>() { });
    }
  }

  private static String redact(String url) {
    return url.replaceAll("([?&]key=)[^&]*", "$1***");
  }

  private static void sleep(long ms) throws IOException {
    try {
      Thread.sleep(ms);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("interrupted while waiting to retry", e);
    }
  }
}
