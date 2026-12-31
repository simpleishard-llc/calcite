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

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Comment;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.select.NodeTraversor;
import org.jsoup.select.NodeVisitor;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Builds the FOMC meeting calendar from federalreserve.gov. The configured source URL is the
 * FOMC calendars page, which lists the recent and upcoming years; earlier years are one
 * "historical materials" page each, listed by the historical-materials index page next to it.
 * A year the calendar page lists is taken from the calendar page; every other indexed year is
 * taken from its historical page.
 *
 * <p>The run fails when a page yields no meetings, a heading or date cell cannot be read, a
 * meeting is listed twice, or the combined years leave a gap.
 */
public class FomcMeetingsTransformer implements StreamingResponseTransformer {

  private static final int TIMEOUT_MS = 120_000;
  /** Pause between page requests; one run reads close to a hundred pages. */
  private static final long REQUEST_SPACING_MS = 500;

  private static final String HISTORICAL_INDEX = "fomc_historical_year.htm";

  private static final Pattern HISTORICAL_LINK = Pattern.compile("fomchistorical(\\d{4})\\.htm$");
  /** "March 2 (unscheduled) Meeting - 2020"; the year follows the last dash. */
  private static final Pattern HEADING = Pattern.compile("^(.*\\d.*?)\\s*-\\s*(\\d{4})$");
  private static final Pattern CALENDAR_YEAR = Pattern.compile("^(\\d{4}) FOMC Meetings$");
  private static final Pattern QUALIFIER = Pattern.compile("\\(([^)]*)\\)");
  private static final Pattern DATE_TOKEN = Pattern.compile("[A-Za-z]+|\\d+");
  private static final Pattern RELEASED =
      Pattern.compile("Released ([A-Z][a-z]+) (\\d{1,2}), (\\d{4})");
  private static final Pattern URL_DATE = Pattern.compile("(?<!\\d)((?:19|20)\\d{6})(?!\\d)");
  private static final Pattern SEP_LINK =
      Pattern.compile("(?i)SEPcompilation|SEPkey|fomcprojtabl");
  /**
   * Statement links whose file name carries the wrong date, mapped to the date printed on the
   * statement itself. The 2007 historical page files the June 28, 2007 statement under 20070618.
   */
  private static final Map<String, String> MISDATED_STATEMENT_LINKS =
      Collections.singletonMap("/newsevents/press/monetary/20070618a.htm", "2007-06-28");
  private static final String[] MONTHS = {
      "january", "february", "march", "april", "may", "june", "july", "august", "september",
      "october", "november", "december"
  };

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        "fomc_meetings is a StreamingResponseTransformer; call fetchAndTransform");
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String calendarUrl = context.getUrl();
    SortedMap<Integer, List<Map<String, Object>>> byYear =
        parseCalendarPage(get(calendarUrl));

    String indexUrl = URI.create(calendarUrl).resolve(HISTORICAL_INDEX).toString();
    SortedMap<Integer, String> historical = historicalPages(get(indexUrl));
    for (Map.Entry<Integer, String> page : historical.entrySet()) {
      if (!byYear.containsKey(page.getKey())) {
        pause();
        byYear.put(page.getKey(),
            parseHistoricalPage(get(page.getValue()), page.getKey()));
      }
    }
    return combine(byYear).iterator();
  }

  /** Flattens the per-year lists, refusing a year gap or a meeting listed twice. */
  static List<Map<String, Object>> combine(
      SortedMap<Integer, List<Map<String, Object>>> byYear) {
    int expected = byYear.firstKey();
    Map<String, Map<String, Object>> byKey = new LinkedHashMap<String, Map<String, Object>>();
    for (Map.Entry<Integer, List<Map<String, Object>>> e : byYear.entrySet()) {
      if (e.getKey() != expected) {
        throw new IllegalStateException("fomc_meetings: no page lists year " + expected);
      }
      expected++;
      List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(e.getValue());
      Collections.sort(rows, new Comparator<Map<String, Object>>() {
        @Override public int compare(Map<String, Object> a, Map<String, Object> b) {
          return ((String) a.get("meeting_start_date"))
              .compareTo((String) b.get("meeting_start_date"));
        }
      });
      for (Map<String, Object> row : rows) {
        String key = row.get("meeting_start_date") + " " + row.get("meeting_type");
        if (byKey.put(key, row) != null) {
          throw new IllegalStateException("fomc_meetings: listed twice: " + key);
        }
      }
    }
    return new ArrayList<Map<String, Object>>(byKey.values());
  }

  static SortedMap<Integer, String> historicalPages(Document doc) {
    SortedMap<Integer, String> pages = new TreeMap<Integer, String>();
    for (Element a : doc.select("a[href]")) {
      String href = a.absUrl("href");
      Matcher m = HISTORICAL_LINK.matcher(href);
      if (m.find()) {
        pages.put(Integer.valueOf(m.group(1)), href);
      }
    }
    if (pages.isEmpty()) {
      throw new IllegalStateException("fomc_meetings: no historical year links in " + doc.location());
    }
    return pages;
  }

  static List<Map<String, Object>> parseHistoricalPage(Document doc, int year) {
    String url = doc.location();
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (Element h : doc.select("h5")) {
      String heading = normalize(h.text());
      Matcher m = HEADING.matcher(heading);
      if (!m.matches() || Integer.parseInt(m.group(2)) != year) {
        throw new IllegalStateException("fomc_meetings: unreadable heading '" + heading
            + "' in " + url);
      }
      Element panel = h.closest("div.panel");
      if (panel == null || panel.select("h5").size() != 1) {
        throw new IllegalStateException("fomc_meetings: no single panel for '" + heading
            + "' in " + url);
      }
      String label = m.group(1);
      LocalDate[] dates = parseDates(year, label);
      Element statement = null;
      boolean sep = false;
      boolean pressConference = false;
      for (Element a : panel.select("a[href]")) {
        String text = normalize(a.text());
        if (statement == null && "Statement".equals(text)) {
          statement = a;
        }
        sep |= SEP_LINK.matcher(a.attr("href")).find();
        pressConference |= text.startsWith("Press Conference");
      }
      String minutesReleased = null;
      for (Element p : panel.select("p")) {
        String text = normalize(p.text());
        if (text.startsWith("Minutes")) {
          Matcher released = RELEASED.matcher(text);
          if (released.find()) {
            minutesReleased = releaseDate(released);
            break;
          }
        }
      }
      rows.add(
          row(year, dates, meetingType(label, url), heading, sep, statement,
              minutesReleased, pressConference, url));
    }
    if (rows.isEmpty()) {
      throw new IllegalStateException("fomc_meetings: no meetings in " + url);
    }
    return rows;
  }

  static SortedMap<Integer, List<Map<String, Object>>> parseCalendarPage(Document doc) {
    String url = doc.location();
    SortedMap<Integer, List<Map<String, Object>>> byYear =
        new TreeMap<Integer, List<Map<String, Object>>>();
    for (Element panel : doc.select("div.panel:has(> div.panel-heading h4)")) {
      Matcher y = CALENDAR_YEAR.matcher(
          normalize(panel.selectFirst("div.panel-heading h4").text()));
      if (!y.matches()) {
        continue;
      }
      int year = Integer.parseInt(y.group(1));
      List<Element> meetings = panel.select("div.fomc-meeting");
      // A year whose projection meetings are not marked yet carries neither an asterisk nor a
      // projections link on any row.
      boolean sepMarked = false;
      for (Element meeting : meetings) {
        sepMarked |= hasSepMark(meeting);
      }
      List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
      for (Element meeting : meetings) {
        String month = cell(meeting, "div.fomc-meeting__month", url);
        String date = cell(meeting, "div.fomc-meeting__date", url);
        String label = month + " " + date.replace("*", "").trim();
        Element statement = null;
        boolean pressConference = false;
        for (Element column : meeting.children()) {
          Element strong = column.selectFirst("> strong");
          if (strong != null && normalize(strong.text()).startsWith("Statement:")) {
            statement = column.selectFirst("a[href$=.htm]:matchesOwn(^HTML$)");
          }
        }
        for (Element a : meeting.select("a[href]")) {
          pressConference |= normalize(a.text()).startsWith("Press Conference");
        }
        String minutesReleased = null;
        Element minutes = meeting.selectFirst("div.fomc-meeting__minutes");
        if (minutes != null) {
          Matcher released = RELEASED.matcher(normalize(minutes.text()));
          if (released.find()) {
            minutesReleased = releaseDate(released);
          }
        }
        String type = meetingType(label, url);
        rows.add(
            row(year, parseDates(year, label), type,
                label + " - " + year,
                sepMarked ? Boolean.valueOf(hasSepMark(meeting)) : null,
                statement, minutesReleased, pressConference, url));
      }
      if (rows.isEmpty()) {
        throw new IllegalStateException("fomc_meetings: no meetings for " + year + " in " + url);
      }
      if (byYear.put(year, rows) != null) {
        throw new IllegalStateException("fomc_meetings: year " + year + " twice in " + url);
      }
    }
    if (byYear.isEmpty()) {
      throw new IllegalStateException("fomc_meetings: no year panels in " + url);
    }
    return byYear;
  }

  private static boolean hasSepMark(Element meeting) {
    Element date = meeting.selectFirst("div.fomc-meeting__date");
    if (date != null && date.text().contains("*")) {
      return true;
    }
    for (Element a : meeting.select("a[href]")) {
      if (SEP_LINK.matcher(a.attr("href")).find()) {
        return true;
      }
    }
    return false;
  }

  private static String cell(Element meeting, String selector, String url) {
    Element e = meeting.selectFirst(selector);
    if (e == null || normalize(e.text()).isEmpty()) {
      throw new IllegalStateException("fomc_meetings: meeting row without " + selector + " in "
          + url);
    }
    return normalize(e.text());
  }

  /**
   * "cancelled", "unscheduled" and "notation vote" come from the parenthesised qualifier;
   * otherwise a "Conference Call(s)" label is a conference call and anything else a meeting.
   */
  static String meetingType(String label, String url) {
    Matcher q = QUALIFIER.matcher(label);
    if (q.find()) {
      String qualifier = q.group(1).trim().toLowerCase(Locale.ROOT);
      if ("cancelled".equals(qualifier) || "unscheduled".equals(qualifier)) {
        return qualifier;
      }
      if ("notation vote".equals(qualifier)) {
        return "notation_vote";
      }
      throw new IllegalStateException("fomc_meetings: unknown qualifier in '" + label + "' in "
          + url);
    }
    return label.contains("Conference Call") ? "conference_call" : "meeting";
  }

  /**
   * First and last day named by a label such as "March 17-18", "Jan/Feb 31-1",
   * "November 29 - December 1" or "October 21, 22, 23, and 30 Conference Calls".
   */
  static LocalDate[] parseDates(int year, String label) {
    String text = QUALIFIER.matcher(label).replaceAll(" ")
        .replace("Conference Calls", " ").replace("Conference Call", " ")
        .replace("Meeting", " ");
    boolean slash = text.contains("/");
    List<Integer> months = new ArrayList<Integer>();
    // {month, day} pairs, the month being the last one named before the day
    List<int[]> days = new ArrayList<int[]>();
    Matcher m = DATE_TOKEN.matcher(text);
    while (m.find()) {
      String token = m.group();
      if (Character.isDigit(token.charAt(0))) {
        if (months.isEmpty()) {
          throw new IllegalStateException("fomc_meetings: day before month in '" + label + "'");
        }
        days.add(new int[] {months.get(months.size() - 1), Integer.parseInt(token)});
      } else if (!"and".equals(token)) {
        months.add(month(token, label));
      }
    }
    if (days.isEmpty()) {
      throw new IllegalStateException("fomc_meetings: no day in '" + label + "'");
    }
    if (slash) {
      if (months.size() != 2 || days.size() != 2) {
        throw new IllegalStateException("fomc_meetings: unreadable date '" + label + "'");
      }
      days.get(0)[0] = months.get(0);
    }
    int[] first = days.get(0);
    int[] last = days.get(days.size() - 1);
    LocalDate start = LocalDate.of(year, first[0], first[1]);
    LocalDate end = LocalDate.of(year, last[0], last[1]);
    if (end.isBefore(start)) {
      throw new IllegalStateException("fomc_meetings: '" + label + "' " + year
          + " ends before it starts");
    }
    return new LocalDate[] {start, end};
  }

  private static int month(String name, String label) {
    String lower = name.toLowerCase(Locale.ROOT);
    if (lower.length() >= 3) {
      for (int i = 0; i < MONTHS.length; i++) {
        if (MONTHS[i].startsWith(lower)) {
          return i + 1;
        }
      }
    }
    throw new IllegalStateException("fomc_meetings: unknown month '" + name + "' in '" + label
        + "'");
  }

  private static String releaseDate(Matcher released) {
    return LocalDate.of(Integer.parseInt(released.group(3)),
            month(released.group(1), released.group()), Integer.parseInt(released.group(2)))
        .format(DateTimeFormatter.ISO_LOCAL_DATE);
  }

  private static LocalDate statementDate(String url) {
    String corrected = MISDATED_STATEMENT_LINKS.get(URI.create(url).getPath());
    if (corrected != null) {
      return LocalDate.parse(corrected);
    }
    Matcher d = URL_DATE.matcher(url);
    if (!d.find()) {
      throw new IllegalStateException("fomc_meetings: no date in statement link " + url);
    }
    return LocalDate.parse(d.group(1), DateTimeFormatter.BASIC_ISO_DATE);
  }

  private static Map<String, Object> row(int year, LocalDate[] dates, String type, String label,
      Boolean sep, Element statement, String minutesReleased, boolean pressConference,
      String sourceUrl) {
    String statementUrl = null;
    String statementDate = null;
    if (statement != null) {
      statementUrl = statement.absUrl("href");
      LocalDate released = statementDate(statementUrl);
      if (released.isBefore(dates[0])) {
        throw new IllegalStateException("fomc_meetings: statement " + statementUrl
            + " is dated before its meeting of " + dates[0]);
      }
      statementDate = released.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("year", year);
    row.put("meeting_start_date", dates[0].format(DateTimeFormatter.ISO_LOCAL_DATE));
    row.put("meeting_end_date", dates[1].format(DateTimeFormatter.ISO_LOCAL_DATE));
    row.put("meeting_type", type);
    row.put("meeting_label", label);
    row.put("has_sep", sep);
    row.put("statement_date", statementDate);
    row.put("statement_url", statementUrl);
    row.put("minutes_release_date", minutesReleased);
    row.put("has_press_conference", pressConference);
    row.put("source_url", sourceUrl);
    return row;
  }

  static Document withoutComments(Document doc) {
    final List<Node> comments = new ArrayList<Node>();
    NodeTraversor.traverse(new NodeVisitor() {
      @Override public void head(Node node, int depth) {
        if (node instanceof Comment) {
          comments.add(node);
        }
      }

      @Override public void tail(Node node, int depth) {
      }
    }, doc);
    for (Node comment : comments) {
      comment.remove();
    }
    return doc;
  }

  private static String normalize(String text) {
    return text.replace(' ', ' ').replaceAll("\\s+", " ").trim();
  }

  private static void pause() throws IOException {
    try {
      Thread.sleep(REQUEST_SPACING_MS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("fomc_meetings: interrupted between page requests", e);
    }
  }

  /** Parses the page straight off the connection, with commented-out markup removed. */
  private static Document get(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    try {
      conn.setConnectTimeout(TIMEOUT_MS);
      conn.setReadTimeout(TIMEOUT_MS);
      conn.setRequestProperty("User-Agent", "GovData/1.0");
      NetworkOutageWait.connect(conn);
      int status = conn.getResponseCode();
      if (status != HttpURLConnection.HTTP_OK) {
        throw new IOException("HTTP " + status + " from " + url);
      }
      try (InputStream in = conn.getInputStream()) {
        return withoutComments(Jsoup.parse(in, StandardCharsets.UTF_8.name(), url));
      }
    } finally {
      conn.disconnect();
    }
  }
}
