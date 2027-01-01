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
package org.apache.calcite.adapter.govdata.transport;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads the FAA ATCSCC Advisories Database (fly.faa.gov/adv/adv_list), which lists every
 * advisory sent on one calendar day: ground stops, ground delay programs, airspace flow
 * programs, reroutes, airport delay/closure and equipment-outage notices. The database answers
 * one date per request, so a {@code year} batch is one list page per day up to today.
 *
 * <p>The server intermittently answers a date that has advisories with HTTP 200 and the same
 * {@code NO ADVISORIES MATCH YOUR SELECTION} page it sends for a date without any, so that page
 * is never taken as the answer for a day: the request is repeated, and a day that has ended and
 * still has no rows fails the year, because the year replaces its partition and a day left out
 * would be deleted. A page with rows for a day before yesterday is final and is kept in the raw
 * cache, so a later run requests only the days still missing. A force-reprocess reads those
 * entries when the table is listed in {@code GOVDATA_REPARSE_CACHE_TABLES}.
 *
 * <p>{@link #UNSERVED_DAYS} names the days the database does not serve at all. They are requested
 * like any other, so their rows are taken if FAA restores them, but they do not hold back the year.
 *
 * <p>The current day is still open: it is not cached, and it contributes no rows if the database
 * lists none for it yet. While it is the only day of its year, as on January 1, the year then has
 * no rows and is asked for again on the next run.
 */
public class FaaAtcscAdvisoriesProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(FaaAtcscAdvisoriesProvider.class);

  private static final DateTimeFormatter ROW_DATE =
      DateTimeFormatter.ofPattern("MM/dd/yy", Locale.US);
  private static final DateTimeFormatter ROW_TIME =
      DateTimeFormatter.ofPattern("MM/dd/yy HH:mm", Locale.US);
  private static final String NO_ADVISORIES = "NO ADVISORIES MATCH";
  private static final String DATE_PARAMETER = "date={year}-01-01";

  /** Requests made for one day before it is reported as unconfirmed. */
  static final int MAX_ATTEMPTS = 30;
  /** Unconfirmed days after which the source is not answering and the year is abandoned. */
  static final int MAX_UNCONFIRMED_DAYS = 10;

  /**
   * Days with neither list rows nor advisory detail pages on fly.faa.gov while the days on both
   * sides answer every request (verified 2026-12-03).
   */
  static final Set<LocalDate> UNSERVED_DAYS =
      Collections.unmodifiableSet(
          new HashSet<LocalDate>(
              Arrays.asList(LocalDate.of(2025, 8, 24), LocalDate.of(2025, 8, 25))));

  /** One request for a list page. Returns null when the server asks for a later retry. */
  interface PageFetcher {
    String fetch(String url) throws IOException;
  }

  private final PageFetcher fetcher;
  private final LocalDate today;
  private final long pauseMs;

  public FaaAtcscAdvisoriesProvider() {
    this(FaaAtcscAdvisoriesProvider::download, LocalDate.now(ZoneOffset.UTC), -1L);
  }

  /** Visible for testing. A negative pause means the source's declared request rate. */
  FaaAtcscAdvisoriesProvider(PageFetcher fetcher, LocalDate today, long pauseMs) {
    this.fetcher = fetcher;
    this.today = today;
    this.pauseMs = pauseMs;
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String year = variables.get("year");
    if (year == null) {
      throw new IllegalStateException("faa_atcscc_advisories: no 'year' dimension in request");
    }
    int wanted = Integer.parseInt(year);
    HttpSourceConfig source = config.getSource();
    String template = source.getUrl();
    if (!template.contains(DATE_PARAMETER)) {
      throw new IllegalStateException(
          "faa_atcscc_advisories: url lacks " + DATE_PARAMETER + ": " + template);
    }
    long pause = pauseMs >= 0 ? pauseMs : source.getRateLimit().getMinIntervalMs();

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    List<LocalDate> unconfirmed = new ArrayList<LocalDate>();
    for (LocalDate day = LocalDate.of(wanted, 1, 1);
        day.getYear() == wanted && !day.isAfter(today)
            && unconfirmed.size() < MAX_UNCONFIRMED_DAYS;
        day = day.plusDays(1)) {
      List<Map<String, Object>> dayRows =
          readDay(template.replace(DATE_PARAMETER, "date=" + day), day, rawCache, pause);
      rows.addAll(dayRows);
      if (!dayRows.isEmpty()) {
        continue;
      }
      if (UNSERVED_DAYS.contains(day)) {
        LOGGER.info("faa_atcscc_advisories: FAA serves no advisories for {}", day);
      } else if (day.isBefore(today)) {
        unconfirmed.add(day);
        LOGGER.warn("faa_atcscc_advisories: no rows for {} in {} requests", day,
            Integer.valueOf(MAX_ATTEMPTS));
      } else {
        LOGGER.info("faa_atcscc_advisories: no advisories listed yet for the open day {}", day);
      }
    }
    if (!unconfirmed.isEmpty()) {
      throw new IOException("faa_atcscc_advisories: year " + wanted + " not committed; no rows "
          + "obtained for " + unconfirmed
          + (unconfirmed.size() >= MAX_UNCONFIRMED_DAYS ? " (stopped there)" : "")
          + "; days already obtained are in the raw cache");
    }
    if (rows.isEmpty() && wanted != today.getYear()) {
      throw new IOException("faa_atcscc_advisories: no advisories for " + wanted);
    }
    return rows.iterator();
  }

  /** Returns the day's rows; empty when no request produced any. */
  private List<Map<String, Object>> readDay(final String url, final LocalDate day,
      RawCache rawCache, final long pause) throws IOException {
    if (!day.isBefore(today.minusDays(1))) {
      String page = request(url, day, pause);
      return page == null ? new ArrayList<Map<String, Object>>() : parse(page, day);
    }
    try (InputStream in = rawCache.openStream(url, () -> {
      String page = request(url, day, pause);
      if (page == null) {
        throw new UnconfirmedDayException(day);
      }
      return new ByteArrayInputStream(page.getBytes(StandardCharsets.UTF_8));
    })) {
      return parse(new String(readAll(in), StandardCharsets.UTF_8), day);
    } catch (UnconfirmedDayException e) {
      LOGGER.debug(e.getMessage());
      return new ArrayList<Map<String, Object>>();
    }
  }

  /** Requests the day's page until one lists advisories; null when none did. */
  private String request(String url, LocalDate day, long pause) throws IOException {
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      sleep(pause);
      String page;
      try {
        page = fetcher.fetch(url);
      } catch (SocketTimeoutException e) {
        LOGGER.warn("faa_atcscc_advisories: request {} for {} timed out: {}",
            Integer.valueOf(attempt), day, e.getMessage());
        continue;
      }
      if (page != null && !parse(page, day).isEmpty()) {
        return page;
      }
    }
    return null;
  }

  /**
   * Parses one list page. An empty result means the page said no advisories match; a page with
   * neither rows nor that statement is not a list page and is an error.
   */
  static List<Map<String, Object>> parse(String html, LocalDate day) {
    Document doc = Jsoup.parse(html);
    if (doc.title().contains("Error")) {
      throw new IllegalStateException("faa_atcscc_advisories: error page for " + day);
    }
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    for (Element tr : doc.select("tr")) {
      if (tr.select("a[href*=adv_otherdis]").isEmpty() || tr.children().size() != 5) {
        continue;
      }
      String number = tr.child(0).text().trim();
      String facility = tr.child(1).text().trim();
      LocalDate advDate = LocalDate.parse(tr.child(2).text().trim(), ROW_DATE);
      String subject = tr.child(3).text().replace('\u00a0', ' ').trim();
      LocalDateTime sent = LocalDateTime.parse(tr.child(4).text().trim(), ROW_TIME);
      // The list for a day holds the advisories SENT that day; an advisory numbered on the
      // previous day can be sent just after midnight, so advisory_date may precede the list day.
      if (!sent.toLocalDate().equals(day)) {
        throw new IllegalStateException("faa_atcscc_advisories: row sent " + sent
            + " on list for " + day);
      }
      String upper = subject.toUpperCase(Locale.US);
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("advisory_date", advDate.toString());
      row.put("advisory_number", number);
      row.put("facility", facility);
      row.put("subject", subject);
      row.put("advisory_type", classify(upper));
      row.put("is_cancellation",
          Boolean.valueOf(upper.contains("CNX") || upper.contains("CANCEL")));
      row.put("is_proposed", Boolean.valueOf(upper.contains("PROPOSED")));
      row.put("sent_time_utc", sent.toString());
      row.put("type", "faa_atcscc_advisories");
      out.add(row);
    }
    if (out.isEmpty() && !html.contains(NO_ADVISORIES)) {
      throw new IllegalStateException(
          "faa_atcscc_advisories: page for " + day + " is not an advisory list");
    }
    return out;
  }

  static String classify(String upper) {
    if (upper.contains("GROUND STOP") || upper.matches(".*\\bGS\\b.*")) {
      return "GROUND_STOP";
    }
    if (upper.contains("GROUND DELAY") || upper.matches(".*\\bGDP\\b.*")) {
      return "GROUND_DELAY_PROGRAM";
    }
    if (upper.contains("OUTAGE") || upper.contains("OUT OF SERVICE")
        || upper.contains("EQUIPMENT") || upper.contains("TELECOM")) {
      return "OUTAGE";
    }
    if (upper.contains("AIRSPACE FLOW") || upper.startsWith("AFP") || upper.contains("CTOP")) {
      return "FLOW_PROGRAM";
    }
    if (upper.contains("ROUTE") || upper.contains("FCA") || upper.contains("FEA")
        || upper.contains("SWAP") || upper.contains("PLAYBOOK") || upper.contains("NRP")) {
      return "ROUTE_OR_FLOW_AREA";
    }
    if (upper.contains("DELAY") || upper.contains("CLOSED") || upper.contains("CLSD")) {
      return "AIRPORT_DELAY_OR_CLOSURE";
    }
    return "OTHER";
  }

  private static String download(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status == 429 || status == 503) {
      LOGGER.warn("faa_atcscc_advisories: HTTP {} from {}", Integer.valueOf(status), url);
      return null;
    }
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    try (InputStream is = conn.getInputStream()) {
      return new String(readAll(is), StandardCharsets.UTF_8);
    }
  }

  private static byte[] readAll(InputStream in) throws IOException {
    byte[] buf = new byte[8192];
    ByteArrayOutputStream bos = new ByteArrayOutputStream();
    int n;
    while ((n = in.read(buf)) != -1) {
      bos.write(buf, 0, n);
    }
    return bos.toByteArray();
  }

  private static void sleep(long ms) throws InterruptedIOException {
    try {
      Thread.sleep(ms);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new InterruptedIOException("faa_atcscc_advisories: interrupted");
    }
  }

  /** A day for which no request produced rows; thrown so that nothing is cached for it. */
  private static final class UnconfirmedDayException extends IOException {
    private static final long serialVersionUID = 1L;

    UnconfirmedDayException(LocalDate day) {
      super("faa_atcscc_advisories: day " + day + " unconfirmed");
    }
  }
}
