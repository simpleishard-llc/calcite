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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.CrossProcessRateLimiter;
import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.file.etl.VariableResolver;
import org.apache.calcite.adapter.govdata.MonthlyCacheKey;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DataProvider for {@code cde_police_employment_by_agency} — agency-year sworn-officer and
 * civilian-employee counts from the FBI's bulk Law Enforcement Employees file, one CSV holding
 * every agency and year since 1960.
 *
 * <p>The file is published by the Crime Data Explorer behind its signed-URL endpoint:
 * {@code source.url} answers with a JSON object naming a short-lived download address. The key
 * names the last data year in the file, which {@code {last_year}} stands for (see
 * {@link #newestFile}). The file is downloaded once a month through the raw cache and each year
 * batch reads its own rows from it. It lists the agencies that reported in each year, including
 * those that have since closed.
 *
 * <p>The file carries only a short agency name. An agency on the current roster
 * ({@code source.rosterUrl}, the feed behind {@code cde_agencies}) takes the roster's full name;
 * any other takes the file's name from its latest year. Either way it has one name in all years.
 *
 * <p>Source columns used: {@code data_year, ori, pub_agency_name, pub_agency_unit, state_abbr,
 * county_name, agency_type_name, population, male_officer_ct, male_cilvilian_ct,
 * female_officer_ct, female_cilvilian_ct} (the misspelling is the publisher's).
 */
public class CdeAgencyPoliceEmploymentProvider implements CachingDataProvider {

  /** Keys carry the calendar month: the file is revised in place. */
  @Override public boolean isCacheKeyedByRevision() {
    return true;
  }

  private static final Logger LOGGER =
      LoggerFactory.getLogger(CdeAgencyPoliceEmploymentProvider.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Source cell text meaning "no value". */
  private static final String NULL_TOKEN = "NULL";

  private static final String[] HEADERS = {"data_year", "ori", "pub_agency_name",
      "pub_agency_unit", "state_abbr", "county_name", "agency_type_name", "population",
      "male_officer_ct", "male_cilvilian_ct", "female_officer_ct", "female_cilvilian_ct"};

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String year = variables.get("year");
    if (year == null || year.isEmpty()) {
      throw new IllegalStateException("cde_police_employment_by_agency: no year in " + variables);
    }
    final String url = config.getSource().getUrl();
    final HttpSourceConfig.RateLimitConfig limit = config.getSource().getRateLimit();
    Map<String, Object> source = config.getRawSourceConfig();
    final int currentYear = Integer.parseInt(resolved(source, "currentYear"));
    StateCodes states = new StateCodes(source);
    Map<String, String> roster = roster(source, states, limit, rawCache);
    try (InputStream in = openFile(rawCache, url, currentYear, limit)) {
      BufferedReader reader =
          new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8), 1 << 16);
      List<Map<String, Object>> rows = readYear(reader, Integer.parseInt(year),
          states, suppressedAgencyYears(source), roster);
      LOGGER.info("cde_police_employment_by_agency: {} agencies for year {}", rows.size(), year);
      return rows.iterator();
    }
  }

  /** The cached file. Synchronized so that parallel year batches download it once. */
  private static synchronized InputStream openFile(RawCache rawCache, String url, int currentYear,
      HttpSourceConfig.RateLimitConfig limit) throws IOException {
    return rawCache.openStream(MonthlyCacheKey.of(url),
        () -> download(url, currentYear, limit));
  }

  /** A {@code source} string from the schema YAML with its variables resolved. */
  private static String resolved(Map<String, Object> source, String key) {
    Object v = source == null ? null : source.get(key);
    String out = v == null ? null : VariableResolver.resolveEnvVars(v.toString());
    if (out == null || out.isEmpty() || out.contains("${")) {
      throw new IllegalStateException("cde_police_employment_by_agency: source." + key
          + " is missing or names an unset variable: " + v);
    }
    return out;
  }

  /**
   * ORI to full agency name for the current roster of every state the table holds. Synchronized so
   * that parallel year batches fetch each state once and read it from the raw cache after that.
   */
  private static synchronized Map<String, String> roster(Map<String, Object> source, StateCodes states,
      HttpSourceConfig.RateLimitConfig limit, RawCache rawCache) throws IOException {
    String template = resolved(source, "rosterUrl");
    // The cache key is the unresolved template, which keeps the API key out of it.
    String keyTemplate = source.get("rosterUrl").toString();
    Map<String, String> names = new HashMap<String, String>();
    for (String state : states.included) {
      String url = template.replace("{state_abbr}", state);
      try (InputStream in = rawCache.openStream(
          MonthlyCacheKey.of(keyTemplate.replace("{state_abbr}", state)),
          () -> get(url, limit).getInputStream())) {
        addRoster(names, MAPPER.readTree(in), state);
      }
    }
    return names;
  }

  /** Adds one state's roster, an object of county name to a list of agencies. */
  static void addRoster(Map<String, String> names, JsonNode root, String state)
      throws IOException {
    int before = names.size();
    for (Map.Entry<String, JsonNode> county : root.properties()) {
      if (!county.getValue().isArray()) {
        continue;
      }
      for (JsonNode agency : county.getValue()) {
        String ori = agency.path("ori").asText("");
        String name = agency.path("agency_name").asText("").trim();
        if (ori.isEmpty() || name.isEmpty()) {
          throw new IOException("cde_police_employment_by_agency: roster entry without ori or "
              + "agency_name in " + state + ": " + agency);
        }
        // Some roster ORIs carry an invisible zero-width space.
        names.put(ori.replace("\u200B", ""), name);
      }
    }
    if (names.size() == before) {
      throw new IOException("cde_police_employment_by_agency: empty roster for " + state);
    }
  }

  /** The rows of one year, mapped to the table's columns. */
  static List<Map<String, Object>> readYear(BufferedReader reader, int year, StateCodes states,
      Set<String> suppressed, Map<String, String> roster) throws IOException {
    String header = CsvRecordReader.readRecord(reader);
    if (header == null) {
      throw new IOException("cde_police_employment_by_agency: empty file");
    }
    List<String> names = CsvRecordReader.splitFields(header.replace("\uFEFF", ""), ',');
    Map<String, Integer> col = new HashMap<String, Integer>();
    for (String h : HEADERS) {
      int i = names.indexOf(h);
      if (i < 0) {
        throw new IOException("cde_police_employment_by_agency: column " + h
            + " is missing from the source header " + names);
      }
      col.put(h, i);
    }
    String wanted = Integer.toString(year);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    // For agencies off the roster: the latest year each appears in, and its name that year.
    Map<String, Integer> nameYear = new HashMap<String, Integer>();
    Map<String, String> latestName = new HashMap<String, String>();
    String record;
    while ((record = CsvRecordReader.readRecord(reader)) != null) {
      List<String> f = CsvRecordReader.splitFields(record, ',');
      if (f.size() != names.size()) {
        throw new IOException("cde_police_employment_by_agency: expected " + names.size()
            + " fields, got " + f.size() + " in " + record);
      }
      String ori = cell(f, col, "ori");
      if (!roster.containsKey(ori)) {
        Integer dataYear = Integer.valueOf(cell(f, col, "data_year"));
        Integer seen = nameYear.get(ori);
        if (seen == null || dataYear > seen) {
          nameYear.put(ori, dataYear);
          latestName.put(ori, fileName(f, col));
        }
      }
      if (!wanted.equals(cell(f, col, "data_year"))) {
        continue;
      }
      String state = states.tableCode(cell(f, col, "state_abbr"));
      if (state == null) {
        continue;
      }
      Map<String, Object> row = toRow(f, col, year, state);
      suppressIfListed(row, suppressed);
      rows.add(row);
    }
    for (Map<String, Object> row : rows) {
      String ori = (String) row.get("ori");
      row.put("agency_name",
          roster.containsKey(ori) ? roster.get(ori) : latestName.get(ori));
    }
    return rows;
  }

  /** The file's own name for an agency, followed by the unit when there is one. */
  private static String fileName(List<String> f, Map<String, Integer> col) {
    String name = cell(f, col, "pub_agency_name");
    String unit = cell(f, col, "pub_agency_unit");
    return unit == null ? name : name + " " + unit;
  }

  private static Map<String, Object> toRow(List<String> f, Map<String, Integer> col, int year,
      String state) {
    Long maleOfficers = number(f, col, "male_officer_ct");
    Long femaleOfficers = number(f, col, "female_officer_ct");
    Long population = number(f, col, "population");
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("ori", cell(f, col, "ori"));
    row.put("year", year);
    row.put("state_abbr", state);
    // Set by readYear once every year of the file has been seen.
    row.put("agency_name", null);
    row.put("agency_type_name", cell(f, col, "agency_type_name"));
    row.put("county_name", cell(f, col, "county_name"));
    row.put("male_officers", maleOfficers);
    row.put("female_officers", femaleOfficers);
    row.put("male_civilians", number(f, col, "male_cilvilian_ct"));
    row.put("female_civilians", number(f, col, "female_cilvilian_ct"));
    row.put("participated_population", population);
    row.put("officers_per_1000", swornPer1000(maleOfficers, femaleOfficers, population));
    return row;
  }

  private static String cell(List<String> f, Map<String, Integer> col, String header) {
    String v = f.get(col.get(header)).trim();
    return v.isEmpty() || NULL_TOKEN.equals(v) ? null : v;
  }

  private static Long number(List<String> f, Map<String, Integer> col, String header) {
    String v = cell(f, col, header);
    return v == null ? null : Long.valueOf(v);
  }

  /**
   * Maps the file's state codes onto the table's, from {@code source.stateAbbrs},
   * {@code source.stateAbbrAliases} and {@code source.excludedStateAbbrs}.
   */
  static final class StateCodes {
    private final Set<String> included = new HashSet<String>();
    private final Set<String> excluded = new HashSet<String>();
    private final Map<String, String> aliases = new HashMap<String, String>();

    StateCodes(Map<String, Object> source) {
      addAll(included, source, "stateAbbrs");
      addAll(excluded, source, "excludedStateAbbrs");
      Object v = source.get("stateAbbrAliases");
      if (!(v instanceof Map)) {
        throw new IllegalStateException("cde_police_employment_by_agency: "
            + "source.stateAbbrAliases is required in the schema YAML, got " + v);
      }
      for (Map.Entry<?, ?> e : ((Map<?, ?>) v).entrySet()) {
        aliases.put(e.getKey().toString(), e.getValue().toString());
      }
    }

    private static void addAll(Set<String> out, Map<String, Object> source, String key) {
      Object v = source.get(key);
      if (!(v instanceof List)) {
        throw new IllegalStateException("cde_police_employment_by_agency: source." + key
            + " is required in the schema YAML, got " + v);
      }
      for (Object o : (List<?>) v) {
        out.add(o.toString());
      }
    }

    /** The table's code for a source code, or null for a code the table does not hold. */
    String tableCode(String sourceCode) {
      String code = aliases.containsKey(sourceCode) ? aliases.get(sourceCode) : sourceCode;
      if (included.contains(code)) {
        return code;
      }
      if (excluded.contains(code)) {
        return null;
      }
      throw new IllegalStateException(
          "cde_police_employment_by_agency: unknown state code " + sourceCode);
    }
  }

  /** NULLs the counts and derived rate of a row whose (ori, year) is on the suppression list. */
  static void suppressIfListed(Map<String, Object> row, Set<String> suppressed) {
    if (!suppressed.contains(suppressionKey((String) row.get("ori"), String.valueOf(row.get("year"))))) {
      return;
    }
    LOGGER.info("cde_police_employment_by_agency: suppressing source-erroneous counts for {} {}",
        row.get("ori"), row.get("year"));
    row.put("male_officers", null);
    row.put("female_officers", null);
    row.put("male_civilians", null);
    row.put("female_civilians", null);
    row.put("officers_per_1000", null);
  }

  private static String suppressionKey(String ori, String year) {
    return ori + ":" + year;
  }

  /**
   * The (ori, year) pairs whose published counts are known source errors, read from
   * {@code source.suppressedAgencyYears} in the schema YAML. Their counts and the rate derived
   * from them are emitted as NULL; the row and its population are kept.
   */
  static Set<String> suppressedAgencyYears(Map<String, Object> source) {
    Object v = source == null ? null : source.get("suppressedAgencyYears");
    if (!(v instanceof List)) {
      throw new IllegalStateException("cde_police_employment_by_agency: "
          + "source.suppressedAgencyYears is required in the schema YAML, got " + v);
    }
    Set<String> out = new HashSet<String>();
    for (Object o : (List<?>) v) {
      if (!(o instanceof Map)) {
        throw new IllegalStateException("cde_police_employment_by_agency: "
            + "suppressedAgencyYears entry must be {ori, year}, got " + o);
      }
      Object ori = ((Map<?, ?>) o).get("ori");
      Object year = ((Map<?, ?>) o).get("year");
      if (ori == null || year == null) {
        throw new IllegalStateException("cde_police_employment_by_agency: "
            + "suppressedAgencyYears entry needs ori and year, got " + o);
      }
      out.add(suppressionKey(ori.toString(), year.toString()));
    }
    return out;
  }

  /** Sworn officers per 1,000 people covered; the source rate also counts civilians. */
  private static Double swornPer1000(Long male, Long female, Long population) {
    if ((male == null && female == null) || population == null || population <= 0) {
      return null;
    }
    long sworn = (male == null ? 0L : male) + (female == null ? 0L : female);
    return sworn * 1000.0 / population;
  }

  /** Answers the signed-URL request for one last data year. */
  interface SignedUrlProbe {
    JsonNode signed(int lastYear) throws IOException;
  }

  /**
   * The download address of the newest file. The FBI publishes a year's data late in the next
   * one, so the newest key names the year before {@code currentYear} or, until then, the one
   * before that. The endpoint answers a key it does not hold with an empty object.
   */
  static String newestFile(int currentYear, SignedUrlProbe probe) throws IOException {
    for (int lastYear = currentYear - 1; lastYear >= currentYear - 2; lastYear--) {
      JsonNode signed = probe.signed(lastYear);
      if (signed.size() > 1) {
        throw new IOException("cde_police_employment_by_agency: " + signed.size()
            + " files behind the key for " + lastYear);
      }
      if (signed.size() == 1) {
        LOGGER.info("cde_police_employment_by_agency: using the file ending in {}", lastYear);
        return signed.elements().next().asText();
      }
    }
    throw new IOException("cde_police_employment_by_agency: no file ending in "
        + (currentYear - 1) + " or " + (currentYear - 2));
  }

  private static InputStream download(String url, int currentYear,
      HttpSourceConfig.RateLimitConfig limit) throws IOException {
    String address = newestFile(currentYear, new SignedUrlProbe() {
      @Override public JsonNode signed(int lastYear) throws IOException {
        try (InputStream in =
            get(url.replace("{last_year}", String.valueOf(lastYear)), limit).getInputStream()) {
          return MAPPER.readTree(in);
        }
      }
    });
    HttpURLConnection conn = get(address, limit);
    long length = conn.getContentLengthLong();
    if (length < 0) {
      throw new IOException("cde_police_employment_by_agency: no Content-Length, "
          + "completeness cannot be verified");
    }
    return completeStream(conn.getInputStream(), length);
  }

  /** Fails instead of ending early, so a truncated file is never cached. */
  static InputStream completeStream(InputStream in, final long length) {
    return new FilterInputStream(in) {
      private long received;

      @Override public int read() throws IOException {
        int b = super.read();
        check(b < 0 ? -1 : 1);
        return b;
      }

      @Override public int read(byte[] b, int off, int len) throws IOException {
        int n = super.read(b, off, len);
        check(n);
        return n;
      }

      private void check(int n) throws IOException {
        if (n >= 0) {
          received += n;
        } else if (received != length) {
          throw new IOException("cde_police_employment_by_agency: download ended at "
              + received + " of " + length + " bytes");
        }
      }
    };
  }

  /** Paced GET, retrying connection failures and the statuses in {@code rateLimit.retryOn}. */
  private static HttpURLConnection get(String url, HttpSourceConfig.RateLimitConfig limit)
      throws IOException {
    // Signed addresses and roster URLs carry credentials in the query, kept out of messages.
    String shown = url.replaceAll("(?i)(api_key|X-Amz-[A-Za-z-]+)=[^&]*", "$1=***");
    long backoffMs = limit.getRetryBackoffMs();
    for (int attempt = 0;; attempt++) {
      CrossProcessRateLimiter.acquire(URI.create(url).getHost(), limit.getMinIntervalMs());
      HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
      conn.setRequestMethod("GET");
      conn.setRequestProperty("User-Agent", "GovData/1.0");
      conn.setConnectTimeout(30000);
      conn.setReadTimeout(300000);
      int status;
      IOException failure;
      try {
        NetworkOutageWait.connect(conn);
        status = conn.getResponseCode();
        if (status == 200) {
          return conn;
        }
        failure = new IOException("CDE HTTP " + status + " from " + shown);
      } catch (IOException e) {
        status = -1;
        failure = new IOException("CDE request failed: " + shown, e);
      }
      boolean retry = status == -1;
      for (int code : limit.getRetryOn()) {
        retry |= status == code;
      }
      if (!retry || attempt >= limit.getMaxRetries()) {
        throw failure;
      }
      LOGGER.info("cde_police_employment_by_agency: retrying in {}ms: {}", backoffMs,
          failure.getMessage());
      try {
        Thread.sleep(backoffMs);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("Interrupted during retry wait for " + shown, failure);
      }
      backoffMs = Math.min(backoffMs * 2, 120000L);
    }
  }
}
