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
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.calcite.adapter.file.etl.ResponseText;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Element;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for the national CDC WONDER detailed ICD-10 death tables:
 * <ul>
 *   <li>{@code cdc_wonder_deaths_by_icd10_code}: underlying cause, year by ICD-10 code</li>
 *   <li>{@code cdc_wonder_deaths_by_113_cause}: underlying cause, year by the ICD-10 113
 *       Cause List</li>
 *   <li>{@code cdc_wonder_deaths_by_pregnancy_category}: year by three-character category
 *       O00-O07, counted both as underlying cause and as any mention on the certificate</li>
 * </ul>
 *
 * <p>Years through 2017 come from the 1999-2020 bridged-race databases (D76 underlying,
 * D77 multiple cause); 2018 onward come from the single-race databases (D158, D157), so no
 * year is counted twice.
 *
 * <p>The XML API shapes the requests a table needs: it limits the request rate, rejects more than 75,000 rows, and silently omits suppressed rows from a result it deems
 * too long to display. The by-code table therefore asks for one year per request, and a
 * response carrying that omission notice is rejected. A three-character category has no
 * grouping level in WONDER (its finest levels are the codes themselves, whose small counts
 * are suppressed), so each category total is its own filtered request.
 *
 * <p>Responses are kept in the pipeline's raw cache. The bridged-race databases are closed, so
 * their responses never go stale; a single-race response is keyed by the latest year its
 * database publishes (asked live on every run), so a new annual release, which also carries any
 * revisions, is fetched afresh.
 *
 * <p>The request bodies are the {@code health/cdc-wonder/<database>.xml} resources, with the
 * grouping and filter parameters replaced per request.
 */
