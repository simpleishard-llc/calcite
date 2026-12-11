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
package org.apache.calcite.adapter.govdata.fedregister;

import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;
import org.apache.calcite.adapter.file.etl.VariableResolver;
import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.govdata.GovDataException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

/**
 * Comment headers from the Regulations.gov API v4 {@code /comments} list: one row per posted
 * comment, with its id, docket, agency, posted and last-modified times and title.
 *
 * <p>One month per call. For each day of the month the provider lists the comments posted that
 * day, 250 per request, sorted by {@code lastModifiedDate}. The API serves at most 40 pages (10,000
 * comments) per query, and a busy day exceeds that (26,905 comments were posted on 2025-06-10), so
 * when a day has another page after page 40 the query restarts from the last
 * {@code lastModifiedDate} read (the API takes it in Eastern time) and comments already read are
 * skipped by id.
 *
 * <p>The list endpoint carries no document id, submitter or organization; those are only on the
 * one-request-per-comment endpoint, which is out of scope. The docket is the comment id without its
 * final sequence number.
 *
 * <p>Failures are not swallowed: an HTTP error that outlasts the retries, or a response without a
 * {@code data} array, fails the month.
 */
public class RegulationsCommentHeadersProvider implements DataProvider {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final ZoneId EASTERN = ZoneId.of("America/New_York");
  private static final DateTimeFormatter API_TIME =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(EASTERN);

  /** Comments per page; 250 is the API maximum. */
  static final int PAGE_SIZE = 250;

