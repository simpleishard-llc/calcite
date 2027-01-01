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
package org.apache.calcite.adapter.govdata.housing;

import org.apache.calcite.adapter.file.etl.CrossProcessRateLimiter;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseText;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Streaming transformer for {@code income_limits_county} (HUD Income Limits at HUD-area grain).
 *
 * <p>The HUD USER API exposes county/metro income limits only per area, so for one
 * {@code (year, state)} fetch unit this transformer first reads the state's HUD area list
 * ({@code fmr/listCounties/{state}} — the source URL) and then streams {@code il/data/{area}} for
 * each area, yielding one row per HUD area. Keeping the fetch unit at {@code (year, state)} (rather
 * than fanning out a per-area dimension) means each state overwrites exactly its own partition and
 * the ~3k-area universe never becomes 3k partitions.
 *
 * <p>{@code fips_code} is the HUD 10-digit area code ({@code state+county+subdivision}); the first
 * 5 digits are the county FIPS. Areas whose {@code il/data} lookup returns no record (HTTP 404) are
 * skipped as honest absences; transient 429/5xx responses are retried and then propagated.
 *
 * <p>Every request is paced by the source's {@code rateLimit}, on the host-wide budget the other
 * HUD tables draw from, and {@code retryBackoffMs} is the first backoff step.
 */
public class HudCountyIncomeLimitsStreamingTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(HudCountyIncomeLimitsStreamingTransformer.class);

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String API_MARKER = "/hudapi/public/";
  private static final int HTTP_TOO_MANY_REQUESTS = 429;
  private static final int CONNECT_TIMEOUT_MS = 30_000;
  private static final int READ_TIMEOUT_MS = 60_000;
  private static final int MAX_RETRIES = 5;

  /**
   * Rate-limit waits allowed for one request on top of {@link #MAX_RETRIES}. HUD allows 60
   * requests per minute per token, shared by every thread and process using it, so a 429 that
   * names its {@code Retry-After} is a turn to wait for rather than a failed attempt.
   */
  private static final int MAX_RATE_LIMIT_WAITS = 30;

  /** Ceiling on any single wait, including a server-supplied {@code Retry-After}. */
  private static final long MAX_BACKOFF_MS = 60_000L;

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String year = context.getDimensionValues().get("year");
    String state = context.getDimensionValues().get("state");
    if (year == null || state == null) {
      throw new IllegalStateException("income_limits_county requires 'year' and 'state' dimensions");
    }
    String auth = context.getHeaders() != null ? context.getHeaders().get("Authorization") : null;
    if (auth == null || auth.trim().isEmpty() || auth.trim().equalsIgnoreCase("Bearer")) {
      throw new IllegalStateException("income_limits_county requires a HUD_TOKEN Authorization header");
    }
    HttpSourceConfig.RateLimitConfig rateLimit = context.getRateLimit();
    if (rateLimit == null) {
      throw new IllegalStateException("income_limits_county requires a source rateLimit");
    }
    String listUrl = context.getUrl();
    String dataBase = dataBase(listUrl);

    List<String> areaCodes = fetchAreaCodes(listUrl, auth, state, year, rateLimit);
    LOGGER.info("income_limits_county[{},{}]: {} HUD areas", year, state, areaCodes.size());
    return new CountyIlIterator(areaCodes, dataBase, auth, year, state, rateLimit);
  }

  /** The {@code il/data/} prefix belonging to an area-list URL. */
  static String dataBase(String listUrl) throws IOException {
    int marker = listUrl.indexOf(API_MARKER);
    if (marker < 0) {
      throw new IOException("income_limits_county: unexpected HUD URL (no " + API_MARKER + "): " + listUrl);
    }
    return listUrl.substring(0, marker + API_MARKER.length()) + "il/data/";
  }

  /** The row of one area, or null when HUD publishes no record for it. */
  Map<String, Object> fetchArea(String dataBase, String fips, String year, String auth,
      HttpSourceConfig.RateLimitConfig rateLimit) throws IOException {
    String body = get(dataBase + fips + "?year=" + year, auth, rateLimit);
    if (body == null) {
      return null;
    }
    JsonNode data = MAPPER.readTree(body).path("data");
    return data.isMissingNode() || data.isNull() ? null : mapRow(fips, data);
  }

  /** Reads the state's HUD area list (a bare JSON array of {@code {fips_code,...}}). */
  List<String> fetchAreaCodes(String listUrl, String auth, String state, String year,
      HttpSourceConfig.RateLimitConfig rateLimit) throws IOException {
    String body = get(listUrl, auth, rateLimit);
    if (body == null) {
      throw new IOException("income_limits_county[" + year + "," + state + "]: no area list from " + listUrl);
    }
    JsonNode root = MAPPER.readTree(body);
    if (!root.isArray()) {
      throw new IOException("income_limits_county[" + year + "," + state
          + "]: expected JSON array from listCounties, got: "
          + ResponseText.printable(body.substring(0, Math.min(200, body.length()))));
    }
    List<String> codes = new ArrayList<String>();
    for (JsonNode n : root) {
      JsonNode f = n.path("fips_code");
      if (!f.isMissingNode() && !f.isNull() && !f.asText().isEmpty()) {
        codes.add(f.asText());
      }
    }
    return codes;
  }

  /** HUD's answer for the limits of a year it has not published. */
  static final class YearNotPublishedException extends IOException {
    YearNotPublishedException(String url) {
      super("HTTP 400 Invalid year from " + url);
    }
  }

  private static boolean isInvalidYear(HttpURLConnection conn) throws IOException {
    InputStream error = conn.getErrorStream();
    return error != null && readBody(error).contains("Invalid year");
  }

  /** Performs an authenticated GET, retrying 429/5xx; returns the body, or null on 404. */
  private String get(String url, String auth, HttpSourceConfig.RateLimitConfig rateLimit)
      throws IOException {
    return NetworkOutageWait.call("GET " + url, () -> getOnce(url, auth, rateLimit));
  }

  private String getOnce(String url, String auth, HttpSourceConfig.RateLimitConfig rateLimit)
      throws IOException {
    IOException last = null;
    int rateLimitWaits = 0;
    for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
      CrossProcessRateLimiter.acquire(URI.create(url).getHost(), rateLimit.getMinIntervalMs());
      HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
      conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
      conn.setReadTimeout(READ_TIMEOUT_MS);
      conn.setRequestProperty("User-Agent", "GovData/1.0");
      conn.setRequestProperty("Authorization", auth);
      int status;
      long waitMs;
      try {
        status = conn.getResponseCode();
        if (status == HttpURLConnection.HTTP_NOT_FOUND) {
          return null;
        }
        if (status == HttpURLConnection.HTTP_OK) {
          String body = readBody(conn.getInputStream());
          // HttpURLConnection ends a body the server cut short at the declared length without
          // raising; compare explicitly so a truncated body is retried, not parsed.
          long declared = conn.getContentLengthLong();
          if (declared >= 0 && body.getBytes(StandardCharsets.UTF_8).length != declared) {
            throw new java.net.SocketException("truncated body from " + url);
          }
          return body;
        }
        if (status == HttpURLConnection.HTTP_BAD_REQUEST && isInvalidYear(conn)) {
          throw new YearNotPublishedException(url);
        }
        if (status != 429 && status < 500) {
          throw new IOException("HTTP " + status + " from " + url);
        }
        last = new IOException("HTTP " + status + " from " + url);
        // Read Retry-After before disconnect: when HUD states how long its rate-limit window
        // has left, obey it. Guessing shorter just burns an attempt and returns another 429.
        waitMs = retryAfterMs(conn, rateLimit.getRetryBackoffMs(), attempt);
        if (status == HTTP_TOO_MANY_REQUESTS && conn.getHeaderField("Retry-After") != null
            && rateLimitWaits < MAX_RATE_LIMIT_WAITS) {
          rateLimitWaits++;
          attempt--;
        }
      } catch (java.net.SocketException | java.net.SocketTimeoutException
          | java.net.UnknownHostException e) {
        // "Network is unreachable", a reset or a timeout: the link dropped, not HUD's answer
        // (2026-10-20: AL and AK failed this way and sank the whole 56-batch table).
        last = e;
        LOGGER.warn("income_limits_county: connection failed (attempt {}/{}) for {}: {}", attempt,
            MAX_RETRIES, url, e.toString());
        waitMs = Math.min(rateLimit.getRetryBackoffMs() << (attempt - 1), MAX_BACKOFF_MS);
      } finally {
        conn.disconnect();
      }
      sleepMillis(waitMs);
    }
    throw last != null ? last : new IOException("GET failed: " + url);
  }

  /**
   * How long to wait before the next attempt: the server's positive {@code Retry-After} when
   * present, otherwise exponential backoff.
   *
   * @param attempt 1-based attempt number that just failed
   */
  private static long retryAfterMs(HttpURLConnection conn, long baseBackoffMs, int attempt) {
    String header = conn.getHeaderField("Retry-After");
    if (header != null && !header.trim().isEmpty()) {
      try {
        // Delta-seconds form. The HTTP-date form is legal too but HUD sends seconds; an
        // unparseable value falls through to backoff rather than being treated as zero.
        long seconds = Long.parseLong(header.trim());
        if (seconds > 0) {
          return Math.min(seconds * 1000L, MAX_BACKOFF_MS);
        }
      } catch (NumberFormatException ignored) {
        // fall through to exponential backoff
      }
    }
    return Math.min(baseBackoffMs << (attempt - 1), MAX_BACKOFF_MS);
  }

  private static String readBody(InputStream in) throws IOException {
    StringBuilder sb = new StringBuilder();
    try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
      char[] buf = new char[8192];
      int n;
      while ((n = r.read(buf)) != -1) {
        sb.append(buf, 0, n);
      }
    }
    return sb.toString();
  }

  private static void sleepMillis(long millis) throws IOException {
    if (millis <= 0) {
      return;
    }
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("interrupted during HUD retry backoff", e);
    }
  }

  private static Map<String, Object> mapRow(String fips, JsonNode data) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("state_fips", fips.length() >= 2 ? fips.substring(0, 2) : null);
    row.put("county_fips", fips.length() >= 5 ? fips.substring(0, 5) : null);
    row.put("hud_area_code", fips);
    row.put("county_name", text(data, "county_name"));
    row.put("metro_status", text(data, "metro_status"));
    row.put("metro_name", text(data, "metro_name"));
    row.put("area_name", text(data, "area_name"));
    row.put("median_income", intg(data.path("median_income")));
    row.put("il30_4person", intg(data.path("extremely_low").path("il30_p4")));
    row.put("il50_4person", intg(data.path("very_low").path("il50_p4")));
    row.put("il80_4person", intg(data.path("low").path("il80_p4")));
    return row;
  }

  /** Lazily fetches {@code il/data/{area}} for each area code, one row per area. */
  private final class CountyIlIterator implements Iterator<Map<String, Object>> {
    private final List<String> areaCodes;
    private final String dataBase;
    private final String auth;
    private final String year;
    private final String state;
    private final HttpSourceConfig.RateLimitConfig rateLimit;
    private int pos;
    private Map<String, Object> nextRow;

    CountyIlIterator(List<String> areaCodes, String dataBase, String auth, String year, String state,
        HttpSourceConfig.RateLimitConfig rateLimit) {
      this.rateLimit = rateLimit;
      this.areaCodes = areaCodes;
      this.dataBase = dataBase;
      this.auth = auth;
      this.year = year;
      this.state = state;
      advance();
    }

    private void advance() {
      nextRow = null;
      while (pos < areaCodes.size()) {
        String fips = areaCodes.get(pos++);
        try {
          nextRow = fetchArea(dataBase, fips, year, auth, rateLimit);
          if (nextRow != null) {
            return;
          }
        } catch (IOException e) {
          throw new RuntimeException("income_limits_county[" + year + "," + state
              + "]: il/data fetch failed for " + fips, e);
        }
      }
    }

    @Override public boolean hasNext() {
      return nextRow != null;
    }

    @Override public Map<String, Object> next() {
      if (nextRow == null) {
        throw new NoSuchElementException();
      }
      Map<String, Object> row = nextRow;
      advance();
      return row;
    }
  }

  private static String text(JsonNode rec, String field) {
    JsonNode v = rec.path(field);
    return v.isMissingNode() || v.isNull() || v.asText().isEmpty() ? null : v.asText();
  }

  private static Integer intg(JsonNode v) {
    if (v.isMissingNode() || v.isNull()) {
      return null;
    }
    if (v.isNumber()) {
      return v.asInt();
    }
    String s = v.asText().trim();
    if (s.isEmpty()) {
      return null;
    }
    try {
      return (int) Double.parseDouble(s);
    // fallback-guard: allow nullable-integer coercion helper identical in shape to the other housing transformers' safe parsers
    } catch (NumberFormatException e) {
      return null;
    }
  }
}
