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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RawCache;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * DataProvider for {@code health.cdc_sti_surveillance} — reportable STI cases and rates from CDC
 * NCHHSTP AtlasPlus.
 *
 * <p>AtlasPlus has no published download file with county grain; the web application reads two
 * keyless JSON endpoints, and so does this provider. {@code getInitData/00} is the code book: every
 * variable id (indicator, year, geography with FIPS, status, race, sex, age) and, per indicator and
 * geography level, the first and last year offered. {@code qtOutputData} takes one comma-separated
 * list of those ids and returns one positional array per combination. Every label, FIPS code and
 * year range used here comes from the code book, so a new data year is picked up without a change.
 *
 * <p>Each year is fetched as one request per indicator for counties (a single multi-indicator
 * county request can exceed CDC's database timeout), then four national-and-state requests: totals,
 * by sex, by age group and by race/ethnicity. Congenital syphilis is published as a total only,
 * nationally and by state. Breakouts are one dimension at a time.
 */
public class CdcAtlasStiProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(CdcAtlasStiProvider.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** AtlasPlus disease-group id for the STI indicators in the code book's combinations. */
  private static final int STI_GROUP = 303;
  private static final int CONGENITAL = 214;
  /** Chlamydia, gonorrhea, then primary and secondary, early latent and late/unknown syphilis. */
  private static final int[] ACQUIRED = {206, 207, 208, 213, 290};

  private static final int VT_YEAR = 2;
  private static final int VT_GEOGRAPHY = 3;
  private static final int NATIONAL = 1001;
  private static final int STATE = 1002;
  private static final int COUNTY = 1003;

  private static final int ALL_RACES = 551;
  private static final int BOTH_SEXES = 601;
  private static final int ALL_AGES = 651;
  private static final int ALL_TRANSMISSION = 801;
  private static final int[] SEXES = {602, 603};
  /** Non-overlapping age groups plus "Unknown"; AtlasPlus also offers overlapping rollups. */
  private static final int[] AGES = {654, 657, 660, 661, 663, 664, 666, 668, 669, 672, 673};
  private static final int[] RACES = {552, 553, 554, 555, 562, 556, 557, 559};

  /** Positions in a {@code qtOutputData} row. */
  private static final int COL_INDICATOR = 0;
  private static final int COL_YEAR = 1;
  private static final int COL_GEO = 2;
  private static final int COL_STATUS = 3;
  private static final int COL_RACE = 4;
  private static final int COL_SEX = 5;
  private static final int COL_AGE = 6;
  private static final int COL_RATE = 8;
  private static final int COL_CASES = 9;
  private static final int COL_POPULATION = 10;
  private static final int MIN_COLUMNS = 11;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String base = config.getSource() != null ? config.getSource().getUrl() : null;
    if (base == null || base.isEmpty()) {
      throw new IOException("CDC AtlasPlus: source.url (API base) is required");
    }
    Client client = new Client(base, config, rawCache);
    CodeBook book = CodeBook.parse(client.codeBook());
    List<Request> requests = plan(book);
    LOGGER.info("CDC AtlasPlus: {} requests for years {}-{}", requests.size(), book.firstYear(),
        book.lastYear());
    return new RowIterator(requests, book, client);
  }

  // ---------------------------------------------------------------------
  // Code book
  // ---------------------------------------------------------------------

  /** One AtlasPlus variable id. */
  static final class Variable {
    final int id;
    final int type;
    final String name;
    final String fips;
    final int geoLevel;

    Variable(int id, int type, String name, String fips, int geoLevel) {
      this.id = id;
      this.type = type;
      this.name = name;
      this.fips = fips;
      this.geoLevel = geoLevel;
    }
  }

  static final class CodeBook {
    private final Map<Integer, Variable> variables;
    /** "indicator/level" to {first year, last year}. */
    private final Map<String, int[]> coverage;

    private CodeBook(Map<Integer, Variable> variables, Map<String, int[]> coverage) {
      this.variables = variables;
      this.coverage = coverage;
    }

    static CodeBook parse(JsonNode init) throws IOException {
      Map<Integer, Variable> variables = new LinkedHashMap<>();
      for (JsonNode v : init.path("varvals")) {
        int id = v.path("id").asInt();
        // The code book repeats a few chart-option ids verbatim; the first entry stands.
        if (!variables.containsKey(id)) {
          variables.put(id,
              new Variable(id, v.path("vtid").asInt(), v.path("name").asText(),
                  v.path("fips").asText(""), v.path("geoLevel").asInt(0)));
        }
      }
      Map<String, int[]> coverage = new HashMap<>();
      for (JsonNode disease : init.path("combo").path("diseases")) {
        if (disease.path("id").asInt() != STI_GROUP) {
          continue;
        }
        // [indicator, first year id, last year id, race, sex, age, transmission, geo level]
        for (JsonNode c : disease.path("combinations")) {
          int first = yearOf(variables, c.get(1).asInt());
          int last = yearOf(variables, c.get(2).asInt());
          String key = c.get(0).asInt() + "/" + c.get(7).asInt();
          int[] seen = coverage.get(key);
          if (seen == null) {
            coverage.put(key, new int[] {first, last});
          } else {
            seen[0] = Math.min(seen[0], first);
            seen[1] = Math.max(seen[1], last);
          }
        }
      }
      CodeBook book = new CodeBook(variables, coverage);
      for (int indicator : ACQUIRED) {
        book.years(indicator, NATIONAL);
        book.years(indicator, STATE);
        book.years(indicator, COUNTY);
      }
      book.years(CONGENITAL, NATIONAL);
      book.years(CONGENITAL, STATE);
      return book;
    }

    private static int yearOf(Map<Integer, Variable> variables, int id) throws IOException {
      Variable v = variables.get(id);
      if (v == null || v.type != VT_YEAR) {
        throw new IOException("CDC AtlasPlus: code book has no year for variable id " + id);
      }
      return Integer.parseInt(v.name);
    }

    int[] years(int indicator, int level) throws IOException {
      int[] years = coverage.get(indicator + "/" + level);
      if (years == null) {
        throw new IOException("CDC AtlasPlus: code book offers no data for indicator " + indicator
            + " at geography level " + level);
      }
      return years;
    }

    boolean covers(int indicator, int level, int year) throws IOException {
      int[] years = years(indicator, level);
      return year >= years[0] && year <= years[1];
    }

    int firstYear() {
      int first = Integer.MAX_VALUE;
      for (int[] years : coverage.values()) {
        first = Math.min(first, years[0]);
      }
      return first;
    }

    int lastYear() {
      int last = Integer.MIN_VALUE;
      for (int[] years : coverage.values()) {
        last = Math.max(last, years[1]);
      }
      return last;
    }

    int yearId(int year) throws IOException {
      String name = Integer.toString(year);
      for (Variable v : variables.values()) {
        if (v.type == VT_YEAR && v.name.equals(name)) {
          return v.id;
        }
      }
      throw new IOException("CDC AtlasPlus: code book has no variable id for year " + year);
    }

    /** Geography ids at one level, without the territory placeholders listed as counties. */
    List<Integer> geographies(int level) throws IOException {
      List<Integer> ids = new ArrayList<>();
      for (Variable v : variables.values()) {
        // A county FIPS ending 000 is a whole territory, already returned at state level.
        if (v.type == VT_GEOGRAPHY && v.geoLevel == level
            && !(level == COUNTY && v.fips.endsWith("000"))) {
          ids.add(v.id);
        }
      }
      if (ids.isEmpty()) {
        throw new IOException("CDC AtlasPlus: code book lists no geography at level " + level);
      }
      return ids;
    }

    Variable require(int id) throws IOException {
      Variable v = variables.get(id);
      if (v == null) {
        throw new IOException("CDC AtlasPlus: response uses variable id " + id
            + " which the code book does not define");
      }
      return v;
    }
  }

  // ---------------------------------------------------------------------
  // Request plan
  // ---------------------------------------------------------------------

  static final class Request {
    final String label;
    final String variableIds;

    Request(String label, List<Integer> ids) {
      this.label = label;
      StringBuilder sb = new StringBuilder();
      for (Integer id : ids) {
        if (sb.length() > 0) {
          sb.append(',');
        }
        sb.append(id);
      }
      this.variableIds = sb.toString();
    }
  }

  /** Newest year first, so a row-capped DQ sample exercises the current release. */
  static List<Request> plan(CodeBook book) throws IOException {
    List<Integer> upper = new ArrayList<>(book.geographies(NATIONAL));
    upper.addAll(book.geographies(STATE));
    List<Integer> counties = book.geographies(COUNTY);

    List<Request> requests = new ArrayList<>();
    for (int year = book.lastYear(); year >= book.firstYear(); year--) {
      List<Integer> totals = new ArrayList<>();
      List<Integer> acquired = new ArrayList<>();
      for (int indicator : ACQUIRED) {
        if (book.covers(indicator, STATE, year)) {
          acquired.add(indicator);
        }
      }
      totals.addAll(acquired);
      if (book.covers(CONGENITAL, STATE, year)) {
        totals.add(CONGENITAL);
      }
      if (!totals.isEmpty()) {
        requests.add(request(book, year + "-total", totals, upper, year,
            new int[] {ALL_RACES}, new int[] {BOTH_SEXES}, new int[] {ALL_AGES}));
      }
      if (!acquired.isEmpty()) {
        requests.add(request(book, year + "-sex", acquired, upper, year,
            new int[] {ALL_RACES}, SEXES, new int[] {ALL_AGES}));
        requests.add(request(book, year + "-age", acquired, upper, year,
            new int[] {ALL_RACES}, new int[] {BOTH_SEXES}, AGES));
        requests.add(request(book, year + "-race", acquired, upper, year,
            RACES, new int[] {BOTH_SEXES}, new int[] {ALL_AGES}));
      }
      for (int indicator : ACQUIRED) {
        if (book.covers(indicator, COUNTY, year)) {
          requests.add(request(book, year + "-county-" + indicator,
              Collections.singletonList(indicator), counties, year,
              new int[] {ALL_RACES}, new int[] {BOTH_SEXES}, new int[] {ALL_AGES}));
        }
      }
    }
    return requests;
  }

  private static Request request(CodeBook book, String label, List<Integer> indicators,
      List<Integer> geographies, int year, int[] races, int[] sexes, int[] ages)
      throws IOException {
    List<Integer> ids = new ArrayList<>(indicators);
    ids.addAll(geographies);
    ids.add(book.yearId(year));
    for (int age : ages) {
      ids.add(age);
    }
    for (int race : races) {
      ids.add(race);
    }
    for (int sex : sexes) {
      ids.add(sex);
    }
    ids.add(ALL_TRANSMISSION);
    return new Request(label, ids);
  }

  // ---------------------------------------------------------------------
  // Rows
  // ---------------------------------------------------------------------

  static Map<String, Object> toRow(JsonNode r, CodeBook book) throws IOException {
    if (!r.isArray() || r.size() < MIN_COLUMNS) {
      throw new IOException("CDC AtlasPlus: unexpected row shape " + r);
    }
    int indicator = r.get(COL_INDICATOR).asInt();
    Variable geo = book.require(r.get(COL_GEO).asInt());

    String level;
    String stateFips = null;
    String countyFips = null;
    if (geo.geoLevel == NATIONAL) {
      level = "national";
    } else if (geo.geoLevel == STATE) {
      level = "state";
      stateFips = geo.fips;
    } else if (geo.geoLevel == COUNTY) {
      level = "county";
      stateFips = geo.fips.substring(0, 2);
      countyFips = geo.fips;
    } else {
      throw new IOException("CDC AtlasPlus: unrequested geography level " + geo.geoLevel
          + " for " + geo.name);
    }

    Map<String, Object> row = new LinkedHashMap<>();
    row.put("type", "cdc_sti_surveillance");
    row.put("year", Integer.valueOf(book.require(r.get(COL_YEAR).asInt()).name));
    row.put("indicator_code", indicator);
    // The code book writes some names with doubled spaces.
    row.put("disease", book.require(indicator).name.replaceAll("\\s+", " "));
    row.put("geo_level", level);
    row.put("geo_name", geo.name);
    row.put("state_fips", stateFips);
    row.put("county_fips", countyFips);
    row.put("sex", book.require(r.get(COL_SEX).asInt()).name);
    row.put("age_group", book.require(r.get(COL_AGE).asInt()).name);
    row.put("race_ethnicity", book.require(r.get(COL_RACE).asInt()).name);
    JsonNode cases = r.get(COL_CASES);
    JsonNode rate = r.get(COL_RATE);
    JsonNode population = r.get(COL_POPULATION);
    row.put("cases", cases.isNull() ? null : Long.valueOf(cases.asLong()));
    row.put("rate_per_100k", rate.isNull() ? null : Double.valueOf(rate.asDouble()));
    row.put("rate_denominator", indicator == CONGENITAL ? "live births" : "population");
    row.put("denominator_count",
        population.isNull() ? null : Long.valueOf(population.asLong()));
    row.put("data_status", book.require(r.get(COL_STATUS).asInt()).name);
    return row;
  }

  /** One request's rows at a time. */
  private static final class RowIterator implements Iterator<Map<String, Object>> {
    private final List<Request> requests;
    private final CodeBook book;
    private final Client client;
    private int next;
    private Iterator<JsonNode> rows = Collections.<JsonNode>emptyList().iterator();

    RowIterator(List<Request> requests, CodeBook book, Client client) {
      this.requests = requests;
      this.book = book;
      this.client = client;
    }

    @Override public boolean hasNext() {
      try {
        while (!rows.hasNext() && next < requests.size()) {
          rows = client.query(requests.get(next++)).iterator();
        }
      } catch (IOException e) {
        throw new RuntimeException(e);
      }
      return rows.hasNext();
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      try {
        return toRow(rows.next(), book);
      } catch (IOException e) {
        throw new RuntimeException(e);
      }
    }
  }

  // ---------------------------------------------------------------------
  // HTTP
  // ---------------------------------------------------------------------

  /** Reads the two endpoints through the raw cache, pacing and retrying real requests. */
  private static final class Client {
    private final String base;
    private final String userAgent;
    private final int maxRetries;
    private final long pauseMs;
    private final long retryBackoffMs;
    private final RawCache rawCache;

    Client(String base, EtlPipelineConfig config, RawCache rawCache) throws IOException {
      this.base = base;
      this.rawCache = rawCache;
      Map<String, String> headers = config.getSource().getHeaders();
      this.userAgent = headers == null ? null : headers.get("User-Agent");
      if (userAgent == null || userAgent.isEmpty()) {
        throw new IOException("CDC AtlasPlus: source.headers.User-Agent is required");
      }
      this.maxRetries = config.getSource().getRateLimit().getMaxRetries();
      this.retryBackoffMs = config.getSource().getRateLimit().getRetryBackoffMs();
      this.pauseMs = Math.round(1000.0 / config.getSource().getRateLimit().getRequestsPerSecond());
    }

    JsonNode codeBook() throws IOException {
      String url = base + "/getInitData/00";
      try (InputStream in = rawCache.openStream(url, () -> fetch(url, null, "varvals"))) {
        return MAPPER.readTree(in);
      }
    }

    JsonNode query(Request request) throws IOException {
      String url = base + "/qtOutputData";
      String body = "{\"VariableIDs\":\"" + request.variableIds + "\"}";
      String key = url + "/" + request.label + "?" + body;
      try (InputStream in = rawCache.openStream(key, () -> fetch(url, body, "sourcedata"))) {
        JsonNode rows = MAPPER.readTree(in).path("sourcedata");
        LOGGER.info("CDC AtlasPlus {}: {} rows", request.label, rows.size());
        return rows;
      }
    }

    /**
     * Downloads one response and checks it carries {@code field} before the cache keeps it: the
     * query endpoint answers an unanswerable request with HTTP 200 and an empty object.
     */
    private InputStream fetch(String url, String body, String field) throws IOException {
      for (int attempt = 0;; attempt++) {
        try {
          sleep(pauseMs);
          byte[] content = send(url, body);
          if (MAPPER.readTree(content).path(field).size() == 0) {
            throw new IOException("CDC AtlasPlus: no " + field + " in response from " + url);
          }
          return new ByteArrayInputStream(content);
        } catch (IOException e) {
          if (attempt >= maxRetries) {
            throw e;
          }
          LOGGER.warn("CDC AtlasPlus: attempt {}/{} for {} failed: {}", attempt + 1,
              maxRetries + 1, url, e.toString());
          sleep(retryBackoffMs * (attempt + 1));
        }
      }
    }

    private byte[] send(String url, String body) throws IOException {
      HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
      conn.setRequestProperty("User-Agent", userAgent);
      conn.setRequestProperty("Accept", "application/json");
      conn.setConnectTimeout(30000);
      conn.setReadTimeout(180000);
      if (body != null) {
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        conn.setDoOutput(true);
      }
      NetworkOutageWait.connect(conn);
      if (body != null) {
        try (OutputStream os = conn.getOutputStream()) {
          os.write(body.getBytes(StandardCharsets.UTF_8));
        }
      }
      int status = conn.getResponseCode();
      if (status < 200 || status >= 300) {
        throw new IOException("CDC AtlasPlus: HTTP " + status + " from " + url);
      }
      try (InputStream in = CompleteBody.of(conn)) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[65536];
        for (int n = in.read(buffer); n >= 0; n = in.read(buffer)) {
          out.write(buffer, 0, n);
        }
        return out.toByteArray();
      }
    }

    private static void sleep(long ms) throws IOException {
      try {
        Thread.sleep(ms);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("CDC AtlasPlus: interrupted while pacing requests", e);
      }
    }
  }
}