  /** Pages per query the API serves; the 41st is rejected with HTTP 400. */
  static final int MAX_PAGES = 40;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    HttpSourceConfig source = config.getSource();
    int year = Integer.parseInt(required(variables, "year"));
    int month = Integer.parseInt(required(variables, "month"));
    String baseUrl = VariableResolver.substitute(source.getUrl(), variables);
    Map<String, String> headers = new LinkedHashMap<String, String>();
    headers.put("Accept", "application/json");
    if (source.getHeaders() != null) {
      for (Map.Entry<String, String> e : source.getHeaders().entrySet()) {
        String value = VariableResolver.substitute(e.getValue(), variables);
        if (value.contains("${") || value.isEmpty()) {
          throw new GovDataException("RegulationsCommentHeadersProvider: header " + e.getKey()
              + " is unresolved; set API_DATA_GOV");
        }
        headers.put(e.getKey(), value);
      }
    }
    int dayLimit = 0;
    String limit = source.getParameters() == null ? null
        : source.getParameters().get("dq_day_limit");
    if (limit != null && "true".equalsIgnoreCase(System.getProperty("GOVDATA_DQ",
        System.getenv("GOVDATA_DQ")))) {
      dayLimit = Integer.parseInt(limit.trim());
    }
    long intervalMs = RegulationsGovThrottle.intervalMs(source.getParameters(),
        "RegulationsCommentHeadersProvider");
    return new RowIterator(baseUrl, YearMonth.of(year, month), headers, source.getRateLimit(),
        dayLimit, intervalMs);
  }

  /** The row of one {@code /comments} list item; for tests. */
  static Map<String, Object> rowOf(JsonNode item) {
    String id = item.path("id").asText(null);
    JsonNode a = item.path("attributes");
    if (id == null || a.isMissingNode()) {
      throw new GovDataException("Regulations.gov comment without id or attributes: " + item);
    }
    int sequenceStart = id.lastIndexOf('-');
    if (sequenceStart <= 0) {
      throw new GovDataException("Regulations.gov comment id '" + id + "' has no sequence number");
    }
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("comment_id", id);
    row.put("docket_id", id.substring(0, sequenceStart));
    row.put("agency_id", text(a, "agencyId"));
    row.put("object_id", text(a, "objectId"));
    row.put("document_type", text(a, "documentType"));
    row.put("withdrawn", a.path("withdrawn").asBoolean(false));
    row.put("posted_date", text(a, "postedDate"));
    row.put("last_modified_date", text(a, "lastModifiedDate"));
    row.put("title", text(a, "title"));
    return row;
  }

  private static String text(JsonNode node, String field) {
    JsonNode v = node.get(field);
    return v == null || v.isNull() ? null : v.asText();
  }

  private static String required(Map<String, String> variables, String name) {
    String v = variables.get(name);
    if (v == null || v.isEmpty()) {
      throw new GovDataException("RegulationsCommentHeadersProvider: dimension '" + name
          + "' is required but was not supplied");
    }
    return v;
  }

  private static String enc(String s) {
    try {
      return URLEncoder.encode(s, "UTF-8");
    } catch (java.io.UnsupportedEncodingException e) {
      throw new IllegalStateException(e);
    }
  }

  /** Walks the days of the month and the pages of each day, reading lazily. */
  private static final class RowIterator implements Iterator<Map<String, Object>> {
    private final String baseUrl;
    private final Map<String, String> headers;
    private final HttpSourceConfig.RateLimitConfig rateLimit;
    private final Deque<Map<String, Object>> pending = new ArrayDeque<Map<String, Object>>();
    private final Set<String> seen = new HashSet<String>();
    private final LocalDate last;
    private final int dayLimit;
    private final long intervalMs;
    private LocalDate day;
    private int daysRead;
    private String cursor;
    private int page;
    private boolean dayDone = true;
    private int newInQuery;

    RowIterator(String baseUrl, YearMonth month, Map<String, String> headers,
        HttpSourceConfig.RateLimitConfig rateLimit, int dayLimit, long intervalMs) {
      this.intervalMs = intervalMs;
      this.baseUrl = baseUrl;
      this.headers = headers;
      this.rateLimit = rateLimit;
      this.dayLimit = dayLimit;
      LocalDate today = LocalDate.now(EASTERN);
      LocalDate end = month.atEndOfMonth();
      this.last = end.isAfter(today) ? today : end;
      this.day = month.atDay(1).minusDays(1);
    }

    @Override public boolean hasNext() {
      try {
        while (pending.isEmpty()) {
          if (!advance()) {
            return false;
          }
        }
        return true;
      } catch (IOException e) {
        throw new GovDataException("Regulations.gov comment list failed at " + day, e);
      }
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      return pending.poll();
    }

    private boolean advance() throws IOException {
      if (dayDone) {
        day = day.plusDays(1);
        if (day.isAfter(last) || (dayLimit > 0 && daysRead >= dayLimit)) {
          return false;
        }
        daysRead++;
        seen.clear();
        cursor = null;
        page = 0;
        newInQuery = 0;
        dayDone = false;
      }
      page++;
      StringBuilder url = new StringBuilder(baseUrl);
      url.append("?filter%5BpostedDate%5D%5Bge%5D=").append(day);
      url.append("&filter%5BpostedDate%5D%5Ble%5D=").append(day);
      if (cursor != null) {
        url.append("&filter%5BlastModifiedDate%5D%5Bge%5D=").append(enc(cursor));
      }
      url.append("&sort=lastModifiedDate&page%5Bsize%5D=").append(PAGE_SIZE);
      url.append("&page%5Bnumber%5D=").append(page);
      JsonNode root = get(url.toString());
      JsonNode data = root.get("data");
      if (data == null || !data.isArray()) {
        throw new GovDataException("Regulations.gov response has no data array: " + url);
      }
      String lastModified = null;
      for (JsonNode item : data) {
        Map<String, Object> row = rowOf(item);
        lastModified = (String) row.get("last_modified_date");
        if (seen.add((String) row.get("comment_id"))) {
          pending.add(row);
          newInQuery++;
        }
      }
      // The API reports hasNextPage = false on its last servable page (page 40) even when more
      // comments match, so a full page 40 is the signal to restart from the last lastModifiedDate.
      boolean full = data.size() == PAGE_SIZE;
      if (page >= MAX_PAGES && full) {
        if (newInQuery == 0) {
          dayDone = true;
        } else {
          cursor = API_TIME.format(Instant.parse(lastModified));
          page = 0;
          newInQuery = 0;
        }
      } else if (!root.path("meta").path("hasNextPage").asBoolean(false)) {
        dayDone = true;
      }
      return true;
    }

    private JsonNode get(String url) throws IOException {
      RegulationsGovThrottle.await(intervalMs);
      SharedHttpClient.Response conn =
          RetryableHttp.openWithRetry(url, headers, rateLimit, true);
      try (InputStream in = conn.getInputStream()) {
        return MAPPER.readTree(in);
      } finally {
        conn.disconnect();
      }
    }
  }
}
