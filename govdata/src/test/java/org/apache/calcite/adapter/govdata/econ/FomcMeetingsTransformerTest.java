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

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests {@link FomcMeetingsTransformer} on markup shaped like the federalreserve.gov pages. */
@Tag("unit")
public class FomcMeetingsTransformerTest {

  private static final String HISTORICAL_URL =
      "https://www.federalreserve.gov/monetarypolicy/fomchistorical2020.htm";
  private static final String CALENDAR_URL =
      "https://www.federalreserve.gov/monetarypolicy/fomccalendars.htm";

  private static Document page(String html, String url) {
    return FomcMeetingsTransformer.withoutComments(Jsoup.parse(html, url));
  }

  private static String panel(String heading, String body) {
    return "<div class=\"panel panel-default\"><h5 class=\"panel-heading\">" + heading
        + "</h5><div class=\"row\">" + body + "</div></div>";
  }

  @Test public void testHistoricalPage() {
    String html = panel("March 15 (unscheduled) Meeting - 2020",
        "<p><a href=\"/newsevents/pressreleases/monetary20200315a.htm\">Statement</a></p>"
            + "<p><a href=\"/monetarypolicy/fomcpresconf20200315.htm\">Press Conference</a></p>"
            + "<p>Minutes (Released April 8, 2020):<br><a href=\"/m.htm\">HTML</a></p>")
        + panel("June 9-10 Meeting - 2020",
            "<p><a href=\"/monetarypolicy/files/FOMC20200610SEPcompilation.pdf\">SEP</a></p>"
                + "<!-- <a href=\"/x/monetary20200610a.htm\">Statement</a> -->");

    List<Map<String, Object>> rows =
        FomcMeetingsTransformer.parseHistoricalPage(page(html, HISTORICAL_URL), 2020);

    assertEquals(2, rows.size());
    Map<String, Object> march = rows.get(0);
    assertEquals("2020-03-15", march.get("meeting_start_date"));
    assertEquals("2020-03-15", march.get("meeting_end_date"));
    assertEquals("unscheduled", march.get("meeting_type"));
    assertEquals("2020-03-15", march.get("statement_date"));
    assertEquals("https://www.federalreserve.gov/newsevents/pressreleases/monetary20200315a.htm",
        march.get("statement_url"));
    assertEquals("2020-04-08", march.get("minutes_release_date"));
    assertEquals(Boolean.TRUE, march.get("has_press_conference"));
    assertEquals(Boolean.FALSE, march.get("has_sep"));
    Map<String, Object> june = rows.get(1);
    assertEquals("meeting", june.get("meeting_type"));
    assertEquals(Boolean.TRUE, june.get("has_sep"));
    assertNull(june.get("statement_date"));
    assertNull(june.get("minutes_release_date"));
  }

  @Test public void testHistoricalHeadingForAnotherYearFails() {
    String html = panel("June 9-10 Meeting - 2019", "<p></p>");
    assertThrows(IllegalStateException.class,
        () -> FomcMeetingsTransformer.parseHistoricalPage(page(html, HISTORICAL_URL), 2020));
  }

  @Test public void testStatementDates() {
    String misdated = panel("June 27-28 Meeting - 2007",
        "<p><a href=\"/newsevents/press/monetary/20070618a.htm\">Statement</a></p>");
    assertEquals("2007-06-28",
        FomcMeetingsTransformer.parseHistoricalPage(page(misdated, HISTORICAL_URL), 2007)
            .get(0).get("statement_date"));

    String early = panel("June 27-28 Meeting - 2007",
        "<p><a href=\"/newsevents/press/monetary/20070601a.htm\">Statement</a></p>");
    assertThrows(IllegalStateException.class,
        () -> FomcMeetingsTransformer.parseHistoricalPage(page(early, HISTORICAL_URL), 2007));
  }

  private static String meetingRow(String month, String date, String body) {
    return "<div class=\"row fomc-meeting\"><div class=\"fomc-meeting__month\"><strong>" + month
        + "</strong></div><div class=\"fomc-meeting__date\">" + date + "</div>" + body + "</div>";
  }

  private static String yearPanel(int year, String rows) {
    return "<div class=\"panel panel-default\"><div class=\"panel-heading\"><h4><a>" + year
        + " FOMC Meetings</a></h4></div>" + rows + "</div>";
  }

