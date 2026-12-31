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
package org.apache.calcite.adapter.govdata.ref;
// storage-provider-guard:allow-scheme - storage-dispatch layer: inspecting a URI scheme here is the legitimate job (provider dispatch / S3 path handling / endpoint SSL config), not a consumer branching local-vs-remote.

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.ModelOperand;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.govdata.AbstractGovDataDownloader;
import org.apache.calcite.adapter.govdata.DuckDbExtensionInstaller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for figi_instruments that batches 100 tickers per OpenFIGI request.
 *
 * <p>Instead of making one HTTP call per ticker (10,354 calls ≈ 7 hours), this provider:
 * <ol>
 *   <li>Loads all tickers from the already-materialized {@code sec_company_tickers} table</li>
 *   <li>Chunks them into batches of 100 (OpenFIGI batch limit)</li>
 *   <li>Makes ~104 HTTP requests at 25 req/min ≈ 4 minutes</li>
 *   <li>Returns all results as a single Iterator</li>
 * </ol>
 *
 * <p>SEC writes the suffix of a non-common-stock symbol after a dash, which OpenFIGI does not
 * recognise; {@link #openFigiSymbol} gives the OpenFIGI spelling to request. Every record keeps the
 * SEC ticker, so {@code figi_instruments.ticker} joins to {@code sec_company_tickers.ticker}.
 *
 * <p>S3 credentials for reading {@code sec_company_tickers} are sourced from environment
 * variables ({@code AWS_ACCESS_KEY_ID}, {@code AWS_SECRET_ACCESS_KEY},
 * {@code AWS_ENDPOINT_OVERRIDE}, {@code AWS_REGION}) which are set by {@code .env.prod}
 * before the ETL run.
 *
 * <p>The tickers table path is resolved from the {@code GOVDATA_PARQUET_DIR} system property
 * (set by {@code GovDataSchemaFactory} from the model {@code directory} operand).
 *
 * <p>{@code sec_company_tickers} must appear before {@code figi_instruments} in
 * {@code ref-schema.yaml} so it is committed to Iceberg before this provider runs.
 */
public class FigiDataProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(FigiDataProvider.class);

  private static final String OPENFIGI_URL = "https://api.openfigi.com/v3/mapping";
  private static final int BATCH_SIZE = 100;
  /** 2.5 seconds between requests → 24 req/min, safely under the 25 req/min API key limit. */
  private static final long RATE_LIMIT_DELAY_MS = 2500;

  /** How long a 429 takes to clear: OpenFIGI limits requests per minute. */
  private static final long RATE_LIMIT_WINDOW_MS = 65000;

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final Pattern PREFERRED_SUFFIX = Pattern.compile("P[A-Z]?");
  private static final Pattern SERIES_WARRANT_SUFFIX = Pattern.compile("WT([A-Z])");
  private static final Pattern CLASS_SUFFIX = Pattern.compile("[A-Z]");

  public FigiDataProvider() {
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {

    String tickersPath = resolveTickersPath();
    if (tickersPath == null || tickersPath.isEmpty()) {
      LOGGER.warn("FigiDataProvider: GOVDATA_PARQUET_DIR not set, cannot load tickers");
      return Collections.emptyIterator();
    }

    List<String> tickers = loadTickers(tickersPath);
    if (tickers.isEmpty()) {
      LOGGER.warn("FigiDataProvider: no tickers found at {}", tickersPath);
      return Collections.emptyIterator();
    }

    // OpenFIGI key is optional (the API works unauthenticated, just rate-limited). Read it from
    // where it lives in the model — the source's X-OPENFIGI-APIKEY header — and pass it through;
    // an absent key is a valid degraded (rate-limited) mode, not a failure.
    java.util.Map<String, String> figiHeaders =
        config.getSource() != null ? config.getSource().getHeaders() : null;
    String apiKey = figiHeaders != null ? figiHeaders.get("X-OPENFIGI-APIKEY") : null;
    LOGGER.info("FigiDataProvider: fetching FIGI for {} tickers in batches of {} (api key: {})",
        tickers.size(), BATCH_SIZE, apiKey != null && !apiKey.isEmpty() ? "set" : "not set");

    List<String> requestable = requestableTickers(tickers);
    LOGGER.info("FigiDataProvider: {} of {} tickers have an OpenFIGI ticker symbol",
        requestable.size(), tickers.size());

    List<Map<String, Object>> allRecords =
        fetchAllFigi(requestable, apiKey, config.getSource().getRateLimit());
    LOGGER.info("FigiDataProvider: total {} instrument records from {} tickers",
        allRecords.size(), requestable.size());
    return allRecords.iterator();
  }

  private String resolveTickersPath() {
    String parquetDir = System.getProperty("GOVDATA_PARQUET_DIR");
    if (parquetDir == null || parquetDir.isEmpty()) {
      return null;
    }
    String path = parquetDir + "/ref/sec_company_tickers";
    // Normalize: s3:/ → s3:// (StorageProvider.normalizePath equivalent)
    return path.replace("s3:/", "s3://").replace("s3:///", "s3://");
  }

  /** The distinct tickers of the latest as_of capture in the Iceberg table at the path. */
  static String latestTickersSql(String tickersPath) {
    String scan = "iceberg_scan('" + tickersPath + "', allow_moved_paths=true)";
    return "SELECT DISTINCT ticker FROM " + scan
        + " WHERE as_of = (SELECT MAX(as_of) FROM " + scan + ")"
        + " AND ticker IS NOT NULL ORDER BY ticker";
  }

  /**
   * Returns the OpenFIGI ticker symbol of an SEC ticker, or null when there is none.
   *
   * <p>Share classes ({@code BRK-B} to {@code BRK/B}), warrants ({@code -WT} to {@code /WS},
   * {@code -WTA} to {@code /WS/A}), units ({@code -UN} to {@code /U}), rights ({@code -RI} to
   * {@code -R}) and when-issued stock ({@code -WI} to {@code -W}) have one. Preferred series ({@code -P}, {@code -PA}) do not: OpenFIGI names a
   * preferred by coupon and maturity, which the SEC symbol does not carry.
   */
  static String openFigiSymbol(String secTicker) {
    int dash = secTicker.indexOf('-');
    if (dash < 0) {
      return secTicker;
    }
    String base = secTicker.substring(0, dash);
    String suffix = secTicker.substring(dash + 1);
    if (PREFERRED_SUFFIX.matcher(suffix).matches()) {
      return null;
    }
    if (CLASS_SUFFIX.matcher(suffix).matches()) {
      return base + "/" + suffix;
    }
    if ("WT".equals(suffix)) {
      return base + "/WS";
    }
    Matcher seriesWarrant = SERIES_WARRANT_SUFFIX.matcher(suffix);
    if (seriesWarrant.matches()) {
      return base + "/WS/" + seriesWarrant.group(1);
    }
    if ("UN".equals(suffix)) {
      return base + "/U";
    }
    if ("RI".equals(suffix)) {
      return base + "-R";
    }
    if ("WI".equals(suffix)) {
      return base + "-W";
    }
    throw new IllegalArgumentException("no OpenFIGI symbol rule for the suffix of SEC ticker "
        + secTicker);
  }

  /** The tickers that have an OpenFIGI symbol to request. */
  static List<String> requestableTickers(List<String> secTickers) {
    List<String> requestable = new ArrayList<String>();
    for (String ticker : secTickers) {
      if (openFigiSymbol(ticker) != null) {
        requestable.add(ticker);
      }
    }
    return requestable;
  }

  @SuppressWarnings("MixedMutabilityReturnType")
  private List<String> loadTickers(String tickersPath) {
    try (Connection conn = createDuckDBWithS3(tickersPath);
         Statement stmt = conn.createStatement()) {

      stmt.execute("LOAD '" + DuckDbExtensionInstaller.getLocalExtensionPath("iceberg") + "'");
      String sql = latestTickersSql(tickersPath);

      LOGGER.debug("FigiDataProvider: loading tickers from {}", tickersPath);
      ResultSet rs = stmt.executeQuery(sql);

      List<String> tickers = new ArrayList<String>();
      while (rs.next()) {
        String ticker = rs.getString(1);
        if (ticker != null && !ticker.isEmpty()) {
          tickers.add(ticker);
        }
      }

      LOGGER.info("FigiDataProvider: loaded {} tickers from sec_company_tickers", tickers.size());
      return tickers;

    } catch (Exception e) {
      // A query/connection failure here is not "sec_company_tickers legitimately has zero
      // tickers" -- that table always has many rows once materialized. Returning empty would
      // let fetch() silently produce a 0-row figi_instruments table (see the isEmpty() check
      // right after loadTickers() is called) instead of surfacing the real dependency-ordering
      // or connectivity problem.
      throw new RuntimeException("FigiDataProvider: failed to load tickers from " + tickersPath
          + ". Ensure sec_company_tickers has been materialized first.", e);
    }
  }

  private Connection createDuckDBWithS3(String tickersPath) throws java.sql.SQLException {
    Connection conn = AbstractGovDataDownloader.getDuckDBConnection(null);

    // S3 credentials come from the model (the s3Config operand the factory builds), not env.
    String keyId = ModelOperand.getString("ref.s3Config.accessKeyId");
    String secret = ModelOperand.getString("ref.s3Config.secretAccessKey");
    String endpoint = ModelOperand.getString("ref.s3Config.endpoint");
    String region = ModelOperand.getString("ref.s3Config.region");

    if (keyId == null || keyId.isEmpty() || secret == null || secret.isEmpty()) {
      // A local tickers path needs no credentials. An s3:// one does: the model carries them, and
      // DuckDB's default chain would instead pick up whatever secret the host happens to hold (a
      // persistent secret left by another process pointed this at R2 with expired credentials).
      if (tickersPath.startsWith("s3://")) {
        throw new java.sql.SQLException("no S3 credentials in the model at ref.s3Config for "
            + tickersPath);
      }
      return conn;
    }

    StringBuilder sql = new StringBuilder();
    sql.append("CREATE OR REPLACE SECRET figi_s3 (TYPE s3, PROVIDER config, ");
    sql.append("KEY_ID '").append(keyId).append("', ");
    sql.append("SECRET '").append(secret).append("'");

    if (region != null && !region.isEmpty()) {
      sql.append(", REGION '").append(region).append("'");
    }

    if (endpoint != null && !endpoint.isEmpty()) {
      String host = endpoint.startsWith("https://") ? endpoint.substring("https://".length())
          : endpoint.startsWith("http://") ? endpoint.substring("http://".length()) : endpoint;
      sql.append(", ENDPOINT '").append(host).append("'");
      sql.append(", URL_STYLE 'path'");
      sql.append(", USE_SSL ").append(!endpoint.startsWith("http://"));
    }

    sql.append(")");

    try {
      conn.createStatement().execute(sql.toString());
    } catch (java.sql.SQLException e) {
      LOGGER.warn("FigiDataProvider: failed to configure S3 credentials: {}", e.getMessage());
    }

    return conn;
  }

  private List<Map<String, Object>> fetchAllFigi(final List<String> tickers, final String apiKey,
      HttpSourceConfig.RateLimitConfig rateLimit) throws IOException {
    List<Map<String, Object>> allRecords = new ArrayList<Map<String, Object>>();
    int totalBatches = (tickers.size() + BATCH_SIZE - 1) / BATCH_SIZE;

    for (int i = 0; i < tickers.size(); i += BATCH_SIZE) {
      List<String> batch = tickers.subList(i, Math.min(i + BATCH_SIZE, tickers.size()));
      int batchNum = i / BATCH_SIZE + 1;

      LOGGER.info("FigiDataProvider: batch {}/{} ({} tickers)", batchNum, totalBatches,
          batch.size());

      String responseBody = postWithRetries(() -> post(batch, apiKey), rateLimit,
          FigiDataProvider::pause);
      allRecords.addAll(parseResponse(responseBody, batch));

      if (i + BATCH_SIZE < tickers.size()) {
        pause(RATE_LIMIT_DELAY_MS);
      }
    }

    return allRecords;
  }

  /** One HTTP answer to a mapping request. */
  static final class Response {
    final int status;
    final String body;

    Response(int status, String body) {
      this.status = status;
      this.body = body;
    }
  }

  /** Sends one mapping request. */
  interface Request {
    Response send() throws IOException;
  }

  /** Waits between requests. */
  interface Pause {
    void millis(long millis) throws IOException;
  }

  /**
   * Returns the body of a successful answer. A status listed in the source's {@code retryOn} is
   * retried up to {@code maxRetries} times, doubling {@code retryBackoffMs} each time (a 429 waits
   * out the rate-limit window instead). Any other status, or running out of retries, fails the
   * fetch: the table is overwritten as a whole, so it cannot be written without a batch.
   */
  static String postWithRetries(Request request, HttpSourceConfig.RateLimitConfig rateLimit,
      Pause pause) throws IOException {
    for (int attempt = 0; ; attempt++) {
      Response response = request.send();
      if (response.status == 200) {
        return response.body;
      }
      boolean retryable = false;
      for (int status : rateLimit.getRetryOn()) {
        retryable |= status == response.status;
      }
      if (!retryable || attempt >= rateLimit.getMaxRetries()) {
        throw new IOException("OpenFIGI answered HTTP " + response.status + " after "
            + (attempt + 1) + " attempt(s)");
      }
      long wait = response.status == 429
          ? RATE_LIMIT_WINDOW_MS : rateLimit.getRetryBackoffMs() << attempt;
      LOGGER.warn("FigiDataProvider: HTTP {} from OpenFIGI, retrying in {} ms",
          response.status, wait);
      pause.millis(wait);
    }
  }

  private static void pause(long millis) throws IOException {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new InterruptedIOException("interrupted while pacing OpenFIGI requests");
    }
  }

  private static Response post(List<String> tickers, String apiKey) throws IOException {
    String requestJson = requestJson(tickers);

    URL url = URI.create(OPENFIGI_URL).toURL();
    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
    conn.setRequestMethod("POST");
    conn.setRequestProperty("Content-Type", "application/json");
    if (apiKey != null && !apiKey.isEmpty()) {
      conn.setRequestProperty("X-OPENFIGI-APIKEY", apiKey);
    }
    conn.setDoOutput(true);
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(60000);

    byte[] requestBytes = requestJson.getBytes(StandardCharsets.UTF_8);
    conn.setRequestProperty("Content-Length", String.valueOf(requestBytes.length));
    NetworkOutageWait.connect(conn);
    try (OutputStream out = conn.getOutputStream()) {
      out.write(requestBytes);
    }

    int responseCode = conn.getResponseCode();
    if (responseCode != 200) {
      return new Response(responseCode, null);
    }
    try (InputStream in = conn.getInputStream()) {
      return new Response(responseCode, new String(in.readAllBytes(), StandardCharsets.UTF_8));
    }
  }

  /** The mapping request body for a batch of SEC tickers, in order. */
  static String requestJson(List<String> secTickers) {
    ArrayNode requestBody = MAPPER.createArrayNode();
    for (String ticker : secTickers) {
      ObjectNode item = MAPPER.createObjectNode();
      item.put("idType", "TICKER");
      item.put("idValue", openFigiSymbol(ticker));
      requestBody.add(item);
    }
    return requestBody.toString();
  }

  /**
   * Parses the OpenFIGI batch response into records using OpenFIGI field names.
   *
   * <p>Response is an array of per-item results, one per input ticker.
   * Each result is either {@code {"data":[...]}} or {@code {"error":"..."}}.
   * Fields are kept in OpenFIGI naming (e.g., {@code exchCode}) because the
   * figi_instruments column config maps them via {@code source:} to our names. The exception is
   * the record's symbol, which is the SEC one the result answers.
   */
  static List<Map<String, Object>> parseResponse(String json, List<String> tickers)
      throws IOException {
    List<Map<String, Object>> records = new ArrayList<Map<String, Object>>();

    JsonNode root = MAPPER.readTree(json);
    if (!root.isArray() || root.size() != tickers.size()) {
      throw new IOException("OpenFIGI did not answer each of the " + tickers.size()
          + " requested tickers: " + json.substring(0, Math.min(json.length(), 200)));
    }

    int errorCount = 0;
    for (int i = 0; i < root.size(); i++) {
      JsonNode resultSet = root.get(i);
      JsonNode error = resultSet.path("error");
      if (!error.isMissingNode()) {
        errorCount++;
        continue;
      }
      JsonNode data = resultSet.path("data");
      if (!data.isArray()) {
        continue;
      }
      for (JsonNode instrument : data) {
        Map<String, Object> record = new HashMap<String, Object>();
        record.put("figi", textOrNull(instrument, "figi"));
        record.put("ticker", tickers.get(i));
        record.put("name", textOrNull(instrument, "name"));
        record.put("exchCode", textOrNull(instrument, "exchCode"));
        record.put("marketSector", textOrNull(instrument, "marketSector"));
        record.put("securityType", textOrNull(instrument, "securityType"));
        record.put("securityType2", textOrNull(instrument, "securityType2"));
        record.put("securityDescription", textOrNull(instrument, "securityDescription"));
        record.put("compositeFIGI", textOrNull(instrument, "compositeFIGI"));
        record.put("shareClassFIGI", textOrNull(instrument, "shareClassFIGI"));
        records.add(record);
      }
    }

    if (errorCount > 0) {
      LOGGER.debug("FigiDataProvider: {} of {} batch items had no match",
          errorCount, root.size());
    }

    return records;
  }

  private static String textOrNull(JsonNode node, String field) {
    JsonNode value = node.path(field);
    return value.isMissingNode() || value.isNull() ? null : value.asText();
  }
}
