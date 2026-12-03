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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loads the BLS Consumer Expenditure Surveys (LABSTAT survey CX) annual series through the BLS
 * public API, as one whole-history snapshot.
 *
 * <p>The series requested are the cross product of the item codes and demographic characteristic
 * codes in {@code /econ/consumer-expenditure-series.json}. A request carries at most 50 series and
 * 20 years, so the history is read in 20-year windows. Item and characteristic names are taken from
 * the catalog block BLS returns for each series.
 *
 * <p>The load is all-or-nothing: a refused request, a series BLS does not recognise, or a series
 * with no observation in any window fails the fetch, so a partial snapshot never replaces the table.
 */
public class ConsumerExpenditureProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(ConsumerExpenditureProvider.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  static final String SERIES_RESOURCE = "/econ/consumer-expenditure-series.json";
  private static final int SERIES_PER_REQUEST = 50;
  private static final int YEARS_PER_REQUEST = 20;
  private static final long REQUEST_INTERVAL_MS = 1100L;
  private static final ZoneId BLS_ZONE = ZoneId.of("America/New_York");

  /** BLS series title, e.g. "Food by Income Quintiles: All Consumer Units". */
  private static final Pattern TITLE =
      Pattern.compile("^.+ by (Income Quintiles|Income Range): (.+)$");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String url = config.getSource().getUrl();
    // Declared as {env:...} so the key is resolved here and never appears in the logged table config
    String apiKey = VariableResolver.substitute(requiredParameter(config, "registrationKey"),
        Collections.<String, String>emptyMap());
    if (apiKey.isEmpty()) {
      throw new IOException("BLS CE: BLS_API_KEY is not set");
    }
    int firstYear = Integer.parseInt(requiredParameter(config, "firstYear"));
    int lastYear = LocalDate.now(BLS_ZONE).getYear();

    List<String> series = seriesIds(readSeriesResource());
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Set<String> withData = new LinkedHashSet<String>();
    for (int start = firstYear; start <= lastYear; start += YEARS_PER_REQUEST) {
      int end = Math.min(start + YEARS_PER_REQUEST - 1, lastYear);
      for (int from = 0; from < series.size(); from += SERIES_PER_REQUEST) {
        List<String> batch =
            series.subList(from, Math.min(from + SERIES_PER_REQUEST, series.size()));
        String response = post(url, requestBody(batch, start, end, apiKey));
        List<Map<String, Object>> parsed = parse(response, batch);
        for (Map<String, Object> row : parsed) {
          withData.add((String) row.get("series"));
        }
        rows.addAll(parsed);
        pause();
      }
      LOGGER.info("BLS CE: years {}-{} read, {} rows so far", start, end, rows.size());
    }
    Set<String> empty = new LinkedHashSet<String>(series);
    empty.removeAll(withData);
    if (!empty.isEmpty()) {
      throw new IOException("BLS CE: " + empty.size() + " series returned no observation in "
          + firstYear + "-" + lastYear + ": " + empty);
    }
    return rows.iterator();
  }

  private static String requiredParameter(EtlPipelineConfig config, String name)
      throws IOException {
    String value = config.getSource().getParameters().get(name);
    if (value == null || value.trim().isEmpty()) {
      throw new IOException("BLS CE: source parameter '" + name + "' is not set");
    }
    return value.trim();
  }

  static JsonNode readSeriesResource() throws IOException {
    try (InputStream in = ConsumerExpenditureProvider.class.getResourceAsStream(SERIES_RESOURCE)) {
      if (in == null) {
        throw new IOException("BLS CE: missing resource " + SERIES_RESOURCE);
      }
      return MAPPER.readTree(in);
    }
  }

  /**
   * Series IDs are CXU + item code + demographic and characteristic code + M (mean), less the
   * combinations the resource lists as unpublished (BLS answers "Series does not exist": the
   * gasoline item introduced after the older income ranges were retired).
   */
  static List<String> seriesIds(JsonNode resource) {
    Set<String> unpublished = new LinkedHashSet<String>();
    for (JsonNode id : resource.path("unpublishedSeries")) {
      unpublished.add(id.asText());
    }
    List<String> ids = new ArrayList<String>();
    for (JsonNode item : resource.path("itemCodes")) {
      for (JsonNode characteristic : resource.path("characteristicCodes")) {
        String id = "CXU" + item.asText() + characteristic.asText() + "M";
        if (!unpublished.contains(id)) {
          ids.add(id);
        }
      }
    }
    return ids;
  }

  private static String requestBody(List<String> batch, int start, int end, String apiKey) {
    ObjectNode body = MAPPER.createObjectNode();
    ArrayNode ids = body.putArray("seriesid");
    for (String id : batch) {
      ids.add(id);
    }
    body.put("startyear", Integer.toString(start));
    body.put("endyear", Integer.toString(end));
    body.put("catalog", true);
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
        throw new IOException("BLS CE: HTTP " + code + " from " + url);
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
   */
  static List<Map<String, Object>> parse(String response, List<String> requested)
      throws IOException {
    JsonNode root = MAPPER.readTree(response);
    String status = root.path("status").asText();
    if (!"REQUEST_SUCCEEDED".equals(status)) {
      throw new IOException("BLS CE: " + status + " " + root.path("message"));
    }
    for (JsonNode message : root.path("message")) {
      if (!message.asText().startsWith("No Data Available for Series ")) {
        throw new IOException("BLS CE: " + message.asText());
      }
    }
    Set<String> unanswered = new LinkedHashSet<String>(requested);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (JsonNode series : root.path("Results").path("series")) {
      String id = series.path("seriesID").asText();
      unanswered.remove(id);
      if (series.path("data").size() == 0) {
        continue;
      }
      JsonNode catalog = series.path("catalog");
      String itemName = requiredText(catalog, "item", id);
      String measure = requiredText(catalog, "measure_data_type", id);
      Matcher title = TITLE.matcher(requiredText(catalog, "series_title", id));
      if (!title.matches()) {
        throw new IOException("BLS CE: unrecognised series title for " + id + ": "
            + catalog.path("series_title").asText());
      }
      // CXU + item code + 4-character demographic group and 2-digit characteristic + M
      String itemCode = id.substring(3, id.length() - 7);
      String characteristic = id.substring(id.length() - 7, id.length() - 1);
      for (JsonNode point : series.path("data")) {
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("series", id);
        row.put("year", Integer.valueOf(point.path("year").asText()));
        row.put("item_code", itemCode);
        row.put("item_name", itemName);
        row.put("measure", measure);
        row.put("demographic_code", characteristic.substring(0, 4));
        row.put("demographic_name", title.group(1));
        row.put("characteristic_code", characteristic.substring(4));
        row.put("characteristic_name", title.group(2));
        row.put("value", value(point.path("value").asText(), id));
        row.put("footnotes", footnotes(point));
        rows.add(row);
      }
    }
    if (!unanswered.isEmpty()) {
      throw new IOException("BLS CE: response omits requested series " + unanswered);
    }
    return rows;
  }

  private static String requiredText(JsonNode catalog, String field, String id)
      throws IOException {
    String text = catalog.path(field).asText();
    if (text.isEmpty()) {
      throw new IOException("BLS CE: catalog field '" + field + "' missing for " + id);
    }
    return text;
  }

  /** BLS prints "-" for an estimate it does not publish; that is a null, anything else a number. */
  private static Double value(String text, String id) throws IOException {
    if ("-".equals(text)) {
      return null;
    }
    try {
      return Double.valueOf(text.replace(",", ""));
    } catch (NumberFormatException e) {
      throw new IOException("BLS CE: non-numeric value '" + text + "' for " + id, e);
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
      throw new IOException("BLS CE: interrupted between requests", e);
    }
  }
}