  @Test public void testCalendarPage() {
    String statement = "<div><strong>Statement:</strong><br>"
        + "<a href=\"/monetarypolicy/files/monetary20260318a1.pdf\">PDF</a> | "
        + "<a href=\"/newsevents/pressreleases/monetary20260318a.htm\">HTML</a></div>"
        + "<div class=\"fomc-meeting__minutes\">(Released April 08, 2026)</div>";
    String html = yearPanel(2026,
        meetingRow("March", "17-18*", statement)
            + meetingRow("April", "28-29", "")
            + meetingRow("August", "22 (notation vote)",
                "<div><a href=\"/newsevents/pressreleases/monetary20260822a.htm\">Statement on "
                    + "Longer-Run Goals</a></div>"))
        + yearPanel(2027, meetingRow("Apr/May", "30-1", ""));

    SortedMap<Integer, List<Map<String, Object>>> byYear =
        FomcMeetingsTransformer.parseCalendarPage(page(html, CALENDAR_URL));

    Map<String, Object> march = byYear.get(2026).get(0);
    assertEquals("2026-03-17", march.get("meeting_start_date"));
    assertEquals("2026-03-18", march.get("meeting_end_date"));
    assertEquals(Boolean.TRUE, march.get("has_sep"));
    assertEquals("2026-03-18", march.get("statement_date"));
    assertEquals("2026-04-08", march.get("minutes_release_date"));
    assertEquals("March 17-18 - 2026", march.get("meeting_label"));
    assertEquals(Boolean.FALSE, byYear.get(2026).get(1).get("has_sep"));
    assertNull(byYear.get(2026).get(1).get("statement_date"));
    Map<String, Object> vote = byYear.get(2026).get(2);
    assertEquals("notation_vote", vote.get("meeting_type"));
    assertNull(vote.get("statement_date"));
    Map<String, Object> unmarked = byYear.get(2027).get(0);
    assertNull(unmarked.get("has_sep"));
    assertEquals("2027-04-30", unmarked.get("meeting_start_date"));
    assertEquals("2027-05-01", unmarked.get("meeting_end_date"));
  }

  private static void assertDates(int year, String label, String start, String end) {
    assertArrayEquals(new LocalDate[] {LocalDate.parse(start), LocalDate.parse(end)},
        FomcMeetingsTransformer.parseDates(year, label), label);
  }

  @Test public void testDateLabels() {
    assertDates(1994, "May 17 Meeting", "1994-05-17", "1994-05-17");
    assertDates(2020, "March 17-18 (cancelled) Meeting", "2020-03-17", "2020-03-18");
    assertDates(2017, "Jan/Feb 31-1 Meeting", "2017-01-31", "2017-02-01");
    assertDates(2018, "Jul/Aug 31-1 Meeting", "2018-07-31", "2018-08-01");
    assertDates(1937, "November 29 - December 1 Meeting", "1937-11-29", "1937-12-01");
    assertDates(1987, "October 21, 22, 23, 26, 27, 28, 29, and 30  Conference Calls",
        "1987-10-21", "1987-10-30");
    assertThrows(IllegalStateException.class,
        () -> FomcMeetingsTransformer.parseDates(2000, "Smarch 1 Meeting"));
  }

  @Test public void testMeetingTypes() {
    assertEquals("conference_call",
        FomcMeetingsTransformer.meetingType("October 15 Conference Call", HISTORICAL_URL));
    assertEquals("unscheduled",
        FomcMeetingsTransformer.meetingType("October 16 (unscheduled)", HISTORICAL_URL));
    assertThrows(IllegalStateException.class,
        () -> FomcMeetingsTransformer.meetingType("May 1 (moved) Meeting", HISTORICAL_URL));
  }

  private static Map<String, Object> row(String start) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("meeting_start_date", start);
    row.put("meeting_type", "meeting");
    return row;
  }

  @Test public void testCombineRefusesYearGapAndDuplicate() {
    SortedMap<Integer, List<Map<String, Object>>> gap =
        new TreeMap<Integer, List<Map<String, Object>>>();
    gap.put(2019, one(row("2019-01-29")));
    gap.put(2021, one(row("2021-01-26")));
    assertThrows(IllegalStateException.class, () -> FomcMeetingsTransformer.combine(gap));

    SortedMap<Integer, List<Map<String, Object>>> twice =
        new TreeMap<Integer, List<Map<String, Object>>>();
    List<Map<String, Object>> rows = one(row("2019-01-29"));
    rows.add(row("2019-01-29"));
    twice.put(2019, rows);
    assertThrows(IllegalStateException.class, () -> FomcMeetingsTransformer.combine(twice));
  }

  private static List<Map<String, Object>> one(Map<String, Object> row) {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    rows.add(row);
    return rows;
  }
}
