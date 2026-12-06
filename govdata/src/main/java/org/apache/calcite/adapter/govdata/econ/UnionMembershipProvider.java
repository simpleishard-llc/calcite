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

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;
import org.apache.calcite.adapter.file.etl.VariableResolver;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Loads the BLS Union Members series (LABSTAT survey LU, from the Current Population Survey)
 * through the BLS public API, as one whole-history snapshot.
 *
 * <p>The series requested are the 805 unadjusted employment-count and percent-of-employed series
 * listed, with their dimension codes, in {@code /econ/union-membership-series.json}. A request
 * carries at most 50 series and 20 years, so the history is read in 20-year windows (a series that
 * begins in 2000 answers "No Data Available" for the earlier windows).
 *
 * <p>The load is all-or-nothing: a refused request, a series BLS does not recognise, or a series
 * with no observation in any window fails the fetch, so a partial snapshot never replaces the
 * table.
 */
public class UnionMembershipProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(UnionMembershipProvider.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  static final String SERIES_RESOURCE = "/econ/union-membership-series.json";
  private static final int SERIES_PER_REQUEST = 50;
  private static final int YEARS_PER_REQUEST = 20;
  private static final long REQUEST_INTERVAL_MS = 1100L;
  private static final ZoneId BLS_ZONE = ZoneId.of("America/New_York");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String url = config.getSource().getUrl();
    // Declared as {env:...} so the key is resolved here and never appears in the logged table config
    String apiKey = VariableResolver.substitute(requiredParameter(config, "registrationKey"),
        Collections.<String, String>emptyMap());
    if (apiKey.isEmpty()) {
      throw new IOException("BLS LU: BLS_API_KEY is not set");
    }
    int firstYear = Integer.parseInt(requiredParameter(config, "firstYear"));
    int lastYear = LocalDate.now(BLS_ZONE).getYear();

    JsonNode resource = readSeriesResource();
    Map<String, Map<String, String>> attributes = seriesAttributes(resource);
    List<String> series = new ArrayList<String>(attributes.keySet());
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Set<String> withData = new LinkedHashSet<String>();
    for (int start = firstYear; start <= lastYear; start += YEARS_PER_REQUEST) {
      int end = Math.min(start + YEARS_PER_REQUEST - 1, lastYear);
      for (int from = 0; from < series.size(); from += SERIES_PER_REQUEST) {
        List<String> batch =
            series.subList(from, Math.min(from + SERIES_PER_REQUEST, series.size()));
        String response = post(url, requestBody(batch, start, end, apiKey));
        List<Map<String, Object>> parsed = parse(response, batch, attributes);
        for (Map<String, Object> row : parsed) {
          withData.add((String) row.get("series"));
        }
        rows.addAll(parsed);
        pause();
      }
      LOGGER.info("BLS LU: years {}-{} read, {} rows so far", start, end, rows.size());
    }
    Set<String> empty = new LinkedHashSet<String>(series);
    empty.removeAll(withData);
    if (!empty.isEmpty()) {
      throw new IOException("BLS LU: " + empty.size() + " series returned no observation in "
          + firstYear + "-" + lastYear + ": " + empty);
    }
    return rows.iterator();
  }

  private static String requiredParameter(EtlPipelineConfig config, String name)
      throws IOException {
    String value = config.getSource().getParameters().get(name);
    if (value == null || value.trim().isEmpty()) {
      throw new IOException("BLS LU: source parameter '" + name + "' is not set");
    }
    return value.trim();
  }

  static JsonNode readSeriesResource() throws IOException {
    try (InputStream in = UnionMembershipProvider.class.getResourceAsStream(SERIES_RESOURCE)) {
      if (in == null) {
        throw new IOException("BLS LU: missing resource " + SERIES_RESOURCE);
      }
      return MAPPER.readTree(in);
    }
  }

  /**
   * Expands the resource into one attribute map per series ID, with the code and name of every
   * dimension and the derived {@code grouping}, {@code union_status} and {@code unit}.
   */
  static Map<String, Map<String, String>> seriesAttributes(JsonNode resource)
      throws IOException {
    List<String> fields = new ArrayList<String>();
    for (JsonNode field : resource.path("fields")) {
      fields.add(field.asText());
    }
    Map<String, Map<String, String>> result = new LinkedHashMap<String, Map<String, String>>();
    for (JsonNode entry : resource.path("series")) {
      Map<String, String> a = new LinkedHashMap<String, String>();
      for (int i = 0; i < fields.size(); i++) {
        a.put(fields.get(i), entry.get(i).asText());
      }
      a.put("stateName", name(resource, "fipsNames", a.get("fips")));
      a.put("className", name(resource, "classNames", a.get("class")));
      a.put("industryName", name(resource, "industryNames", a.get("industry")));
      a.put("occupationName", name(resource, "occupationNames", a.get("occupation")));
      a.put("ageName", name(resource, "ageNames", a.get("age")));
      a.put("raceName", name(resource, "raceNames", a.get("race")));
      a.put("sexName", name(resource, "sexNames", a.get("sex")));
      a.put("grouping", grouping(a));
      a.put("union_status", unionStatus(a.get("union")));
      a.put("unit", "01".equals(a.get("tdata")) ? "percent" : "thousands");
      if (result.put(a.get("id"), a) != null) {
        throw new IOException("BLS LU: duplicate series " + a.get("id"));
      }
    }
    return result;
  }

  private static String name(JsonNode resource, String block, String code) throws IOException {
    String name = resource.path(block).path(code).asText();
    if (name.isEmpty()) {
      throw new IOException("BLS LU: no name for code '" + code + "' in " + block);
    }
    return name;
  }

  /** The one dimension a series breaks the national all-worker total down by. */
  static String grouping(Map<String, String> a) {
    if (!"00".equals(a.get("fips"))) {
      return "state";
    }
    if (!"0000".equals(a.get("industry"))) {
      return "industry";
    }
    if (!"0000".equals(a.get("occupation"))) {
      return "occupation";
    }
    if (!"00".equals(a.get("age")) || !"00".equals(a.get("race"))
        || !"00".equals(a.get("origin")) || !"0".equals(a.get("sex"))) {
      return "demographic";
    }
    return "national";
  }

  private static String unionStatus(String code) throws IOException {
    switch (code) {
    case "0":
      return "all";
    case "1":
      return "member";
    case "2":
      return "represented";
    default:
      throw new IOException("BLS LU: unexpected union status code " + code);
    }
  }

  private static String requestBody(List<String> batch, int start, int end, String apiKey) {
    ObjectNode body = MAPPER.createObjectNode();
    ArrayNode ids = body.putArray("seriesid");
    for (String id : batch) {
      ids.add(id);
    }
    body.put("startyear", Integer.toString(start));
    body.put("endyear", Integer.toString(end));
    body.put("registrationkey", apiKey);
    return body.toString();
  }

  private static String post(String url, String body) throws IOException {
    SharedHttpClient.Request request = new SharedHttpClient.Request("POST", url)
        .setRequestProperty("Content-Type", "application/json")
        .setBody(body.getBytes(StandardCharsets.UTF_8))
        .setReadTimeoutMs(120000);
    try (SharedHttpClient.Response response = SharedHttpClient.execute(request)) {
      int code = response.getResponseCode();
      if (code != 200) {
        throw new IOException("BLS LU: HTTP " + code + " from " + url);
      }
      try (InputStream in = response.getInputStream()) {
        return new String(in.readAllBytes(), StandardCharsets.UTF_8);
      }
    }
  }

  /**
   * Parses one API response into rows.
   *
   * @param response API response body
   * @param requested series IDs sent in the request, all of which must be answered
   * @param attributes dimension attributes of every series
   */
  static List<Map<String, Object>> parse(String response, List<String> requested,
      Map<String, Map<String, String>> attributes) throws IOException {
    JsonNode root = MAPPER.readTree(response);
    String status = root.path("status").asText();
    if (!"REQUEST_SUCCEEDED".equals(status)) {
      throw new IOException("BLS LU: " + status + " " + root.path("message"));
    }
    for (JsonNode message : root.path("message")) {
      if (!message.asText().startsWith("No Data Available for Series ")) {
        throw new IOException("BLS LU: " + message.asText());
      }
    }
    Set<String> unanswered = new LinkedHashSet<String>(requested);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (JsonNode series : root.path("Results").path("series")) {
      String id = series.path("seriesID").asText();
      unanswered.remove(id);
      Map<String, String> a = attributes.get(id);
      if (a == null) {
        throw new IOException("BLS LU: response carries unrequested series " + id);
      }
      for (JsonNode point : series.path("data")) {
        if (!"A01".equals(point.path("period").asText())) {
          throw new IOException("BLS LU: non-annual period " + point.path("period").asText()
              + " for " + id);
        }
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("series", id);
        row.put("year", Integer.valueOf(point.path("year").asText()));
        row.put("grouping", a.get("grouping"));
        row.put("state_fips", a.get("fips"));
        row.put("state_name", a.get("stateName"));
        row.put("worker_class_code", a.get("class"));
        row.put("worker_class", a.get("className"));
        row.put("industry_code", a.get("industry"));
        row.put("industry", a.get("industryName"));
        row.put("occupation_code", a.get("occupation"));
        row.put("occupation", a.get("occupationName"));
        row.put("age_group", a.get("ageName"));
        row.put("race", a.get("raceName"));
        row.put("hispanic", Boolean.valueOf("01".equals(a.get("origin"))));
        row.put("sex", a.get("sexName"));
        row.put("work_schedule", a.get("lfst"));
        row.put("union_status", a.get("union_status"));
        row.put("unit", a.get("unit"));
        row.put("value", value(point.path("value").asText(), id));
        row.put("footnotes", footnotes(point));
        rows.add(row);
      }
    }
    if (!unanswered.isEmpty()) {
      throw new IOException("BLS LU: response omits requested series " + unanswered);
    }
    return rows;
  }

  /** BLS prints "-" for an estimate it does not publish; that is a null, anything else a number. */
  private static Double value(String text, String id) throws IOException {
    if ("-".equals(text)) {
      return null;
    }
    try {
      return Double.valueOf(text.replace(",", ""));
    } catch (NumberFormatException e) {
      throw new IOException("BLS LU: non-numeric value '" + text + "' for " + id, e);
    }
  }

  private static String footnotes(JsonNode point) {
    StringBuilder joined = new StringBuilder();
    for (JsonNode footnote : point.path("footnotes")) {
      String code = footnote.path("code").asText();
      if (!code.isEmpty()) {
        if (joined.length() > 0) {
          joined.append(',');
        }
        joined.append(code);
      }
    }
    return joined.length() == 0 ? null : joined.toString();
  }

  private static void pause() throws IOException {
    try {
      Thread.sleep(REQUEST_INTERVAL_MS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("BLS LU: interrupted between requests", e);
    }
  }
}