public class CdcWonderIcd10DataProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(CdcWonderIcd10DataProvider.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  static final String BY_CODE = "cdc_wonder_deaths_by_icd10_code";
  static final String BY_113_CAUSE = "cdc_wonder_deaths_by_113_cause";
  static final String BY_113_CAUSE_AGE = "cdc_wonder_deaths_by_113_cause_age";
  static final String BY_PREGNANCY_CATEGORY = "cdc_wonder_deaths_by_pregnancy_category";

  /** First year taken from the single-race databases (D158, D157). */
  static final int FIRST_SINGLE_RACE_YEAR = 2018;
  /** First year of the bridged-race databases (D76, D77). */
  static final int FIRST_YEAR = 1999;
  /** Raw-cache version for the bridged-race databases, which no longer change. */
  static final String CLOSED_DATABASE = "closed-1999-2020";

  /**
   * WONDER requires at least 15 seconds between consecutive API requests, and also blocks an
   * address for 30 minutes after too many in a stretch (threshold unpublished; seen after some
   * eighty requests in under an hour at 16 seconds apart), so a long first load asks half as
   * often.
   */
  private static final long MIN_REQUEST_SPACING_MS = 30_000L;
  private static final String BLOCKED_NOTICE = "temporarily blocked";
  private static final int MAX_ATTEMPTS = 5;

  private static final String TRUNCATED_NOTICE = "full results are too long";
  private static final String RESIDUAL_CAUSE = "All other diseases (Residual)";

  private static final Pattern ICD_RANGE = Pattern.compile("^(.*?)\\s*\\(([^()]*\\d[^()]*)\\)$");
  private static final Pattern MESSAGE = Pattern.compile("<message>(.*?)</message>", Pattern.DOTALL);

  /**
   * ICD-10 titles of the three-character categories "pregnancy with abortive outcome". O08
   * (complications) is a morbidity-only code that WONDER rejects as a cause of death.
   */
  static final Map<String, String> PREGNANCY_CATEGORIES;

  static {
    Map<String, String> m = new LinkedHashMap<>();
    m.put("O00", "Ectopic pregnancy");
    m.put("O01", "Hydatidiform mole");
    m.put("O02", "Other abnormal products of conception");
    m.put("O03", "Spontaneous abortion");
    m.put("O04", "Medical abortion");
    m.put("O05", "Other abortion");
    m.put("O06", "Unspecified abortion");
    m.put("O07", "Failed attempted abortion");
    PREGNANCY_CATEGORIES = Collections.unmodifiableMap(m);
  }

  /** Sends one request body to one WONDER database and returns the response XML. */
  interface Transport {
    String post(String database, String requestXml) throws IOException;
  }

  private final Transport transport;

  public CdcWonderIcd10DataProvider() {
    this.transport = null;
  }

  CdcWonderIcd10DataProvider(Transport transport) {
    this.transport = transport;
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String baseUrl = config.getSource() != null ? config.getSource().getUrl() : null;
    Transport t = transport;
    if (t == null) {
      if (baseUrl == null || baseUrl.isEmpty()) {
        throw new IOException("CDC WONDER ICD-10: source.url (datarequest base) is required");
      }
      t = new WonderTransport(baseUrl);
    }
    return fetchTable(config.getName(), variables.get("type"), new Source(t, rawCache))
        .iterator();
  }

  static List<Map<String, Object>> fetchTable(String table, String type, Source t)
      throws IOException {
    List<Map<String, Object>> rows;
    if (BY_CODE.equals(table)) {
      rows = byCode(t);
    } else if (BY_113_CAUSE.equals(table)) {
      rows = by113Cause(t);
    } else if (BY_113_CAUSE_AGE.equals(table)) {
      rows = by113CauseAge(t);
    } else if (BY_PREGNANCY_CATEGORY.equals(table)) {
      rows = byPregnancyCategory(t);
    } else {
      throw new IOException("CDC WONDER ICD-10: no request plan for table " + table);
    }
    for (Map<String, Object> row : rows) {
      row.put("type", type);
    }
    LOGGER.info("CDC WONDER ICD-10: {} rows for {}", rows.size(), table);
    return rows;
  }

  // ---------------------------------------------------------------------
  // Request plans
  // ---------------------------------------------------------------------

  private static List<Map<String, Object>> byCode(Source t) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<>();
    for (int year = FIRST_YEAR; year < FIRST_SINGLE_RACE_YEAR; year++) {
      codeYear(t, "D76", CLOSED_DATABASE, year, rows);
    }
    TreeSet<Integer> published = singleRaceYears(t, "D158");
    for (int year : published) {
      codeYear(t, "D158", vintage(published), year, rows);
    }
    return rows;
  }

  /** The years a single-race database currently publishes; always asked live. */
  static TreeSet<Integer> singleRaceYears(Source t, String db) throws IOException {
    String xml = template(db);
    xml = setParameter(xml, "B_2", "*None*");
    xml = setParameter(xml, "O_show_totals", "false");
    TreeSet<Integer> years = new TreeSet<>();
    for (JsonNode r : query(t, db, null, xml, new Levels(new String[] {"year"}, (String) null))) {
      years.add(parseYear(r));
    }
    if (years.isEmpty() || years.first() != FIRST_SINGLE_RACE_YEAR) {
      throw new IOException("CDC WONDER " + db + ": expected years from "
          + FIRST_SINGLE_RACE_YEAR + ", got " + years);
    }
    return years;
  }

  /** Raw-cache version of a single-race database's responses. */
  static String vintage(TreeSet<Integer> publishedYears) {
    return "through-" + publishedYears.last();
  }

  private static void codeYear(Source t, String db, String version, int year,
      List<Map<String, Object>> rows) throws IOException {
    String xml = template(db);
    xml = setParameter(xml, "B_2", db + ".V2-level3");
    xml = setParameter(xml, "F_" + db + ".V1", String.valueOf(year));
    xml = setParameter(xml, "O_show_suppressed", "true");
    xml = setParameter(xml, "O_show_totals", "false");
    List<JsonNode> result =
        query(t, db, version, xml, new Levels(new String[] {"year", "cause"}, "icd_code"));
    if (result.isEmpty()) {
      throw new IOException("CDC WONDER " + db + ": no rows for year " + year);
    }
    for (JsonNode r : result) {
      requireYear(db, year, parseYear(r));
      String code = requireText(r, "icd_code");
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("year", year);
      row.put("icd_code", code);
      row.put("cause", requireText(r, "cause"));
      row.put("icd_category", code.length() > 3 ? code.substring(0, 3) : code);
      putMeasures(row, r, db);
      rows.add(row);
    }
  }

  private static List<Map<String, Object>> by113Cause(Source t) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<>();
    for (String db : new String[] {"D76", "D158"}) {
      String xml = template(db);
      xml = setParameter(xml, "B_2", db + ".V4");
      xml = setParameter(xml, "O_ucd", db + ".V4");
      xml = setParameter(xml, "O_show_suppressed", "true");
      xml = setParameter(xml, "O_show_totals", "false");
      if ("D76".equals(db)) {
        xml = setParameter(xml, "F_D76.V1", years(FIRST_YEAR, FIRST_SINGLE_RACE_YEAR - 1));
      }
      String version = "D76".equals(db) ? CLOSED_DATABASE : vintage(singleRaceYears(t, db));
      List<JsonNode> result = query(t, db, version, xml,
          new Levels(new String[] {"year", "cause"}, (String) null));
      if (result.isEmpty()) {
        throw new IOException("CDC WONDER " + db + ": no 113 Cause List rows");
      }
      for (JsonNode r : result) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("year", parseYear(r));
        putCause(row, r, db);
        putMeasures(row, r, db);
        rows.add(row);
      }
    }
    return rows;
  }

  /** The 113 Cause List columns of one row, from its label and hierarchy depth. */
  static void putCause(Map<String, Object> row, JsonNode r, String db) throws IOException {
    String label = requireText(r, "cause");
    boolean rankable = label.startsWith("#");
    String name = (rankable ? label.substring(1) : label).trim();
    Matcher m = ICD_RANGE.matcher(name);
    // The list's residual cause is the one entry published without a code range.
    boolean residual = name.equals(RESIDUAL_CAUSE);
    if (!residual && !m.matches()) {
      throw new IOException("CDC WONDER " + db + ": 113 cause without ICD codes: " + label);
    }
    row.put("cause_113", residual ? name : m.group(1));
    row.put("icd_codes", residual ? null : m.group(2));
    row.put("hierarchy_level", Integer.parseInt(requireText(r, "hierarchy_level")));
    row.put("is_rankable", rankable);
  }

  /**
   * Year x 113 cause x ten-year age group. One request per year keeps each result under
   * WONDER's row limit with suppressed rows shown.
   */
  private static List<Map<String, Object>> by113CauseAge(Source t) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<>();
    for (int year = FIRST_YEAR; year < FIRST_SINGLE_RACE_YEAR; year++) {
      cause113AgeYear(t, "D76", CLOSED_DATABASE, year, rows);
    }
    TreeSet<Integer> published = singleRaceYears(t, "D158");
    for (int year : published) {
      cause113AgeYear(t, "D158", vintage(published), year, rows);
    }
    return rows;
  }

  private static void cause113AgeYear(Source t, String db, String version, int year,
      List<Map<String, Object>> rows) throws IOException {
    String xml = template(db);
    xml = setParameter(xml, "B_2", db + ".V4");
    xml = setParameter(xml, "B_3", db + ".V5");
    xml = setParameter(xml, "O_ucd", db + ".V4");
    xml = setParameter(xml, "F_" + db + ".V1", String.valueOf(year));
    xml = setParameter(xml, "O_show_suppressed", "true");
    xml = setParameter(xml, "O_show_totals", "false");
    List<JsonNode> result = query(t, db, version, xml,
        new Levels(new String[] {"year", "cause", "age_group"}, (String) null));
    if (result.isEmpty()) {
      throw new IOException("CDC WONDER " + db + ": no 113 cause by age rows for year " + year);
    }
    for (JsonNode r : result) {
      Map<String, Object> row = new LinkedHashMap<>();
      requireYear(db, year, parseYear(r));
      row.put("year", parseYear(r));
      putCause(row, r, db);
      row.put("age_group", requireText(r, "age_group").trim());
      putMeasures(row, r, db);
      rows.add(row);
    }
  }

  private static List<Map<String, Object>> byPregnancyCategory(Source t) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<>();
    // {database, cause basis, filter parameter suffix}
    String[][] plans = {
        {"D76", "underlying", "F_D76.V2"},
        {"D158", "underlying", "F_D158.V2"},
        {"D77", "any_mention", "V_D77.V13"},
        {"D157", "any_mention", "V_D157.V13"},
    };
    for (String[] plan : plans) {
      String db = plan[0];
      boolean bridged = "D76".equals(db) || "D77".equals(db);
      String version = bridged ? CLOSED_DATABASE : vintage(singleRaceYears(t, db));
      for (Map.Entry<String, String> category : PREGNANCY_CATEGORIES.entrySet()) {
        String xml = template(db);
        xml = setParameter(xml, "B_2", "*None*");
        xml = setParameter(xml, plan[2], category.getKey());
        xml = setParameter(xml, "O_show_suppressed", "true");
        xml = setParameter(xml, "O_show_totals", "false");
        // A category with no deaths in any year legitimately returns an empty table.
        for (JsonNode r : query(t, db, version, xml,
            new Levels(new String[] {"year"}, (String) null))) {
          int year = parseYear(r);
          if (bridged && year >= FIRST_SINGLE_RACE_YEAR) {
            continue;
          }
          Map<String, Object> row = new LinkedHashMap<>();
          row.put("year", year);
          row.put("cause_basis", plan[1]);
          row.put("icd_category", category.getKey());
          row.put("category_name", category.getValue());
          putMeasures(row, r, db);
          // WONDER ignores a filter it does not recognize and answers with all-cause totals,
          // millions of deaths a year; no category here comes within orders of that.
          Long deaths = (Long) row.get("deaths");
          if (deaths != null && deaths > 10_000L) {
            throw new IOException("CDC WONDER " + db + ": " + category.getKey() + " " + year
                + " returned " + deaths + " deaths; the category filter was not applied");
          }
          rows.add(row);
        }
      }
    }
    return rows;
  }

  // ---------------------------------------------------------------------
  // Parsing
  // ---------------------------------------------------------------------

  /** Group-level layout of one response: label columns, plus the innermost level's code. */
  static final class Levels extends AbstractCdcWonderResponseTransformer {
    private final GroupLevel[] levels;
    private final boolean causeList;
    private final String[] measures;

    Levels(String[] labels, String innermostCodeColumn) {
      levels = new GroupLevel[labels.length];
      for (int i = 0; i < labels.length; i++) {
        levels[i] = i == labels.length - 1 && innermostCodeColumn != null
            ? new GroupLevel(labels[i], innermostCodeColumn) : new GroupLevel(labels[i]);
      }
      causeList = labels.length > 1 && innermostCodeColumn == null;
      measures = new String[] {"deaths", "population", "crude_rate"};
    }

    /** Layout with a caller-chosen measure list; the "cause" level carries its depth. */
    Levels(String[] labels, List<String> measures) {
      levels = new GroupLevel[labels.length];
      for (int i = 0; i < labels.length; i++) {
        levels[i] = new GroupLevel(labels[i]);
      }
      causeList = Arrays.asList(labels).indexOf("cause") == 1;
      this.measures = measures.toArray(new String[0]);
    }

    @Override protected GroupLevel[] groupLevels() {
      return levels;
    }

    @Override protected String[] measureColumns() {
      return measures.clone();
    }

    @Override protected String extraColumnName(int level) {
      return causeList && level == 1 ? "hierarchy_level" : null;
    }

    @Override protected String extraAttribute(int level, Element labelCell) {
      return labelCell.hasAttribute("h") ? labelCell.getAttribute("h") : null;
    }
  }

  static List<JsonNode> query(Source source, String db, String version,
      String requestXml, Levels levels) throws IOException {
    String response = source.fetch(db, version, requestXml);
    List<JsonNode> rows = new ArrayList<>();
    for (JsonNode r : MAPPER.readTree(levels.transform(response, null))) {
      rows.add(r);
    }
    return rows;
  }

  /** The response, if it is a complete data table; error pages never reach the cache. */
  private static String requireComplete(String db, String response) throws IOException {
    if (!response.contains("<data-table")) {
      throw new IOException("CDC WONDER " + db + ": response has no data table: "
          + messages(response));
    }
    if (response.contains(TRUNCATED_NOTICE)) {
      throw new IOException("CDC WONDER " + db + ": result too long, suppressed rows were "
          + "omitted: " + messages(response));
    }
    return response;
  }

  /** Live requests read through the raw cache. */
  static final class Source {
    private final Transport transport;
    private final RawCache cache;

    Source(Transport transport, RawCache cache) {
      this.transport = transport;
      this.cache = cache;
    }

    /** @param version raw-cache version of the response, or null to always ask the database */
    String fetch(String db, String version, String requestXml) throws IOException {
      if (version == null) {
        return requireComplete(db, transport.post(db, requestXml));
      }
      String key = db + "/" + version + "/" + sha256(requestXml);
      // WONDER declares ISO-8859-1, which round-trips every byte.
      try (InputStream in = cache.openStream(key, () -> new ByteArrayInputStream(
          requireComplete(db, transport.post(db, requestXml))
              .getBytes(StandardCharsets.ISO_8859_1)))) {
        return new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
      }
    }
  }

  private static String sha256(String text) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256")
          .digest(text.getBytes(StandardCharsets.UTF_8));
      return String.format(Locale.ROOT, "%064x", new BigInteger(1, digest));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  private static String messages(String response) {
    StringBuilder sb = new StringBuilder();
    Matcher m = MESSAGE.matcher(response);
    while (m.find() && sb.length() < 500) {
      sb.append(m.group(1).trim()).append(' ');
    }
    return sb.toString().trim();
  }

  /** Some WONDER year labels carry trailing padding, e.g. "2024 ". */
  static int parseYear(JsonNode row) throws IOException {
    String year = requireText(row, "year").trim();
    if (!year.matches("\\d{4}")) {
      throw new IOException("CDC WONDER: unrecognized year label '" + year + "'");
    }
    return Integer.parseInt(year);
  }

  static void requireYear(String db, int requested, int returned) throws IOException {
    if (requested != returned) {
      throw new IOException("CDC WONDER " + db + ": asked for year " + requested
          + " but received " + returned + "; the year filter was not applied");
    }
  }

  static String requireText(JsonNode row, String field) throws IOException {
    JsonNode v = row.get(field);
    if (v == null || v.isNull() || v.asText().isEmpty()) {
      throw new IOException("CDC WONDER: row without " + field + ": " + row);
    }
    return v.asText();
  }

  private static void putMeasures(Map<String, Object> row, JsonNode r, String db)
      throws IOException {
    String deaths = requireText(r, "deaths");
    boolean suppressed = "Suppressed".equals(deaths);
    row.put("deaths", suppressed ? null : parseCount(deaths));
    row.put("is_suppressed", suppressed);
    String population = requireText(r, "population");
    row.put("population", NOT_APPLICABLE.equals(population) ? null : parseCount(population));
    row.put("crude_rate", parseRate(requireText(r, "crude_rate")));
    row.put("wonder_database", db);
  }

  /**
   * WONDER's value for a measure with no denominator: deaths of unknown age ("Not Stated") carry
   * no population and no rate. Only tables that can return such rows declare population nullable.
   */
  private static final String NOT_APPLICABLE = "Not Applicable";

  static Long parseCount(String value) throws IOException {
    if (!value.matches("\\d+")) {
      throw new IOException("CDC WONDER: unrecognized count '" + value + "'");
    }
    return Long.valueOf(value);
  }

  /**
   * A crude rate, or null for the two non-numeric values WONDER publishes: "Suppressed" and
   * "Unreliable" (fewer than 20 deaths).
   */
  static Double parseRate(String value) throws IOException {
    if ("Suppressed".equals(value) || "Unreliable".equals(value) || NOT_APPLICABLE.equals(value)) {
      return null;
    }
    if (!value.matches("\\d+(\\.\\d+)?")) {
      throw new IOException("CDC WONDER: unrecognized crude rate '" + value + "'");
    }
    return Double.valueOf(value);
  }

  // ---------------------------------------------------------------------
  // Request bodies
  // ---------------------------------------------------------------------

  static String template(String db) throws IOException {
    String name = "/health/cdc-wonder/" + db.toLowerCase(Locale.ROOT) + ".xml";
    try (InputStream in = CdcWonderIcd10DataProvider.class.getResourceAsStream(name)) {
      if (in == null) {
        throw new IOException("CDC WONDER: missing request template " + name);
      }
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  /** Replaces every {@code <parameter>} named {@code name} with one holding {@code values}. */
  static String setParameter(String xml, String name, String... values) {
    String stripped = Pattern
        .compile("<parameter><name>" + Pattern.quote(name) + "</name>.*?</parameter>\\s*",
            Pattern.DOTALL)
        .matcher(xml).replaceAll("");
    StringBuilder p = new StringBuilder("<parameter><name>").append(name).append("</name>");
    for (String v : values) {
      p.append("<value>").append(v).append("</value>");
    }
    p.append("</parameter>\n");
    int end = stripped.lastIndexOf("</request-parameters>");
    return stripped.substring(0, end) + p + stripped.substring(end);
  }

  static String[] years(int first, int last) {
    String[] years = new String[last - first + 1];
    Arrays.setAll(years, i -> String.valueOf(first + i));
    return years;
  }

  // ---------------------------------------------------------------------
  // HTTP
  // ---------------------------------------------------------------------

  /**
   * Live transport: spaces requests across all instances and retries throttled responses. It
   * sends the Java runtime's own User-Agent; WONDER's edge answers 403 to
   * {@code java.net.http.HttpClient}'s default one, hence {@link HttpURLConnection}.
   */
  static final class WonderTransport implements Transport {
    private static long lastRequestAt;

    private final String baseUrl;

    WonderTransport(String baseUrl) {
      this.baseUrl = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
    }

    @Override public String post(String database, String requestXml) throws IOException {
      byte[] form = ("request_xml=" + URLEncoder.encode(requestXml, StandardCharsets.UTF_8)
          + "&accept_datause_restrictions=true").getBytes(StandardCharsets.UTF_8);
      URL url = URI.create(baseUrl + database).toURL();
      for (int attempt = 1;; attempt++) {
        awaitSlot();
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setConnectTimeout(60_000);
        c.setReadTimeout(600_000);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        try (OutputStream out = c.getOutputStream()) {
          out.write(form);
        }
        int status = c.getResponseCode();
        if (status == 200) {
          try (InputStream in = c.getInputStream()) {
            // WONDER declares charset=ISO-8859-1.
            return new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
          }
        }
        String error = errorText(c);
        // Asking again during a block only extends it; the next run resumes from the cache.
        boolean retriable = (status == 429 || status == 503) && !error.contains(BLOCKED_NOTICE);
        if (!retriable || attempt >= MAX_ATTEMPTS) {
          throw new IOException("CDC WONDER " + database + ": HTTP " + status + " after "
              + attempt + " attempt(s): " + error);
        }
        LOGGER.warn("CDC WONDER {}: HTTP {} (attempt {}/{}), retrying", database, status,
            attempt, MAX_ATTEMPTS);
      }
    }

    private static String errorText(HttpURLConnection c) throws IOException {
      return messages(ResponseText.read(c.getErrorStream(), c.getContentEncoding(),
          StandardCharsets.ISO_8859_1));
    }

    private static synchronized void awaitSlot() throws IOException {
      long wait = lastRequestAt + MIN_REQUEST_SPACING_MS - System.currentTimeMillis();
      if (wait > 0) {
        try {
          Thread.sleep(wait);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          throw new IOException("CDC WONDER: interrupted while pacing requests", e);
        }
      }
      lastRequestAt = System.currentTimeMillis();
    }
  }
}
