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
import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.PipelineClock;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

/**
 * DataProvider for the FAA Operations Network (OPSNET) tables
 * {@code faa_opsnet_airport_operations} and {@code faa_opsnet_delays}.
 *
 * <p>OPSNET has no download file or API for public users. Its report pages
 * ({@code Airport.asp}, {@code Delays.asp}) post the report definition, including the query the
 * page builds, to {@code opsnet-server-x.asp}, which answers with an HTML table. This provider
 * sends exactly what those pages send for a Standard Report of airport operations and for a Delay
 * By Cause Report, grouped by date and facility, one calendar month per request.
 *
 * <p>Public (no-login) access covers finalized months only: a month is public from the 20th of the
 * following month. The report pages apply that limit, and so does this provider: a month that is
 * not yet public is never requested and is reported as unavailable ("HTTP 404"), which the
 * pipeline retries on a later run.
 *
 * <p>Every response is checked against the report title, column headings, the requested month (all
 * days present) and the report's own total row before it is cached or parsed into rows.
 */
public class FaaOpsnetDataProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(FaaOpsnetDataProvider.class);

  static final String OPERATIONS_TABLE = "faa_opsnet_airport_operations";
  static final String DELAYS_TABLE = "faa_opsnet_delays";

  private static final String USER_AGENT = "GovData/1.0";
  private static final long MIN_REQUEST_INTERVAL_MS = 3000L;
  private static final int PUBLIC_DAY_OF_MONTH = 20;

  private static final String GROUP_KEYS = "YYYYMMDD,LOCID,STATE,REGION,CLASS_ID";
  private static final int KEY_COUNT = 5;

  /** Value columns of the airport operations report, in report order. */
  private static final String[] OPERATIONS_COLUMNS = {
      "ifr_itinerant_air_carrier", "ifr_itinerant_air_taxi", "ifr_itinerant_general_aviation",
      "ifr_itinerant_military", "ifr_itinerant_total",
      "vfr_itinerant_air_carrier", "vfr_itinerant_air_taxi", "vfr_itinerant_general_aviation",
      "vfr_itinerant_military", "vfr_itinerant_total",
      "itinerant_air_carrier", "itinerant_air_taxi", "itinerant_general_aviation",
      "itinerant_military", "itinerant_total",
      "local_civil", "local_military", "local_total", "total_operations"
  };

  /** Value columns of the delay-by-cause report, in report order; null = not emitted (average). */
  private static final String[] DELAY_COLUMNS = {
      "total_delays", null, "total_delay_minutes",
      "weather_delays", null, "weather_delay_minutes",
      "volume_delays", null, "volume_delay_minutes",
      "equipment_delays", null, "equipment_delay_minutes",
      "runway_delays", null, "runway_delay_minutes",
      "other_delays", null, "other_delay_minutes"
  };

  private static final String OPERATIONS_HEADINGS =
      "|IFR Itinerant|VFR Itinerant|Itinerant|Local|"
      + "/Date|Facility|State|Region|Class"
      + "|AirCarrier|AirTaxi|GeneralAviation|Military|Total"
      + "|AirCarrier|AirTaxi|GeneralAviation|Military|Total"
      + "|AirCarrier|AirTaxi|GeneralAviation|Military|Total"
      + "|Civil|Military|Total|TotalOperations";

  private static final String DELAY_HEADINGS =
      "Date|Facility|State|Region|Class|Total|Weather|Volume|Equipment|Runway|Other"
      + "/Delays|AvgMin|TotMin|Delays|AvgMin|TotMin|Delays|AvgMin|TotMin"
      + "|Delays|AvgMin|TotMin|Delays|AvgMin|TotMin|Delays|AvgMin|TotMin";

  /** The airport operations select list exactly as Airport.asp builds it. */
  private static final String OPERATIONS_SELECT =
      "SUM(IFR_ITIN_AC) AS IFR_ITIN_AC,SUM(IFR_ITIN_AT) AS IFR_ITIN_AT,"
      + "SUM(IFR_ITIN_GA) AS IFR_ITIN_GA,SUM(IFR_ITIN_MI) AS IFR_ITIN_MI,"
      + "SUM(IFR_ITIN_AC+IFR_ITIN_AT+IFR_ITIN_GA+IFR_ITIN_MI) AS TOT_ITII,"
      + "SUM(VFR_ITIN_AC) AS VFR_ITIN_AC,SUM(VFR_ITIN_AT) AS VFR_ITIN_AT,"
      + "SUM(VFR_ITIN_GA) AS VFR_ITIN_GA,SUM(VFR_ITIN_MI) AS VFR_ITIN_MI,"
      + "SUM(VFR_ITIN_AC+VFR_ITIN_AT+VFR_ITIN_GA+VFR_ITIN_MI) AS TOT_ITIV,"
      + "SUM(AC) AS AC,SUM(ATAXI) AS ATAXI,SUM(IFR_ITIN_GA+VFR_ITIN_GA) AS GA,"
      + "SUM(IFR_ITIN_MI+VFR_ITIN_MI) AS MIL,"
      + "SUM(AC+ATAXI+IFR_ITIN_GA+VFR_ITIN_GA+IFR_ITIN_MI+VFR_ITIN_MI) AS TOT_ITI,"
      + "SUM(LOCAL_GA) AS LOCAL_GA,SUM(LOCAL_MIL) AS LOCAL_MIL,"
      + "SUM(LOCAL_GA+LOCAL_MIL) AS TOT_LOC,SUM(TOTAL) AS TOTAL ";

  /** Delay report region codes, per the OPSNET data dictionary, as FAA region identifiers. */
  private static final Map<String, String> REGION_CODES = buildRegionCodes();

  private static final String NO_DATA = "No Data";

  private static final Pattern ROW = Pattern.compile("(?is)<tr[^>]*>(.*?)(?=<tr|</table|$)");
  private static final Pattern CELL = Pattern.compile("(?is)<t[dh]\\b[^>]*>(.*?)(?=<t[dh]\\b|$)");
  private static final Pattern TAG = Pattern.compile("(?s)<[^>]+>");
  private static final Pattern REPORT_DATE = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
  private static final DateTimeFormatter US_DATE =
      DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.ROOT);
  private static final DateTimeFormatter COMPACT_DATE =
      DateTimeFormatter.ofPattern("yyyyMMdd", Locale.ROOT);

  private static final Object THROTTLE = new Object();
  private static long lastRequestMillis;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    final String table = config.getName();
    if (!OPERATIONS_TABLE.equals(table) && !DELAYS_TABLE.equals(table)) {
      throw new IOException("FaaOpsnetDataProvider: unsupported table " + table);
    }
    final YearMonth month = YearMonth.of(Integer.parseInt(required(variables, "year", table)),
        Integer.parseInt(required(variables, "month", table)));
    LocalDate publicFrom = publicFrom(month);
    if (PipelineClock.today().isBefore(publicFrom)) {
      // "HTTP 404" is how the pipeline recognises a period the source has not published yet.
      throw new IOException(table + ": HTTP 404: " + month + " is not public until " + publicFrom);
    }
    if (config.getSource() == null || config.getSource().getUrl() == null) {
      throw new IOException(table + ": source.url is not declared");
    }
    final String url = config.getSource().getUrl();

    byte[] body = readFully(rawCache.openStream(url + "?table=" + table + "&month=" + month,
        () -> new ByteArrayInputStream(download(url, table, month))));
    List<Map<String, Object>> rows =
        parse(new String(body, StandardCharsets.ISO_8859_1), table, month);
    LOGGER.info("{}: {} facility-day rows for {}", table, rows.size(), month);
    return rows.iterator();
  }

  /** The first day on which a month's finalized OPSNET data is open to users without a login. */
  static LocalDate publicFrom(YearMonth month) {
    return month.plusMonths(1).atDay(PUBLIC_DAY_OF_MONTH);
  }

  /** The form fields the report page posts for one month. */
  static Map<String, String> formFields(String table, YearMonth month) {
    boolean operations = OPERATIONS_TABLE.equals(table);
    String from = month.atDay(1).format(COMPACT_DATE);
    String to = month.atEndOfMonth().format(COMPACT_DATE);
    String sql = "SELECT " + GROUP_KEYS + " ,"
        + (operations ? OPERATIONS_SELECT : "?")
        + " FROM " + (operations ? "TOWER_DAY" : "DEL_DAILY")
        + " WHERE YYYYMMDD>=" + from + " AND YYYYMMDD<=" + to
        + " GROUP BY " + GROUP_KEYS + " ORDER BY " + GROUP_KEYS;
    Map<String, String> fields = new LinkedHashMap<String, String>();
    fields.put("line", sql);
    fields.put("cmd", operations ? "air_bas" : "del_dbc");
    fields.put("dstyle", "r");
    fields.put("dfld", "yyyymmdd");
    fields.put("fromdate", from);
    fields.put("todate", to);
    fields.put("keylist", GROUP_KEYS);
    fields.put("nopage", "y");
    fields.put("nost", "y");
    fields.put("avgdays", "1");
    if (operations) {
      fields.put("addifr", "y");
      fields.put("addvfr", "y");
      fields.put("additi", "y");
      fields.put("addloc", "y");
    }
    return fields;
  }

  private byte[] download(String url, String table, YearMonth month) throws IOException {
    StringBuilder form = new StringBuilder();
    for (Map.Entry<String, String> field : formFields(table, month).entrySet()) {
      if (form.length() > 0) {
        form.append('&');
      }
      form.append(field.getKey()).append('=')
          .append(URLEncoder.encode(field.getValue(), "UTF-8"));
    }
    byte[] payload = form.toString().getBytes(StandardCharsets.UTF_8);
    throttle();
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setRequestMethod("POST");
    conn.setDoOutput(true);
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(300000);
    conn.setRequestProperty("User-Agent", USER_AGENT);
    // A month is several megabytes of HTML and the server sends it slowly; compressed it is small.
    conn.setRequestProperty("Accept-Encoding", "gzip");
    conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
    NetworkOutageWait.connect(conn);
    try (OutputStream out = conn.getOutputStream()) {
      out.write(payload);
    }
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException(table + ": HTTP " + status + " on POST " + url + " for " + month);
    }
    InputStream response = CompleteBody.of(conn);
    byte[] body = readFully("gzip".equalsIgnoreCase(conn.getContentEncoding())
        ? new GZIPInputStream(response) : response);
    // Validate before the bytes can reach the cache: an error page must not be kept.
    parse(new String(body, StandardCharsets.ISO_8859_1), table, month);
    return body;
  }

  private static void throttle() throws IOException {
    synchronized (THROTTLE) {
      long wait = lastRequestMillis + MIN_REQUEST_INTERVAL_MS - System.currentTimeMillis();
      if (wait > 0) {
        try {
          Thread.sleep(wait);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          throw new IOException("Interrupted while pacing OPSNET requests", e);
        }
      }
      lastRequestMillis = System.currentTimeMillis();
    }
  }

  /**
   * Parses one monthly report into facility-day rows, failing unless the page is the expected
   * report, every day of the month is present and the rows sum to the report's total row.
   */
  static List<Map<String, Object>> parse(String page, String table, YearMonth month)
      throws IOException {
    boolean operations = OPERATIONS_TABLE.equals(table);
    String[] columns = operations ? OPERATIONS_COLUMNS : DELAY_COLUMNS;
    String title = operations
        ? "Airport Operations : Standard Report" : "Delays : Delay By Cause Report";
    String range = "From " + month.atDay(1).format(US_DATE)
        + " To " + month.atEndOfMonth().format(US_DATE);
    if (!page.contains(title) || !page.contains(range)) {
      throw new IOException(table + ": response is not the '" + title + "' " + range);
    }

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    long[] sums = new long[columns.length];
    Set<LocalDate> days = new HashSet<LocalDate>();
    List<String> headings = new ArrayList<String>();
    List<String> total = null;
    Matcher rowMatcher = ROW.matcher(page);
    while (rowMatcher.find()) {
      List<String> cells = cells(rowMatcher.group(1));
      if (cells.isEmpty()) {
        continue;
      }
      if (cells.get(0).startsWith("Total")) {
        total = cells;
      } else if (REPORT_DATE.matcher(cells.get(0)).matches()) {
        if (cells.size() != KEY_COUNT + columns.length) {
          throw new IOException(table + ": expected " + (KEY_COUNT + columns.length)
              + " cells, got " + cells);
        }
        LocalDate day = LocalDate.parse(cells.get(0), US_DATE);
        if (!YearMonth.from(day).equals(month)) {
          throw new IOException(table + ": row dated " + day + " in the report for " + month);
        }
        days.add(day);
        Map<String, Object> row = new HashMap<String, Object>();
        row.put("operation_date", day.toString());
        row.put("facility_id", cells.get(1));
        row.put("state_abbr", sourceValue(cells.get(2)));
        row.put("faa_region", region(sourceValue(cells.get(3)), operations, table));
        row.put("facility_class", sourceValue(cells.get(4)));
        for (int i = 0; i < columns.length; i++) {
          if (columns[i] == null) {
            continue;
          }
          long value = count(cells.get(KEY_COUNT + i), table);
          sums[i] += value;
          row.put(columns[i], value);
        }
        rows.add(row);
      } else if (total == null && rows.isEmpty() && cells.size() > 2) {
        headings.add(join(cells));
      }
    }

    String expected = operations ? OPERATIONS_HEADINGS : DELAY_HEADINGS;
    String found = String.join("/", headings);
    if (!found.equals(expected)) {
      throw new IOException(table + ": report columns changed: " + found);
    }
    if (days.size() != month.lengthOfMonth()) {
      throw new IOException(table + ": report for " + month + " covers " + days.size()
          + " of " + month.lengthOfMonth() + " days");
    }
    if (total == null) {
      throw new IOException(table + ": report for " + month + " has no total row");
    }
    // The total row carries one label cell (plus, for operations, one spanning cell over the keys)
    // before the value cells, so align on the right.
    int offset = total.size() - columns.length;
    if (offset < 1) {
      throw new IOException(table + ": unexpected total row " + total);
    }
    for (int i = 0; i < columns.length; i++) {
      if (columns[i] != null && count(total.get(offset + i), table) != sums[i]) {
        throw new IOException(table + ": " + columns[i] + " rows sum to " + sums[i]
            + " but the report total is " + total.get(offset + i) + " for " + month);
      }
    }
    return rows;
  }

  private static List<String> cells(String rowHtml) {
    List<String> cells = new ArrayList<String>();
    Matcher m = CELL.matcher(rowHtml);
    while (m.find()) {
      String text = TAG.matcher(m.group(1)).replaceAll("")
          .replace("&nbsp;", " ").replace("&amp;", "&");
      cells.add(text.replaceAll("\\s+", " ").trim());
    }
    return cells;
  }

  /** Heading text with the spaces removed from the second heading row's wrapped words. */
  private static String join(List<String> cells) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < cells.size(); i++) {
      if (i > 0) {
        sb.append('|');
      }
      String cell = cells.get(i);
      sb.append(cell.endsWith("Itinerant") ? cell : cell.replace(" ", ""));
    }
    return sb.toString();
  }

  /** A facility attribute, null where OPSNET prints its own "No Data" marker. */
  private static String sourceValue(String cell) {
    return cell.isEmpty() || NO_DATA.equals(cell) ? null : cell;
  }

  private static String region(String printed, boolean operations, String table)
      throws IOException {
    if (printed == null || operations) {
      return printed;
    }
    String region = REGION_CODES.get(printed);
    if (region == null) {
      throw new IOException(table + ": unknown FAA region code " + printed);
    }
    return region;
  }

  private static long count(String cell, String table) throws IOException {
    String digits = cell.replace(",", "");
    if (!digits.matches("\\d+")) {
      throw new IOException(table + ": not a count: '" + cell + "'");
    }
    return Long.parseLong(digits);
  }

  private static String required(Map<String, String> variables, String name, String table)
      throws IOException {
    String value = variables.get(name);
    if (value == null || value.isEmpty()) {
      throw new IOException(table + ": missing dimension '" + name + "' in " + variables);
    }
    return value;
  }

  private static byte[] readFully(InputStream in) throws IOException {
    try (InputStream s = in) {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[1 << 16];
      int n;
      while ((n = s.read(buf)) != -1) {
        out.write(buf, 0, n);
      }
      return out.toByteArray();
    }
  }

  private static Map<String, String> buildRegionCodes() {
    Map<String, String> m = new HashMap<String, String>();
    m.put("1", "AEA");
    m.put("2", "ASW");
    m.put("3", "ACE");
    m.put("4", "AWP");
    m.put("5", "AAL");
    m.put("7", "ASO");
    m.put("C", "AGL");
    m.put("E", "ANE");
    m.put("S", "ANM");
    return Collections.unmodifiableMap(m);
  }
}
