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
package org.apache.calcite.adapter.govdata.research;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DataProvider for {@code nih_award_projects} — award-level NIH grant microdata from RePORTER's
 * {@code POST /v2/projects/search} API, one row per (fiscal year, awarding IC) dimension combo.
 *
 * <p>RePORTER caps every query at {@code offset <= 14999} (confirmed live: requesting a higher
 * offset returns a plain error string, not a paginated empty page) — a single fiscal year runs
 * ~85,000 awards, well over that cap. Slicing by {@code agencies} (NIH Institute/Center) keeps
 * most slices under the cap; NCI had 15,772 awards in FY2018, so a slice over the cap is read
 * from both ends of the appl_id order. This is a real semantic
 * subdivision of the data (and IC is a useful column in its own right), not an arbitrary
 * truncation — every IC's own full page range is walked to exhaustion, so the (year, IC) union
 * is the true, complete population for that year, not a sampled prefix of it. {@link
 * NihProjectsSearch} reads each slice and fails one whose pages do not add up to {@code
 * meta.total}.
 */
public class NihReporterAwardsProvider implements CachingDataProvider {

  /** The table's {@code refresh_month} dimension puts each calendar month in its own directory. */
  @Override public boolean isCacheKeyedByRevision() {
    return true;
  }

  private static final Logger LOGGER = LoggerFactory.getLogger(NihReporterAwardsProvider.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String ENDPOINT = "https://api.reporter.nih.gov/v2/projects/search";
  private static final String MAX_RETRIES_KEY = "maxRetries";

  private static int maxRetries(EtlPipelineConfig config) {
    Map<String, Object> source = config.getRawSourceConfig();
    Object v = source == null ? null : source.get(MAX_RETRIES_KEY);
    if (!(v instanceof Number)) {
      throw new IllegalStateException(
          "nih_award_projects: source." + MAX_RETRIES_KEY
              + " is required in the schema YAML, got " + v);
    }
    return ((Number) v).intValue();
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String year = variables.get("year");
    String ic = variables.get("agency_ic");
    if (year == null || year.isEmpty() || ic == null || ic.isEmpty()) {
      LOGGER.warn("nih_award_projects: missing year/agency_ic in dimension variables {}", variables);
      return java.util.Collections.emptyIterator();
    }

    List<JsonNode> projects = NihProjectsSearch.fetchAll(year, ic,
        (body, pageLabel) -> postJson(ENDPOINT, body, rawCache, pageLabel), "",
        maxRetries(config));
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(projects.size());
    for (JsonNode r : projects) {
      rows.add(toRow(r, year));
    }
    LOGGER.info("nih_award_projects: {} awards for fy={} ic={}", rows.size(), year, ic);
    return rows.iterator();
  }

  private Map<String, Object> toRow(JsonNode r, String year) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("appl_id", longOrNull(r, "appl_id"));
    row.put("fiscal_year", year);
    row.put("project_num", text(r, "project_num"));
    row.put("agency_ic", text(r.path("agency_ic_admin"), "abbreviation"));
    row.put("activity_code", text(r, "activity_code"));
    row.put("award_amount", num(r, "award_amount"));
    row.put("is_active", r.path("is_active").isBoolean() ? r.path("is_active").asBoolean() : null);
    row.put("contact_pi_name", text(r, "contact_pi_name"));
    row.put("org_name", text(r.path("organization"), "org_name"));
    row.put("org_city", text(r.path("organization"), "org_city"));
    row.put("org_state", text(r.path("organization"), "org_state"));
    row.put("org_country", text(r.path("organization"), "org_country"));
    return row;
  }

  /**
   * One page of results, read through the raw cache.
   *
   * <p>Keyed as endpoint + page label + body. The pages of one (year, IC) differ only by offset,
   * so a key naming the endpoint alone would collapse them onto a single entry; carrying the body
   * also means a change to the criteria re-keys rather than replaying answers to the old query.
   *
   * <p>A non-2xx response throws out of the supplier, so nothing is committed: the cache writes an
   * entry only after the content has been copied without error, and an error body cached here
   * would be indistinguishable from a real page forever after.
   */
  private JsonNode postJson(String url, String jsonBody, RawCache rawCache, String pageLabel)
      throws IOException {
    String key = url + "/" + pageLabel + "?" + jsonBody;
    try (InputStream in = rawCache.openStream(key, () -> rawPost(url, jsonBody))) {
      return MAPPER.readTree(in);
    }
  }

  /** Issues the POST, failing on a non-2xx rather than returning the error body as content. */
  private InputStream rawPost(String url, String jsonBody) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setRequestMethod("POST");
    conn.setRequestProperty("Content-Type", "application/json");
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(60000);
    conn.setDoOutput(true);
    NetworkOutageWait.connect(conn);
    try (OutputStream os = conn.getOutputStream()) {
      os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
    }
    int status = conn.getResponseCode();
    if (status < 200 || status >= 300) {
      StringBuilder err = new StringBuilder();
      InputStream es = conn.getErrorStream();
      if (es != null) {
        try (java.io.BufferedReader r = new java.io.BufferedReader(
            new java.io.InputStreamReader(es, StandardCharsets.UTF_8))) {
          String line;
          while ((line = r.readLine()) != null) {
            err.append(line);
          }
        }
      }
      throw new IOException("NIH RePORTER HTTP " + status + ": " + err);
    }
    return CompleteBody.of(conn);
  }

  private static String text(JsonNode node, String field) {
    JsonNode v = node.get(field);
    if (v == null || v.isNull()) {
      return null;
    }
    String s = v.asText();
    return (s == null || s.trim().isEmpty()) ? null : s;
  }

  private static Long longOrNull(JsonNode node, String field) {
    JsonNode v = node.get(field);
    return (v == null || v.isNull()) ? null : v.asLong();
  }

  private static Double num(JsonNode node, String field) {
    JsonNode v = node.get(field);
    return (v == null || v.isNull()) ? null : v.asDouble();
  }
}
