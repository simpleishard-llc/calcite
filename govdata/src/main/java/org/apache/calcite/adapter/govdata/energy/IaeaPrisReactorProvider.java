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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DataProvider for the IAEA Power Reactor Information System (PRIS): one row per nuclear power
 * reactor unit worldwide, with its construction, criticality, grid-connection, commercial
 * operation and shutdown dates.
 *
 * <p>PRIS has no bulk file. Its public statistics site (pris-stats.iaea.org) is backed by a
 * keyless JSON API: {@code source.url} is the country list, and each country's reactors come from
 * {@code /reactor/reactors-by-code/<ISO2>}. Countries are discovered from the list on every run,
 * so a newcomer country needs no configuration change.
 *
 * <p>PRIS reuses the criticality, grid-connection and commercial-operation fields for forecasts
 * on units still under construction (dates years ahead, seen live 2026-12-04), so for status
 * {@code 2C} those values are emitted only as {@code expected_*} columns. Any failed or malformed response fails the
 * whole load, because the table is overwritten and a partial load would drop countries.
 */
public class IaeaPrisReactorProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(IaeaPrisReactorProvider.class);

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String REACTORS_PATH = "/reactor/reactors-by-code/";
  private static final int ATTEMPTS = 4;
  private static final long REQUEST_SPACING_MS = 500L;
  private static final long RETRY_BACKOFF_MS = 5000L;

  /** Output column to PRIS field, for text values. */
  private static final String[][] TEXT_FIELDS = {
      {"unit_name", "unitName"}, {"alternate_name", "alternateName"},
      {"country_code", "countryCode"}, {"country_name", "countryName"},
      {"region_name", "regionName"}, {"site_name", "siteName"},
      {"status_code", "statusCode"}, {"status", "statusName"},
      {"reactor_type_code", "typeCode"}, {"reactor_type", "typeName"}, {"model", "model"},
      {"operator_name", "operatorName"}, {"owner_name", "ownerName"},
      {"reactor_supplier_name", "reactorSupplierName"}};

  private static final String[][] NUMBER_FIELDS = {
      {"thermal_capacity_mwt", "thermalPower"},
      {"gross_capacity_mwe", "grossElectricalCapacity"},
      {"net_capacity_mwe", "netElectricalCapacity"},
      {"design_net_capacity_mwe", "designNetElectricalCapacity"}};

  private static final String[][] DATE_FIELDS = {
      {"construction_license_date", "constructionLicenseDate"},
      {"construction_start_date", "constructionDate"},
      {"first_criticality_date", "criticalityDate"},
      {"grid_connection_date", "gridDate"},
      {"commercial_operation_date", "commercialDate"},
      {"suspended_operation_date", "latestSuspendedOperationsDate"},
      {"restart_operation_date", "latestRestartOperationsDate"},
      {"permanent_shutdown_date", "shutdownDate"},
      {"decommissioning_start_date", "decommissioningStartDate"},
      {"decommissioning_end_date", "decommissioningEndDate"},
      {"latest_operating_license_date", "latestOperatingLicenseDate"}};

  /** PRIS status code of a unit still under construction. */
  private static final String UNDER_CONSTRUCTION = "2C";

  /** Milestones PRIS fills with a forecast while a unit is still under construction. */
  private static final String[] FORECASTABLE = {
      "first_criticality_date", "grid_connection_date", "commercial_operation_date"};

  private static final String[] REQUIRED = {"unitName", "countryCode", "statusCode", "statusName"};

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String url = config.getSource() != null ? config.getSource().getUrl() : null;
    if (url == null || url.isEmpty()) {
      throw new IOException("IAEA PRIS: source.url (country list endpoint) is required");
    }
    URI countriesUri = URI.create(url);
    HttpClient client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(30))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build();

    List<String> codes = parseCountryCodes(read(client, rawCache, countriesUri), url);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Set<Integer> seen = new HashSet<Integer>();
    for (String code : codes) {
      pause(REQUEST_SPACING_MS);
      URI uri = countriesUri.resolve(REACTORS_PATH + code);
      for (Map<String, Object> row : parseReactors(read(client, rawCache, uri), uri.toString())) {
        if (!seen.add((Integer) row.get("reactor_id"))) {
          throw new IOException("IAEA PRIS: reactor id " + row.get("reactor_id")
              + " returned twice (" + uri + ")");
        }
        rows.add(row);
      }
    }
    if (rows.isEmpty()) {
      throw new IOException("IAEA PRIS: no reactors returned for " + codes.size() + " countries");
    }
    LOGGER.info("IAEA PRIS: {} reactor units across {} countries", rows.size(), codes.size());
    return rows.iterator();
  }

  private static byte[] read(HttpClient client, RawCache rawCache, URI uri) throws IOException {
    try (InputStream in = rawCache.openStream(uri.toString(), () -> download(client, uri))) {
      return in.readAllBytes();
    }
  }

  private static InputStream download(HttpClient client, URI uri) throws IOException {
    HttpRequest request = HttpRequest.newBuilder(uri)
        .timeout(Duration.ofSeconds(60))
        .header("Accept", "application/json")
        .header("User-Agent", "govdata-etl")
        .GET()
        .build();
    IOException failure = null;
    for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
      try {
        HttpResponse<InputStream> response =
            client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        int status = response.statusCode();
        if (status == 200) {
          return response.body();
        }
        response.body().close();
        failure = new IOException("IAEA PRIS: HTTP " + status + " from " + uri);
        if (status != 429 && status < 500) {
          throw failure;
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new InterruptedIOException("IAEA PRIS: interrupted fetching " + uri);
      } catch (IOException e) {
        if (e == failure) {
          throw e;
        }
        failure = new IOException("IAEA PRIS: request failed for " + uri, e);
      }
      if (attempt < ATTEMPTS) {
        LOGGER.warn("{} (attempt {} of {})", failure.getMessage(), attempt, ATTEMPTS);
        pause(RETRY_BACKOFF_MS * attempt);
      }
    }
    throw failure;
  }

  private static void pause(long millis) throws InterruptedIOException {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new InterruptedIOException("IAEA PRIS: interrupted between requests");
    }
  }

  static List<String> parseCountryCodes(byte[] json, String url) throws IOException {
    List<String> codes = new ArrayList<String>();
    for (JsonNode country : items(json, url)) {
      String code = text(country, "countryCode");
      if (code == null || !code.matches("[A-Z]{2}")) {
        throw new IOException("IAEA PRIS: bad countryCode '" + code + "' in " + url);
      }
      codes.add(code);
    }
    if (codes.isEmpty()) {
      throw new IOException("IAEA PRIS: empty country list from " + url);
    }
    return codes;
  }

  static List<Map<String, Object>> parseReactors(byte[] json, String url) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (JsonNode reactor : items(json, url)) {
      JsonNode id = reactor.get("id");
      if (id == null || !id.isIntegralNumber()) {
        throw new IOException("IAEA PRIS: reactor without an integer id in " + url);
      }
      for (String field : REQUIRED) {
        if (text(reactor, field) == null) {
          throw new IOException("IAEA PRIS: reactor " + id.intValue() + " has no " + field
              + " in " + url);
        }
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("reactor_id", Integer.valueOf(id.intValue()));
      for (String[] f : TEXT_FIELDS) {
        field(reactor, f[1], url);
        row.put(f[0], text(reactor, f[1]));
      }
      for (String[] f : NUMBER_FIELDS) {
        row.put(f[0], number(reactor, f[1], url));
      }
      for (String[] f : DATE_FIELDS) {
        row.put(f[0], date(reactor, f[1], url));
      }
      boolean building = UNDER_CONSTRUCTION.equals(row.get("status_code"));
      for (String milestone : FORECASTABLE) {
        row.put("expected_" + milestone, building ? row.get(milestone) : null);
        if (building) {
          row.put(milestone, null);
        }
      }
      row.put("grid_connection_year", year((String) row.get("grid_connection_date")));
      row.put("commercial_operation_year", year((String) row.get("commercial_operation_date")));
      rows.add(row);
    }
    return rows;
  }

  private static JsonNode items(byte[] json, String url) throws IOException {
    JsonNode items = MAPPER.readTree(json).get("items");
    if (items == null || !items.isArray()) {
      throw new IOException("IAEA PRIS: response has no 'items' array: " + url);
    }
    return items;
  }

  /** The named field, which PRIS always emits (null when unknown); absence is a changed API. */
  private static JsonNode field(JsonNode node, String name, String url) throws IOException {
    if (!node.has(name)) {
      throw new IOException("IAEA PRIS: field '" + name + "' missing from " + url);
    }
    return node.get(name);
  }

  private static String text(JsonNode node, String name) {
    JsonNode v = node.get(name);
    if (v == null || v.isNull()) {
      return null;
    }
    String s = v.asText().trim();
    return s.isEmpty() ? null : s;
  }

  private static Double number(JsonNode node, String name, String url) throws IOException {
    JsonNode v = field(node, name, url);
    if (v.isNull()) {
      return null;
    }
    if (!v.isNumber()) {
      throw new IOException("IAEA PRIS: field '" + name + "' is not numeric: " + v + " in " + url);
    }
    return Double.valueOf(v.doubleValue());
  }

  private static String date(JsonNode node, String name, String url) throws IOException {
    JsonNode v = field(node, name, url);
    if (v.isNull()) {
      return null;
    }
    try {
      return LocalDateTime.parse(v.asText()).toLocalDate().toString();
    } catch (DateTimeParseException e) {
      throw new IOException("IAEA PRIS: field '" + name + "' is not a date: " + v + " in " + url,
          e);
    }
  }

  private static Integer year(String isoDate) {
    return isoDate == null ? null : Integer.valueOf(isoDate.substring(0, 4));
  }
}
