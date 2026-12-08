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
package org.apache.calcite.adapter.govdata.weather;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Collapses the Iowa Environmental Mesonet warning export ({@code watchwarn.py?accept=csv}) into
 * one row per NWS warning.
 *
 * <p>The export carries several rows per warning: one per county or zone it covered
 * ({@code gtype=C}) and one per storm-based polygon ({@code gtype=P}). Rows belong to the same
 * warning when they share office, phenomenon, significance and VTEC event number and their time
 * spans touch. Offices occasionally reuse an event number within a year; a row issued after every
 * earlier row of that number has expired starts a new warning.
 */
public class NwsWarningTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final DateTimeFormatter SOURCE_TIME =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
  private static final DateTimeFormatter SOURCE_COMPACT_TIME =
      DateTimeFormatter.ofPattern("yyyyMMddHHmm");
  private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

  private static final ZoneId CENTRAL = ZoneId.of("America/Chicago");

  private static final String[] COLUMNS = {
      "wfo", "utc_issue", "utc_expire", "utc_init_expire", "phenomena", "gtype", "significance",
      "eventid", "ugc", "area2d", "is_emergency", "windtag", "hailtag", "tornadotag", "damagetag",
      "product_id"};

  @Override public String transform(String response, RequestContext context) {
    int year = Integer.parseInt(context.getDimensionValues().get("year"));
    ArrayNode out = MAPPER.createArrayNode();
    for (List<Row> group : readGroups(response, year).values()) {
      Collections.sort(group, ROW_ORDER);
      List<Row> warning = new ArrayList<Row>();
      LocalDateTime end = null;
      for (Row row : group) {
        if (end != null && row.issue.isAfter(end)) {
          out.add(toJson(warning, year));
          warning = new ArrayList<Row>();
          end = null;
        }
        warning.add(row);
        LocalDateTime rowEnd = row.expire.isAfter(row.issue) ? row.expire : row.issue;
        if (end == null || rowEnd.isAfter(end)) {
          end = rowEnd;
        }
      }
      out.add(toJson(warning, year));
    }
    try {
      return MAPPER.writeValueAsString(out);
    } catch (IOException e) {
      throw new RuntimeException("NWS warnings transform failed: " + e.getMessage(), e);
    }
  }

  /** Rows keyed by office, phenomenon, significance and event number, in key order. */
  private static Map<String, List<Row>> readGroups(String response, int year) {
    Map<String, List<Row>> groups = new TreeMap<String, List<Row>>();
    // Records end at a line feed only: the forecaster-name field can hold bare carriage returns,
    // which a line reader would take as line breaks.
    String[] lines = response.split("\n");
    if (lines.length == 0) {
      throw new RuntimeException("NWS warnings: empty response, not even a CSV header");
    }
    String header = trimLineEnd(lines[0]);
    List<String> names = NceiSummaryBulkDataProvider.parseCsvLine(header);
    Map<String, Integer> index = new HashMap<String, Integer>();
    for (int i = 0; i < names.size(); i++) {
      index.put(names.get(i), i);
    }
    for (String column : COLUMNS) {
      if (!index.containsKey(column)) {
        throw new RuntimeException("NWS warnings: column '" + column
            + "' missing from response header '" + header + "'");
      }
    }
    for (int i = 1; i < lines.length; i++) {
      String line = trimLineEnd(lines[i]);
      List<String> f = NceiSummaryBulkDataProvider.parseCsvLine(line);
      if (f.size() != names.size()) {
        throw new RuntimeException("NWS warnings: expected " + names.size()
            + " fields, got " + f.size() + " in '" + line + "'");
      }
      Row row = new Row(f, index);
      if (row.issue.getYear() != year) {
        throw new RuntimeException("NWS warnings: row issued " + row.issue
            + " in the response for year " + year);
      }
      String key = row.wfo + '|' + row.phenomena + '|' + row.significance + '|' + row.eventId;
      List<Row> group = groups.get(key);
      if (group == null) {
        group = new ArrayList<Row>();
        groups.put(key, group);
      }
      group.add(row);
    }
    return groups;
  }

  /** Drops the carriage return of a CRLF line ending. */
  private static String trimLineEnd(String line) {
    return line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
  }

  /** One warning from its rows, which are already in {@link #ROW_ORDER}. */
  private static ObjectNode toJson(List<Row> rows, int year) {
    Row first = rows.get(0);
    LocalDateTime expire = first.expire;
    LocalDateTime initialExpire = null;
    Row polygon = null;
    boolean emergency = false;
    TreeSet<String> ugcs = new TreeSet<String>();
    TreeSet<String> states = new TreeSet<String>();
    for (Row row : rows) {
      if (row.expire.isAfter(expire)) {
        expire = row.expire;
      }
      if (initialExpire == null) {
        initialExpire = row.initialExpire;
      }
      if (polygon == null && row.polygon) {
        polygon = row;
      }
      emergency |= row.emergency;
      if (row.ugc != null) {
        ugcs.add(row.ugc);
        states.add(row.ugc.substring(0, 2));
      }
    }
    // Storm tags and the polygon area exist only on the polygon row.
    Row product = polygon != null ? polygon : first;

    ObjectNode out = MAPPER.createObjectNode();
    out.put("wfo", first.wfo);
    out.put("phenomena", first.phenomena);
    out.put("significance", first.significance);
    out.put("event_id", first.eventId);
    out.put("year", year);
    out.put("issue_utc", SOURCE_TIME.format(first.issue));
    out.put("expire_utc", SOURCE_TIME.format(expire));
    putText(out, "initial_expire_utc",
        initialExpire == null ? null : SOURCE_TIME.format(initialExpire));
    out.put("issue_date_utc", DATE.format(first.issue));
    out.put("issue_date_central",
        DATE.format(first.issue.atZone(ZoneOffset.UTC).withZoneSameInstant(CENTRAL)));
    // The convective (storm) day runs 12:00 UTC to 11:59 UTC, as SPC counts severe weather.
    out.put("convective_date", DATE.format(first.issue.minusHours(12)));
    putText(out, "states", join(states));
    putText(out, "ugc_codes", join(ugcs));
    out.put("ugc_count", ugcs.size());
    out.put("is_storm_based", polygon != null);
    putDouble(out, "polygon_area_sqkm", polygon == null ? null : polygon.area);
    out.put("is_emergency", emergency);
    putText(out, "tornado_tag", product.tornadoTag);
    putText(out, "damage_tag", product.damageTag);
    putDouble(out, "wind_tag_mph", product.windTag);
    putDouble(out, "hail_tag_inches", product.hailTag);
    putText(out, "product_id", product.productId);
    return out;
  }

  private static String join(TreeSet<String> values) {
    return values.isEmpty() ? null : String.join(",", values);
  }

  private static void putText(ObjectNode row, String name, String value) {
    if (value == null) {
      row.putNull(name);
    } else {
      row.put(name, value);
    }
  }

  private static void putDouble(ObjectNode row, String name, Double value) {
    if (value == null) {
      row.putNull(name);
    } else {
      row.put(name, value);
    }
  }

  private static final Comparator<Row> ROW_ORDER = NwsWarningTransformer::compareRows;

  /** Issue time, then product, polygon rows first, then county or zone. */
  private static int compareRows(Row a, Row b) {
    int c = a.issue.compareTo(b.issue);
    if (c == 0) {
      c = nullToEmpty(a.productId).compareTo(nullToEmpty(b.productId));
    }
    if (c == 0) {
      c = Boolean.compare(b.polygon, a.polygon);
    }
    if (c == 0) {
      c = nullToEmpty(a.ugc).compareTo(nullToEmpty(b.ugc));
    }
    return c;
  }

  private static String nullToEmpty(String s) {
    return s == null ? "" : s;
  }

  /** One line of the export. Empty fields are null. */
  private static final class Row {
    final String wfo;
    final String phenomena;
    final String significance;
    final int eventId;
    final boolean polygon;
    final LocalDateTime issue;
    final LocalDateTime expire;
    final LocalDateTime initialExpire;
    final String ugc;
    final Double area;
    final boolean emergency;
    final Double windTag;
    final Double hailTag;
    final String tornadoTag;
    final String damageTag;
    final String productId;

    Row(List<String> f, Map<String, Integer> index) {
      wfo = office(required(f, index, "wfo"), value(f, index, "product_id"));
      phenomena = required(f, index, "phenomena");
      significance = required(f, index, "significance");
      eventId = Integer.parseInt(required(f, index, "eventid"));
      polygon = "P".equals(required(f, index, "gtype"));
      issue = LocalDateTime.parse(required(f, index, "utc_issue"), SOURCE_TIME);
      expire = LocalDateTime.parse(required(f, index, "utc_expire"), SOURCE_TIME);
      String init = value(f, index, "utc_init_expire");
      initialExpire = init == null ? null : LocalDateTime.parse(init, SOURCE_COMPACT_TIME);
      ugc = value(f, index, "ugc");
      area = number(f, index, "area2d");
      emergency = "True".equals(value(f, index, "is_emergency"));
      windTag = number(f, index, "windtag");
      hailTag = number(f, index, "hailtag");
      tornadoTag = value(f, index, "tornadotag");
      damageTag = value(f, index, "damagetag");
      productId = value(f, index, "product_id");
    }

    /**
     * The issuing office. The archive stores {@code HS} on the county rows of one 2012 Charleston
     * tornado warning whose polygon row and product id say CHS; left as published it would count
     * as two warnings.
     */
    private static String office(String wfo, String productId) {
      if ("HS".equals(wfo) && productId != null && productId.contains("-KCHS-")) {
        return "CHS";
      }
      return wfo;
    }

    private static String value(List<String> f, Map<String, Integer> index, String name) {
      String v = f.get(index.get(name)).trim();
      return v.isEmpty() ? null : v;
    }

    private static String required(List<String> f, Map<String, Integer> index, String name) {
      String v = value(f, index, name);
      if (v == null) {
        throw new RuntimeException("NWS warnings: empty '" + name + "' in " + f);
      }
      return v;
    }

    private static Double number(List<String> f, Map<String, Integer> index, String name) {
      String v = value(f, index, name);
      return v == null ? null : Double.valueOf(v);
    }
  }
}
