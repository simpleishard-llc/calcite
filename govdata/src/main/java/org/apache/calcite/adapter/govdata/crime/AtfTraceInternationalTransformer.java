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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;
import org.apache.calcite.adapter.govdata.HeadedPageSession;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.io.IOException;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ATF firearms trace data for firearms recovered outside the United States and traced by ATF,
 * by calendar year: Mexico and Canada (one multi-year page each, {@code ...-mexico-2020-2025}) and
 * the Caribbean and Central America (one page per year, countries as columns). Each page has three
 * tables: U.S.-sourced versus undetermined source country, purchaser status of the U.S.-sourced
 * traces, and firearm types. A table's category rows either head their own rows or are all
 * printed above them, each group then closing with a Subtotal row. The 2020 source-country table
 * adds a "% by Category" column, spanning a group's rows, that holds the Subtotal's percent.
 * atf.gov answers HTTP 403 to non-browser clients, so every page is
 * fetched through the headed browser session. An unrecognised table or header, a non-numeric
 * cell or a repeated key fails the run. The only row-free outcome is the newest year before ATF
 * has published it.
 */
public class AtfTraceInternationalTransformer implements StreamingResponseTransformer {

  private static final String TABLE = "atf_trace_international";
  private static final Pattern CY = Pattern.compile("^CY (\\d{4})$");
  private static final String CATEGORY_PREFIX = "Category – ";
  private static final String CATEGORY_PCT = "% by Category";

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        TABLE + " is a StreamingResponseTransformer; call fetchAndTransform");
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context) {
    int year = Integer.parseInt(context.getDimensionValues().get("year"));
    HeadedPageSession session = HeadedPageSession.get(context);
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    Set<String> keys = new HashSet<String>();
    try {
      boolean any = false;
      // multi-year pages: the page named <region>-<first>-<last> covering the year, newest first
      for (String region : new String[] {"mexico", "canada"}) {
        String html = null;
        String url = null;
        for (int first = year; first >= year - 5 && html == null; first--) {
          url = AtfTraceStateTransformer.BASE + region + "-" + first + "-" + (first + 5);
          html = session.fetchText(url);
        }
        if (html == null) {
          if (year >= Year.now(ZoneOffset.UTC).getValue() - 1) {
            return out.iterator();
          }
          throw new IllegalStateException(TABLE + ": no " + region + " page covers " + year);
        }
        any = true;
        parse(html, region.equals("mexico") ? "Mexico" : "Canada", year, url, out, keys);
      }
      // single-year pages: countries are the columns
      String[][] regions = {{"caribbean", "The Caribbean"}, {"central-america", "Central America"}};
      for (String[] r : regions) {
        String url = AtfTraceStateTransformer.BASE + r[0] + "-" + year;
        String html = session.fetchText(url);
        if (html == null) {
          throw new IllegalStateException(TABLE + ": " + url + " answered 404");
        }
        parse(html, r[1], year, url, out, keys);
      }
      if (!any) {
        throw new IllegalStateException(TABLE + ": no page was read for " + year);
      }
    } catch (IOException e) {
      throw new RuntimeException(TABLE + ": cannot read the ATF pages for " + year, e);
    }
    return out.iterator();
  }

  static void parse(String html, String region, int year, String url,
      List<Map<String, Object>> out, Set<String> keys) {
    Document doc = Jsoup.parse(html);
    int tables = 0;
    for (Element table : doc.select("table")) {
      List<List<String>> rows = grid(table);
      if (rows.size() < 4) {
        throw new IllegalStateException(TABLE + ": " + url + " has a table with "
            + rows.size() + " rows");
      }
      List<String> head = rows.get(0);
      List<String> sub = rows.get(1);
      String basis = null;
      for (String s : sub) {
        if (s.startsWith("% of ")) {
          basis = s.substring(2).trim();
        }
      }
      if (basis == null) {
        throw new IllegalStateException(TABLE + ": " + url + " has no percentage header");
      }
      // columns: Calendar Year (Mexico, Canada) or Country Name (Caribbean, Central America)
      boolean byYear = head.get(0).equals("Calendar Year");
      if (!byYear && !head.get(0).equals("Country Name")) {
        throw new IllegalStateException(TABLE + ": " + url + " header '" + head.get(0) + "'");
      }
      List<String> cols = head.subList(1, head.size());
      String section = null;
      // category groups announced and not yet closed by their Subtotal row, oldest first
      Deque<String> groups = new ArrayDeque<String>();
      int per = sub.contains(CATEGORY_PCT) ? 3 : 2;
      for (int i = 2; i < rows.size(); i++) {
        List<String> c = rows.get(i);
        String label = c.get(0);
        if (label.startsWith(CATEGORY_PREFIX)) {
          String name = label.substring(CATEGORY_PREFIX.length()).trim();
          groups.add(name);
          if (section == null) {
            section = sectionFor(name, basis, url);
          }
          continue;
        }
        boolean isTotal = label.equals("Total");
        boolean isSubtotal = label.equals("Subtotal");
        if (section == null || !isTotal && groups.isEmpty()) {
          throw new IllegalStateException(TABLE + ": " + url + " row '" + label
              + "' has no category row above it");
        }
        String group = isTotal ? "Total" : isSubtotal ? groups.poll() : groups.peek();
        if (c.size() != 1 + cols.size() * per) {
          throw new IllegalStateException(TABLE + ": " + url + " row '" + label + "' has "
              + (c.size() - 1) + " cells for " + cols.size() + " columns");
        }
        for (int k = 0; k < cols.size(); k++) {
          String country;
          if (byYear) {
            Matcher m = CY.matcher(cols.get(k));
            if (!m.matches()) {
              throw new IllegalStateException(TABLE + ": " + url + " column '" + cols.get(k)
                  + "' is not CY yyyy");
            }
            if (Integer.parseInt(m.group(1)) != year) {
              continue;
            }
            country = region;
          } else {
            country = cols.get(k);
          }
          long traces = num(c.get(1 + k * per), url);
          String pctCell = c.get(2 + k * per);
          if (isSubtotal && per == 3) {
            if (!pctCell.isEmpty()) {
              throw new IllegalStateException(TABLE + ": " + url + " Subtotal row has both a "
                  + "percent of traces and a '" + CATEGORY_PCT + "' value");
            }
            pctCell = c.get(3 + k * per);
          }
          if (isTotal && !pctCell.isEmpty()) {
            throw new IllegalStateException(TABLE + ": " + url + " Total row has a percent '"
                + pctCell + "'");
          }
          Double pct = isTotal ? null : Double.valueOf(pct(pctCell, url));
          String key = year + "|" + region + "|" + country + "|" + section + "|"
              + group + "|" + label;
          if (!keys.add(key)) {
            throw new IllegalStateException(TABLE + ": " + url + " repeats key " + key);
          }
          Map<String, Object> r = new LinkedHashMap<String, Object>();
          r.put("year", Integer.valueOf(year));
          r.put("recovery_region", region);
          r.put("recovery_country", country);
          r.put("section", section);
          r.put("category_group", group);
          r.put("category", label);
          r.put("traces", Long.valueOf(traces));
          r.put("pct_of_traces", pct);
          r.put("pct_basis", isTotal ? null : basis);
          out.add(r);
        }
      }
      tables++;
    }
    if (tables != 3) {
      throw new IllegalStateException(TABLE + ": " + url + " has " + tables
          + " tables, expected 3");
    }
  }

  private static String sectionFor(String group, String basis, String url) {
    if (group.equals("Types of Firearms")) {
      return "firearm_type";
    }
    if (group.equals("U.S. Sourced Firearms")) {
      if (basis.equals("of all Traces")) {
        return "source_country";
      }
      if (basis.equals("of U.S. Sourced Traces")) {
        return "purchaser_status";
      }
    }
    throw new IllegalStateException(TABLE + ": " + url + " has an unrecognised table '" + group
        + "' with percentage basis '" + basis + "'");
  }

  /** Cell texts by row, a cell with a rowspan repeated in every row it covers. */
  private static List<List<String>> grid(Element table) {
    List<List<String>> out = new ArrayList<List<String>>();
    Map<Integer, String> spanText = new HashMap<Integer, String>();
    Map<Integer, Integer> spanLeft = new HashMap<Integer, Integer>();
    for (Element tr : table.select("tr")) {
      List<String> row = new ArrayList<String>();
      for (Element e : tr.select("th, td")) {
        fillSpanned(row, spanText, spanLeft);
        String text = e.text().replace('​', ' ').trim();
        int span = e.hasAttr("rowspan") ? Integer.parseInt(e.attr("rowspan")) : 1;
        if (span > 1) {
          spanText.put(row.size(), text);
          spanLeft.put(row.size(), span - 1);
        }
        row.add(text);
      }
      fillSpanned(row, spanText, spanLeft);
      out.add(row);
    }
    return out;
  }

  private static void fillSpanned(List<String> row, Map<Integer, String> spanText,
      Map<Integer, Integer> spanLeft) {
    Integer left = spanLeft.get(row.size());
    while (left != null && left.intValue() > 0) {
      spanLeft.put(row.size(), left - 1);
      row.add(spanText.get(row.size()));
      left = spanLeft.get(row.size());
    }
  }

  private static long num(String v, String url) {
    try {
      return Long.parseLong(v.replace(",", "").trim());
    } catch (NumberFormatException e) {
      throw new IllegalStateException(TABLE + ": " + url + " has non-integer '" + v + "'", e);
    }
  }

  private static double pct(String v, String url) {
    try {
      return Double.parseDouble(v.replace(",", "").trim());
    } catch (NumberFormatException e) {
      throw new IllegalStateException(TABLE + ": " + url + " has non-numeric percent '" + v
          + "'", e);
    }
  }
}
