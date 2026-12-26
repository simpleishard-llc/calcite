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
package org.apache.calcite.adapter.govdata.weather;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Base for the NCEI 1991-2020 U.S. Climate Normals tables. Fetches one state's stations from the
 * keyless NCEI Data Service ({@code access/services/data/v1}) in standard units and emits one row
 * per JSON record.
 *
 * <p>The stations asked for are the state's stations (per {@code ghcnd-stations.txt}) that have a
 * file in the dataset's public access directory, so each batch request names only stations that
 * carry normals. Standard units are requested and converted here: with {@code units=metric} NCEI
 * applies the absolute-temperature conversion to standard-deviation fields, which are deltas, and
 * returns negative values.
 *
 * <p>NCEI marks a missing value with {@code -9999} (for example the month-to-date fields of
 * Feb 29) and a trace amount of precipitation or snow with {@code -7777}. A missing value is
 * emitted as null; a trace amount as zero.
 */
abstract class NceiNormalsTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(NceiNormalsTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Pattern STATION_FILE = Pattern.compile("href=\"([A-Z0-9]+)\\.csv\"");

  /** Normals period carried on every row. */
  static final String NORMALS_PERIOD = "1991-2020";

  /**
   * Stations per request. Bounds the URL length and the response size: a full year of daily
   * records for 100 stations is about 11 MB, and responses that large were cut short mid-body.
   */
  abstract int stationBatch();

  static final double MM_PER_INCH = 25.4;
  private static final double MISSING = -9999.0;
  private static final double TRACE = -7777.0;

  private static final Map<String, Set<String>> STATIONS_WITH_NORMALS =
      new java.util.concurrent.ConcurrentHashMap<String, Set<String>>();

  /** Public access directory listing every station that has this dataset. */
  abstract String accessDirectoryUrl();

  /** Builds one output row from one NCEI JSON record, or null to skip it. */
  abstract Map<String, Object> toRow(JsonNode record, String stateFips) throws IOException;

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String stateFips = context.getDimensionValues().get("state_fips");
    if (stateFips == null) {
      throw new IllegalStateException("NCEI normals: no state_fips dimension in context for "
          + context.getUrl());
    }
    Map<String, String> headers = new LinkedHashMap<String, String>(context.getHeaders());
    headers.put("Accept", "application/json");

    Set<String> available = stationsWithNormals(context);
    List<String> stations = new ArrayList<String>();
    for (String id : GhcndStationStates.stationsInState(stateFips, context.getRateLimit())) {
      if (available.contains(id)) {
        stations.add(id);
      }
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (int i = 0; i < stations.size(); i += stationBatch()) {
      List<String> batch = stations.subList(i, Math.min(i + stationBatch(), stations.size()));
      String url = context.getUrl() + "&stations=" + String.join(",", batch);
      JsonNode root = fetch(url, headers, context);
      if (!root.isArray()) {
        throw new IOException("NCEI normals: expected a JSON array from " + url);
      }
      for (JsonNode record : root) {
        Map<String, Object> row = toRow(record, stateFips);
        if (row != null) {
          rows.add(row);
        }
      }
    }
    LOGGER.debug("NCEI normals: {} rows from {} stations for state_fips={}", rows.size(),
        stations.size(), stateFips);
    return rows.iterator();
  }

  private Set<String> stationsWithNormals(RequestContext context) throws IOException {
    String dirUrl = accessDirectoryUrl();
    Set<String> cached = STATIONS_WITH_NORMALS.get(dirUrl);
    if (cached != null) {
      return cached;
    }
    Set<String> ids = new HashSet<String>();
    SharedHttpClient.Response conn = RetryableHttp.openWithRetry(dirUrl,
        new LinkedHashMap<String, String>(), context.getRateLimit(), false);
    try (BufferedReader reader = new BufferedReader(
        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
      String line;
      while ((line = reader.readLine()) != null) {
        Matcher m = STATION_FILE.matcher(line);
        while (m.find()) {
          ids.add(m.group(1));
        }
      }
    } finally {
      conn.disconnect();
    }
    if (ids.isEmpty()) {
      throw new IOException("NCEI normals: no station files listed at " + dirUrl);
    }
    STATIONS_WITH_NORMALS.put(dirUrl, ids);
    return ids;
  }

  private static JsonNode fetch(String url, Map<String, String> headers, RequestContext context)
      throws IOException {
    SharedHttpClient.Response conn =
        RetryableHttp.openWithRetry(url, headers, context.getRateLimit(), false);
    try (InputStream in = conn.getInputStream()) {
      JsonNode root = MAPPER.readTree(in);
      if (root == null) {
        throw new IOException("NCEI normals: empty response from " + url);
      }
      return root;
    } finally {
      conn.disconnect();
    }
  }

  /** The numeric value of a field, or null when the field is absent or NCEI's missing flag. */
  static Double number(JsonNode record, String field) {
    JsonNode v = record.get(field);
    if (v == null || v.isNull()) {
      return null;
    }
    double d = Double.parseDouble(v.asText().trim());
    return d <= MISSING ? null : Double.valueOf(d);
  }

  static Double fahrenheitToCelsius(Double f) {
    return f == null ? null : Double.valueOf((f - 32.0) * 5.0 / 9.0);
  }

  /** A temperature delta (standard deviation): scale only, no -32 offset. */
  static Double fahrenheitDeltaToCelsius(Double f) {
    return f == null ? null : Double.valueOf(f * 5.0 / 9.0);
  }

  /** Inches to mm; the trace flag is a zero accumulation. */
  static Double inchesToMm(Double inches) {
    if (inches == null) {
      return null;
    }
    return Double.valueOf(Math.abs(inches - TRACE) < 0.5 ? 0.0 : inches * MM_PER_INCH);
  }
}
