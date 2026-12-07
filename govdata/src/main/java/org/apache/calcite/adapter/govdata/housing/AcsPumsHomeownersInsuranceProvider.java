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

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.file.etl.SecretRedaction;
import org.apache.calcite.adapter.file.etl.VariableResolver;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Computes state-level homeowners insurance cost statistics from the American Community Survey
 * 1-year Public Use Microdata Sample (PUMS), through the Census microdata API.
 *
 * <p>The request returns one record per sampled owner-occupied household with {@code INSP} (annual
 * fire, hazard and flood insurance cost) and the housing-unit weight {@code WGTP}. This provider
 * reduces them to one {@code homeowners_insurance_cost_state} row per state. {@code INSP = 0}
 * means the household reports no separate insurance payment; those households count towards
 * {@code owner_households} and are left out of the cost statistics.
 *
 * <p>A response that does not hold all 50 states and the District of Columbia, or that holds a
 * negative cost for an owner-occupied household, fails the fetch. A year the API has not
 * published answers HTTP 404, which the pipeline records as unavailable and retries later.
 */
public class AcsPumsHomeownersInsuranceProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(AcsPumsHomeownersInsuranceProvider.class);

  /** The 50 states and the District of Columbia. */
  static final int STATE_COUNT = 51;

  private static final int MAX_ATTEMPTS = 4;
  private static final int CONNECT_TIMEOUT_MS = 30_000;
  private static final int READ_TIMEOUT_MS = 300_000;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String year = variables.get("effective_year");
    if (year == null || year.isEmpty()) {
      throw new IOException("acs pums homeowners insurance: 'effective_year' is required");
    }
    String template = config.getSource() == null ? null : config.getSource().getUrl();
    if (template == null || template.isEmpty()) {
      throw new IOException("acs pums homeowners insurance: source.url is required");
    }
    final String url =
        VariableResolver.resolveEnvVars(template).replace("{effective_year}", year);
    // The cache key is the request without the API key, so a rotated key keeps the entry.
    String cacheKey = url.replaceAll("&key=[^&]*", "");
    try (InputStream in = rawCache.openStream(cacheKey, () -> download(url))) {
      List<Map<String, Object>> rows = aggregate(in, Integer.parseInt(year));
      LOGGER.info("AcsPumsHomeownersInsuranceProvider: {} state rows for {}", rows.size(), year);
      return rows.iterator();
    }
  }

  /** Downloads to a staging file so only a complete response is ever committed to the cache. */
  private static InputStream download(String url) throws IOException {
    final File staging = StagingDirectory.newTempFile("acs-pums-insp-", ".json");
    boolean ok = false;
    try {
      downloadWithRetry(url, staging);
      // justification: local staging download handed to the raw cache, deleted on close
      InputStream in = new FileInputStream(staging) {
        @Override public void close() throws IOException {
          super.close();
          if (staging.exists() && !staging.delete()) {
            staging.deleteOnExit();
          }
        }
      };
      ok = true;
      return in;
    } finally {
      if (!ok && staging.exists() && !staging.delete()) {
        staging.deleteOnExit();
      }
    }
  }

  private static void downloadWithRetry(String url, File dest) throws IOException {
    String safeUrl = SecretRedaction.redact(url);
    IOException last = null;
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
      conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
      conn.setReadTimeout(READ_TIMEOUT_MS);
      conn.setRequestProperty("User-Agent", "Apache-Calcite-GovData/1.0");
      try {
        NetworkOutageWait.connect(conn);
        int status = conn.getResponseCode();
        if (status == HttpURLConnection.HTTP_OK) {
          try (InputStream in = conn.getInputStream();
               // justification: local staging download, handed to the raw cache by the caller
               FileOutputStream out = new FileOutputStream(dest)) {
            byte[] buf = new byte[1 << 16];
            int n;
            while ((n = in.read(buf)) != -1) {
              out.write(buf, 0, n);
            }
          }
          return;
        }
        if (status == HttpURLConnection.HTTP_NOT_FOUND) {
          throw new FileNotFoundException("HTTP 404 from " + safeUrl);
        }
        if (status != 429 && status < 500) {
          throw new IOException("HTTP " + status + " from " + safeUrl);
        }
        last = new IOException("HTTP " + status + " from " + safeUrl);
      } finally {
        conn.disconnect();
      }
      LOGGER.warn("Attempt {}/{} failed: {}", attempt, MAX_ATTEMPTS, last.getMessage());
      try {
        Thread.sleep(5_000L * attempt);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("Interrupted while retrying " + safeUrl, e);
      }
    }
    throw last;
  }

  /** Weighted cost distribution of one state. */
  private static final class StateCosts {
    long ownerHouseholds;
    long payingHouseholds;
    long sampleRecords;
    double weightedCost;
    /** Annual cost (positive values only) to summed household weight. */
    final TreeMap<Integer, Long> distribution = new TreeMap<Integer, Long>();

    /** Smallest cost at which the cumulative weight reaches {@code fraction} of the total. */
    int percentile(double fraction) {
      double target = fraction * payingHouseholds;
      long cumulative = 0;
      for (Map.Entry<Integer, Long> e : distribution.entrySet()) {
        cumulative += e.getValue();
        if (cumulative >= target) {
          return e.getKey();
        }
      }
      throw new IllegalStateException("acs pums homeowners insurance: no value at percentile "
          + fraction);
    }
  }

  /**
   * Streams the API's array-of-arrays response (header row first) and returns one row per state,
   * ordered by state FIPS code.
   */
  static List<Map<String, Object>> aggregate(InputStream json, int year) throws IOException {
    Map<String, StateCosts> states = new TreeMap<String, StateCosts>();
    try (JsonParser parser = new JsonFactory().createParser(json)) {
      if (parser.nextToken() != JsonToken.START_ARRAY) {
        throw new IOException("acs pums homeowners insurance: response is not a JSON array");
      }
      List<String> header = readRecord(parser);
      if (header == null) {
        throw new IOException("acs pums homeowners insurance: response has no header row");
      }
      int costIdx = column(header, "INSP");
      int weightIdx = column(header, "WGTP");
      int stateIdx = column(header, "state");
      List<String> record;
      while ((record = readRecord(parser)) != null) {
        int cost = Integer.parseInt(record.get(costIdx));
        long weight = Long.parseLong(record.get(weightIdx));
        // Survey years through 2019 return state codes without the leading zero ("1" for "01").
        String state =
            String.format(Locale.ROOT, "%02d", Integer.parseInt(record.get(stateIdx)));
        if (cost < 0) {
          throw new IOException("acs pums homeowners insurance: owner-occupied household with "
              + "insurance cost " + cost + " in state " + state);
        }
        StateCosts costs = states.get(state);
        if (costs == null) {
          costs = new StateCosts();
          states.put(state, costs);
        }
        costs.ownerHouseholds += weight;
        if (cost > 0 && weight > 0) {
          costs.payingHouseholds += weight;
          costs.sampleRecords++;
          costs.weightedCost += (double) cost * weight;
          Long previous = costs.distribution.get(cost);
          costs.distribution.put(cost, previous == null ? weight : previous + weight);
        }
      }
    }
    if (states.size() != STATE_COUNT) {
      throw new IOException("acs pums homeowners insurance: expected " + STATE_COUNT
          + " states for " + year + ", got " + states.size());
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(states.size());
    for (Map.Entry<String, StateCosts> e : states.entrySet()) {
      StateCosts costs = e.getValue();
      if (costs.payingHouseholds == 0) {
        throw new IOException("acs pums homeowners insurance: state " + e.getKey()
            + " has no household with an insurance cost in " + year);
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("type", "homeowners_insurance_cost_state");
      row.put("year", year);
      row.put("state_fips", e.getKey());
      row.put("owner_households", costs.ownerHouseholds);
      row.put("households_with_premium", costs.payingHouseholds);
      row.put("sample_households_with_premium", costs.sampleRecords);
      row.put("mean_annual_premium_usd", costs.weightedCost / costs.payingHouseholds);
      row.put("p25_annual_premium_usd", costs.percentile(0.25));
      row.put("median_annual_premium_usd", costs.percentile(0.5));
      row.put("p75_annual_premium_usd", costs.percentile(0.75));
      rows.add(row);
    }
    return rows;
  }

  /** Reads the next inner array, or null at the end of the outer array. */
  private static List<String> readRecord(JsonParser parser) throws IOException {
    JsonToken token = parser.nextToken();
    if (token == JsonToken.END_ARRAY) {
      return null;
    }
    if (token != JsonToken.START_ARRAY) {
      throw new IOException("acs pums homeowners insurance: response ends early or is malformed");
    }
    List<String> values = new ArrayList<String>(5);
    while ((token = parser.nextToken()) != JsonToken.END_ARRAY) {
      if (token == null) {
        throw new IOException("acs pums homeowners insurance: response ends inside a record");
      }
      values.add(parser.getText());
    }
    return values;
  }

  private static int column(List<String> header, String name) throws IOException {
    int idx = header.indexOf(name);
    if (idx < 0) {
      throw new IOException("acs pums homeowners insurance: header lacks column '" + name
          + "' (found " + header + ")");
    }
    return idx;
  }
}
