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

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.VariableResolver;
import org.apache.calcite.adapter.govdata.GovDataException;

import com.fasterxml.jackson.databind.JsonNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URLEncoder;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Collections;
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
 * <p>One month per call, and the call returns the whole month, because the month's partition is
 * replaced. A day already published costs a request or a few instead of one per 250 comments: its
 * comments are listed newest-modified first until the listing reaches what is published, and the
 * published rows with those changes applied are kept if there are then as many as the API counts
 * for the day. A different count (a comment was removed, or the listing moved while it was read)
 * lists the day again in full.
 *
 * <p>In full, a day is listed 250 per request, sorted by {@code lastModifiedDate}. The API serves
 * at most 40 pages (10,000 comments) per query, and a busy day exceeds that (26,905 comments were
 * posted on 2025-06-10), so when a day has another page after page 40 the query restarts from the
 * last {@code lastModifiedDate} read (the API takes it in Eastern time) and comments already read
 * are skipped by {@code objectId}, the only unique id: agencies occasionally give two comments the
 * same comment id.
 *
 * <p>The list endpoint carries no document id, submitter or organization; those are only on the
 * one-request-per-comment endpoint, which is out of scope. The docket is the comment id without its
 * final sequence number.
 *
 * <p>Failures are not swallowed: an HTTP error that outlasts the retries, or a response without a
 * {@code data} array, fails the month.
 */
public class RegulationsCommentHeadersProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(RegulationsCommentHeadersProvider.class);
  static final String TABLE = "regulations_comment_headers";
  static final ZoneId EASTERN = ZoneId.of("America/New_York");
  private static final DateTimeFormatter API_TIME =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(EASTERN);

  /** Comments per page; 250 is the API maximum. */
  static final int PAGE_SIZE = 250;

  /** Pages per query the API serves; the 41st is rejected with HTTP 400. */
  static final int MAX_PAGES = 40;

  /** The published comments of one month. */
  interface PublishedDays extends AutoCloseable {
    /** The comments posted on {@code day} (Eastern time), by object id. */
    Map<String, Map<String, Object>> of(LocalDate day) throws IOException;

    @Override void close();
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    HttpSourceConfig source = config.getSource();
    YearMonth month =
        YearMonth.of(Integer.parseInt(required(variables, "year")),
        Integer.parseInt(required(variables, "month")));
    int dayLimit = 0;
    String limit = source.getParameters() == null ? null
        : source.getParameters().get("dq_day_limit");
    if (limit != null && "true".equalsIgnoreCase(System.getProperty("GOVDATA_DQ",
        System.getenv("GOVDATA_DQ")))) {
      dayLimit = Integer.parseInt(limit.trim());
    }
    RegulationsGovClient client =
        new RegulationsGovClient(config, variables, "RegulationsCommentHeadersProvider");
    LocalDate today = LocalDate.now(EASTERN);
    if (month.atDay(1).isAfter(today)) {
      return Collections.<Map<String, Object>>emptyList().iterator();
    }
    return new RowIterator(VariableResolver.substitute(source.getUrl(), variables), month, today,
        client, PublishedMonth.open(PublishedTables.of(config), month), dayLimit);
  }

  /** The row of one {@code /comments} list item; for tests. */
  static Map<String, Object> rowOf(JsonNode item) {
    String id = item.path("id").asText(null);
    JsonNode a = item.path("attributes");
    if (id == null || a.isMissingNode()) {
      throw new GovDataException("Regulations.gov comment without id or attributes: " + item);
    }
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("comment_id", id);
    row.put("docket_id", RegulationsGovClient.docketOf(id));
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

  /** A value every comment must have for a day to be compared with what is published. */
  private static String key(Map<String, Object> row, String column) {
    Object v = row.get(column);
    if (v == null) {
      throw new GovDataException("Regulations.gov comment " + row.get("comment_id") + " has no "
          + column);
    }
    return v.toString();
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

  /** The published month, copied once so that each day is a local read. */
  static final class PublishedMonth implements PublishedDays {
    private final Connection conn;

    private PublishedMonth(Connection conn) {
      this.conn = conn;
    }

    static PublishedDays open(PublishedTables tables, YearMonth month) throws IOException {
      if (!tables.exists(TABLE)) {
        return new PublishedMonth(null);
      }
      Connection conn = null;
      try {
        conn = tables.open();
        try (Statement stmt = conn.createStatement()) {
          stmt.execute("CREATE TEMP TABLE published AS SELECT comment_id, docket_id, agency_id, "
              + "object_id, document_type, withdrawn, posted_date, last_modified_date, title FROM "
              + tables.scan(TABLE) + " WHERE year = " + month.getYear() + " AND month = "
              + month.getMonthValue());
        }
        return new PublishedMonth(conn);
      } catch (SQLException e) {
        close(conn);
        throw new IOException("Cannot read the published comment headers of " + month, e);
      }
    }

    @Override public Map<String, Map<String, Object>> of(LocalDate day) throws IOException {
      Map<String, Map<String, Object>> rows = new LinkedHashMap<String, Map<String, Object>>();
      if (conn == null) {
        return rows;
      }
      try (PreparedStatement stmt =
          conn.prepareStatement("SELECT * FROM published WHERE posted_date >= ? "
              + "AND posted_date < ?")) {
        PublishedTables.bind(stmt, day.atStartOfDay(EASTERN).toInstant().toString(),
            day.plusDays(1).atStartOfDay(EASTERN).toInstant().toString());
        try (ResultSet rs = stmt.executeQuery()) {
          while (rs.next()) {
            Map<String, Object> row = PublishedTables.row(rs);
            rows.put(key(row, "object_id"), row);
          }
        }
      } catch (SQLException e) {
        throw new IOException("Cannot read the published comment headers of " + day, e);
      }
      return rows;
    }

    @Override public void close() {
      close(conn);
    }

    private static void close(Connection conn) {
      if (conn != null) {
        try {
          conn.close();
        } catch (SQLException e) {
          LOGGER.warn("Closing the published comment headers failed: {}", e.getMessage());
        }
      }
    }
  }

  /** Walks the days of the month and the pages of each day, reading lazily. */
  static final class RowIterator implements Iterator<Map<String, Object>>, AutoCloseable {
    private final String baseUrl;
    private final RegulationsGovReader client;
    private final PublishedDays published;
    private final Deque<Map<String, Object>> pending = new ArrayDeque<Map<String, Object>>();
    private final Set<String> seen = new HashSet<String>();
    private final YearMonth month;
    private final LocalDate last;
    private final int dayLimit;
    private LocalDate day;
    private int daysRead;
    private int daysKept;
    private String cursor;
    private int page;
    private boolean dayDone = true;
    private boolean finished;
    private int newInQuery;

    RowIterator(String baseUrl, YearMonth month, LocalDate today,
        RegulationsGovReader client, PublishedDays published, int dayLimit) {
      this.baseUrl = baseUrl;
      this.client = client;
      this.published = published;
      this.dayLimit = dayLimit;
      this.month = month;
      LocalDate end = month.atEndOfMonth();
      this.last = end.isAfter(today) ? today : end;
      this.day = month.atDay(1).minusDays(1);
    }

    @Override public boolean hasNext() {
      try {
        while (pending.isEmpty()) {
          if (finished || !advance()) {
            if (!finished) {
              finished = true;
              LOGGER.info("Regulations.gov comment headers {}: {} days, {} kept from the published "
                  + "month with their changes, {} listed in full", month, daysRead, daysKept,
                  daysRead - daysKept);
              close();
            }
            return false;
          }
        }
        return true;
      } catch (IOException e) {
        close();
        throw new GovDataException("Regulations.gov comment list failed at " + day, e);
      }
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      return pending.poll();
    }

    @Override public void close() {
      published.close();
    }

    private boolean advance() throws IOException {
      if (dayDone) {
        day = day.plusDays(1);
        if (day.isAfter(last) || (dayLimit > 0 && daysRead >= dayLimit)) {
          return false;
        }
        daysRead++;
        if (keepPublished()) {
          daysKept++;
          return true;
        }
        seen.clear();
        cursor = null;
        page = 0;
        newInQuery = 0;
        dayDone = false;
      }
      page++;
      StringBuilder url = dayUrl();
      if (cursor != null) {
        url.append("&filter%5BlastModifiedDate%5D%5Bge%5D=").append(enc(cursor));
      }
      url.append("&sort=lastModifiedDate");
      JsonNode root = page(url, page);
      JsonNode data = RegulationsGovClient.data(root, url.toString());
      String lastModified = null;
      for (JsonNode item : data) {
        Map<String, Object> row = rowOf(item);
        lastModified = key(row, "last_modified_date");
        if (seen.add(key(row, "object_id"))) {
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

    /**
     * Brings the day's published comments up to date and queues them. False, with nothing queued,
     * when none are published or the result does not add up to the API's count.
     */
    private boolean keepPublished() throws IOException {
      Map<String, Map<String, Object>> rows = published.of(day);
      if (rows.isEmpty()) {
        return false;
      }
      String newest = "";
      for (Map<String, Object> row : rows.values()) {
        String modified = key(row, "last_modified_date");
        if (modified.compareTo(newest) > 0) {
          newest = modified;
        }
      }
      for (int p = 1; p <= MAX_PAGES; p++) {
        StringBuilder url = dayUrl().append("&sort=-lastModifiedDate");
        JsonNode root = page(url, p);
        JsonNode data = RegulationsGovClient.data(root, url.toString());
        boolean reached = data.size() < PAGE_SIZE;
        for (JsonNode item : data) {
          Map<String, Object> row = rowOf(item);
          rows.put(key(row, "object_id"), row);
          reached |= key(row, "last_modified_date").compareTo(newest) < 0;
        }
        if (reached) {
          long total = RegulationsGovClient.total(root, url.toString());
          if (rows.size() != total) {
            LOGGER.info("Regulations.gov comment headers {}: {} published or changed, the API "
                + "counts {}; listing the day in full", day, rows.size(), total);
            return false;
          }
          pending.addAll(rows.values());
          return true;
        }
      }
      return false;
    }

    private StringBuilder dayUrl() {
      return new StringBuilder(baseUrl)
          .append("?filter%5BpostedDate%5D%5Bge%5D=").append(day)
          .append("&filter%5BpostedDate%5D%5Ble%5D=").append(day);
    }

    private JsonNode page(StringBuilder url, int number) throws IOException {
      return client.get(url + "&page%5Bsize%5D=" + PAGE_SIZE + "&page%5Bnumber%5D=" + number,
          false);
    }
  }
}
