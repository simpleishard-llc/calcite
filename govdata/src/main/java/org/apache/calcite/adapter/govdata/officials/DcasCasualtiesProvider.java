/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.adapter.govdata.officials;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * U.S. military casualties by conflict from the Defense Casualty Analysis System
 * (dcas.dmdc.osd.mil, keyless JSON API). Serves two tables, chosen by the pipeline name:
 * {@code military_casualties_by_category} and {@code military_casualties_monthly}.
 *
 * <p>DCAS publishes pre-totalled cross-tabs with one column per service. Totals are not emitted as
 * rows (they would double count on SUM); they are used to check the parsed detail, and a mismatch
 * fails the fetch.
 */
public class DcasCasualtiesProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(DcasCasualtiesProvider.class);
  static final String API_ROOT = "https://dcas.dmdc.osd.mil/dcas/api/report";
  private static final String BY_CATEGORY = "military_casualties_by_category";
  private static final String MONTHLY = "military_casualties_monthly";
  private static final int MAX_ATTEMPTS = 3;
  private static final long BACKOFF_MS = 2000L;
  private static final int TIMEOUT_MS = 60000;
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** DCAS conflict key and the name DCAS shows for it. */
  private static final String[][] CONFLICTS = {
      {"oefu", "Operation Epic Fury"},
      {"oo", "Overseas Operations"},
      {"ofs", "Operation Freedom's Sentinel"},
      {"oir", "Operation Inherent Resolve"},
      {"ond", "Operation New Dawn"},
      {"oif", "Operation Iraqi Freedom"},
      {"oef", "Operation Enduring Freedom"}
  };

  /** Service column of the category reports, and the emitted service name. */
  private static final String[][] SERVICES = {
      {"army", "Army"}, {"navy", "Navy"}, {"marines", "Marine Corps"},
      {"airforce", "Air Force"}, {"spaceforce", "Space Force"}
  };

  /** Service prefix of the monthly report, in the same order as {@link #SERVICES}. */
  private static final String[] MONTH_PREFIX = {"a", "n", "mc", "af", "sf"};

  private static final DateTimeFormatter AS_OF =
      DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US);
  private static final DateTimeFormatter MONTH_YEAR = new DateTimeFormatterBuilder()
      .parseCaseInsensitive().appendPattern("MMMM yyyy").toFormatter(Locale.US);

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String table = config.getName();
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (String[] conflict : CONFLICTS) {
      int before = rows.size();
      if (BY_CATEGORY.equals(table)) {
        String base = API_ROOT + "/wia/casualtySummary/category/";
        parseCategory(conflict, "Hostile death", "TOTAL HOSTILE DEATHS",
            read(base + "host/" + conflict[0]), rows);
        parseCategory(conflict, "Non-hostile death", "TOTAL NON-HOSTILE DEATHS",
            read(base + "nonHost/" + conflict[0]), rows);
        parseCategory(conflict, "Wounded in action", null,
            read(base + "totWIA/" + conflict[0]), rows);
      } else if (MONTHLY.equals(table)) {
        parseMonthly(conflict, read(API_ROOT + "/casualtySummary/monthly/" + conflict[0]), rows);
      } else {
        throw new IOException("DCAS casualties: unknown table " + table);
      }
      if (rows.size() == before) {
        throw new IOException("DCAS casualties: no " + table + " rows for " + conflict[0]);
      }
      LOGGER.info("DCAS {} {}: {} rows", table, conflict[0], rows.size() - before);
    }
    return rows.iterator();
  }

  /**
   * Parses one category report. {@code totalLabel} names the report's own total row, which is
   * checked against the category rows and not emitted; null when the report has no total row.
   */
  static void parseCategory(String[] conflict, String group, String totalLabel, JsonNode report,
      List<Map<String, Object>> out) throws IOException {
    String asOf = asOf(report);
    long[] sums = new long[SERVICES.length];
    boolean totalSeen = false;
    for (JsonNode row : report.path("tableData")) {
      String category = text(row, "casualty_CATEGORIES");
      long rowSum = 0;
      for (int i = 0; i < SERVICES.length; i++) {
        rowSum += count(row, SERVICES[i][0]);
      }
      if (rowSum != count(row, "total")) {
        throw new IOException("DCAS casualties: " + conflict[0] + " '" + category
            + "' services add to " + rowSum + ", not the published total " + row.path("total"));
      }
      if (category.equals(totalLabel)) {
        totalSeen = true;
        for (int i = 0; i < SERVICES.length; i++) {
          if (sums[i] != count(row, SERVICES[i][0])) {
            throw new IOException("DCAS casualties: " + conflict[0] + " " + SERVICES[i][1]
                + " categories add to " + sums[i] + ", not " + totalLabel);
          }
        }
        continue;
      }
      for (int i = 0; i < SERVICES.length; i++) {
        long n = count(row, SERVICES[i][0]);
        sums[i] += n;
        Map<String, Object> r = base(conflict, asOf);
        r.put("casualty_group", group);
        // The wounded report has a single row, labelled like the group.
        r.put("casualty_category", totalLabel == null ? "WOUNDED IN ACTION" : category);
        r.put("service", SERVICES[i][1]);
        r.put("casualties", Long.valueOf(n));
        out.add(r);
      }
    }
    if (totalLabel != null && !totalSeen) {
      throw new IOException("DCAS casualties: " + conflict[0] + " report has no " + totalLabel);
    }
  }

  /**
   * Parses the month-by-month report, checking the emitted rows against its GRAND TOTAL row. The
   * year-total rows are skipped. OIF also carries casualties DCAS does not date, as two identical
   * rows with no {@code month_Year} (the entry and its block total); they are emitted once with a
   * null month, and any other shape of unlabelled rows fails.
   */
  static void parseMonthly(String[] conflict, JsonNode report, List<Map<String, Object>> out)
      throws IOException {
    String asOf = asOf(report);
    String[] metrics = {"kia", "acc", "total", "wia"};
    long[][] sums = new long[MONTH_PREFIX.length][metrics.length];
    JsonNode grand = null;
    List<JsonNode> undated = new ArrayList<JsonNode>();
    List<JsonNode> entries = new ArrayList<JsonNode>();
    for (JsonNode row : report.path("tableData")) {
      if (!row.has("month_Year")) {
        undated.add(row);
        continue;
      }
      String label = text(row, "month_Year");
      if ("GRAND TOTAL".equals(label)) {
        grand = row;
        continue;
      }
      if (!label.endsWith(" TOTAL")) {
        entries.add(row);
      }
    }
    if (!undated.isEmpty()) {
      if (undated.size() != 2 || !undated.get(0).equals(undated.get(1))) {
        throw new IOException("DCAS casualties: " + conflict[0]
            + " monthly has unrecognised rows without a month: " + undated);
      }
      entries.add(undated.get(0));
    }
    for (JsonNode row : entries) {
      String month = row.has("month_Year")
          ? YearMonth.parse(text(row, "month_Year"), MONTH_YEAR).toString() : null;
      for (int i = 0; i < MONTH_PREFIX.length; i++) {
        long[] v = new long[metrics.length];
        for (int m = 0; m < metrics.length; m++) {
          v[m] = count(row, MONTH_PREFIX[i] + "_" + metrics[m]);
          sums[i][m] += v[m];
        }
        Map<String, Object> r = base(conflict, asOf);
        r.put("month", month);
        r.put("service", SERVICES[i][1]);
        r.put("hostile_deaths", Long.valueOf(v[0]));
        r.put("non_hostile_deaths", Long.valueOf(v[1]));
        r.put("total_deaths", Long.valueOf(v[2]));
        r.put("wounded_in_action", Long.valueOf(v[3]));
        out.add(r);
      }
    }
    if (grand == null) {
      throw new IOException("DCAS casualties: " + conflict[0] + " monthly has no GRAND TOTAL");
    }
    for (int i = 0; i < MONTH_PREFIX.length; i++) {
      for (int m = 0; m < metrics.length; m++) {
        String col = MONTH_PREFIX[i] + "_" + metrics[m];
        if (sums[i][m] != count(grand, col)) {
          throw new IOException("DCAS casualties: " + conflict[0] + " months add to " + sums[i][m]
              + " for " + col + ", GRAND TOTAL says " + count(grand, col));
        }
      }
    }
  }

  private static Map<String, Object> base(String[] conflict, String asOf) {
    Map<String, Object> r = new LinkedHashMap<String, Object>();
    r.put("conflict_code", conflict[0].toUpperCase(Locale.ROOT));
    r.put("conflict_name", conflict[1]);
    r.put("data_as_of", asOf);
    return r;
  }

  private static String asOf(JsonNode report) throws IOException {
    return LocalDate.parse(text(report, "extractionDate"), AS_OF).toString();
  }

  private static String text(JsonNode node, String field) throws IOException {
    if (!node.hasNonNull(field)) {
      throw new IOException("DCAS casualties: response has no '" + field + "'");
    }
    return node.get(field).asText().trim();
  }

  private static long count(JsonNode row, String field) throws IOException {
    return Long.parseLong(text(row, field).replace(",", ""));
  }

  /** Returns the {@code data} object of one DCAS report. */
  private static JsonNode read(String url) throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      try {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
          throw new IOException("DCAS casualties: HTTP " + conn.getResponseCode() + " from " + url);
        }
        try (InputStream in = conn.getInputStream()) {
          JsonNode root = MAPPER.readTree(in);
          if (!"SUCCESS".equals(root.path("apiStatusCode").asText())) {
            throw new IOException("DCAS casualties: no SUCCESS status from " + url);
          }
          return root.path("data");
        }
      } catch (IOException e) {
        last = e;
        LOGGER.warn("DCAS attempt {}/{} failed for {}: {}", attempt, MAX_ATTEMPTS, url,
            e.getMessage());
        try {
          Thread.sleep(BACKOFF_MS * attempt);
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          throw new IOException("Interrupted fetching " + url, ie);
        }
      }
    }
    throw last;
  }
}
