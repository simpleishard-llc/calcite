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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * ATF firearms trace data by recovery state and calendar year, read from the per-jurisdiction
 * pages {@code atf.gov/firearms/report/firearms-trace-data/firearms-trace-data-<jurisdiction>-<year>}.
 * Each page carries one headline total and seven ranked tables (firearm types, calibers, offense
 * categories, source states, time to crime, possessor age, recovery cities). atf.gov answers HTTP 403 to
 * non-browser clients, so every page is fetched through the headed browser session. An
 * unrecognised table, a non-numeric count or a repeated key fails the run. The only row-free
 * outcome is the newest year before ATF has published it (the first page answers 404).
 */
public class AtfTraceStateTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(AtfTraceStateTransformer.class);
  private static final String TABLE = "atf_trace_state";
  static final String BASE = "https://www.atf.gov/firearms/report/firearms-trace-data/"
      + "firearms-trace-data-";

  /** Page slug and jurisdiction name, in the order ATF lists them. */
  static final String[][] JURISDICTIONS = {
      {"alabama", "Alabama"}, {"alaska", "Alaska"}, {"arizona", "Arizona"},
      {"arkansas", "Arkansas"}, {"california", "California"}, {"colorado", "Colorado"},
      {"connecticut", "Connecticut"}, {"delaware", "Delaware"},
      {"district-columbia", "District of Columbia"}, {"florida", "Florida"},
      {"georgia", "Georgia"}, {"guam-and-northern-mariana-islands",
      "Guam and Northern Mariana Islands"}, {"hawaii", "Hawaii"}, {"idaho", "Idaho"},
      {"illinois", "Illinois"}, {"indiana", "Indiana"}, {"iowa", "Iowa"}, {"kansas", "Kansas"},
      {"kentucky", "Kentucky"}, {"louisiana", "Louisiana"}, {"maine", "Maine"},
      {"maryland", "Maryland"}, {"massachusetts", "Massachusetts"}, {"michigan", "Michigan"},
      {"minnesota", "Minnesota"}, {"mississippi", "Mississippi"}, {"missouri", "Missouri"},
      {"montana", "Montana"}, {"nebraska", "Nebraska"}, {"nevada", "Nevada"},
      {"new-hampshire", "New Hampshire"}, {"new-jersey", "New Jersey"},
      {"new-mexico", "New Mexico"}, {"new-york", "New York"},
      {"north-carolina", "North Carolina"}, {"north-dakota", "North Dakota"},
      {"ohio", "Ohio"}, {"oklahoma", "Oklahoma"}, {"oregon", "Oregon"},
      {"pennsylvania", "Pennsylvania"}, {"puerto-rico", "Puerto Rico"},
      {"rhode-island", "Rhode Island"}, {"south-carolina", "South Carolina"},
      {"south-dakota", "South Dakota"}, {"tennessee", "Tennessee"}, {"texas", "Texas"},
      {"u-s-virgin-islands", "U.S. Virgin Islands"}, {"utah", "Utah"}, {"vermont", "Vermont"},
      {"virginia", "Virginia"}, {"washington", "Washington"},
      {"west-virginia", "West Virginia"}, {"wisconsin", "Wisconsin"}, {"wyoming", "Wyoming"},
  };

  /**
   * Section name by the page's anchor id that precedes each table. Some 2020 pages use
   * {@code source}, {@code caliber} or {@code recovery-cities} for a section's id.
   */
  static final Map<String, String> SECTIONS = new LinkedHashMap<String, String>();
  static {
    SECTIONS.put("types", "firearm_type");
    SECTIONS.put("calibers", "caliber");
    SECTIONS.put("categories", "offense_category");
    SECTIONS.put("sources", "source_state");
    SECTIONS.put("time-to-crime", "time_to_crime");
    SECTIONS.put("age", "possessor_age");
    SECTIONS.put("cities", "recovery_city");
    SECTIONS.put("caliber", "caliber");
    SECTIONS.put("source", "source_state");
    SECTIONS.put("recovery-cities", "recovery_city");
  }
  private static final int SECTION_COUNT = new HashSet<String>(SECTIONS.values()).size();

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        TABLE + " is a StreamingResponseTransformer; call fetchAndTransform");
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context) {
    int year = Integer.parseInt(context.getDimensionValues().get("year"));
    HeadedPageSession session = HeadedPageSession.get(context);
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    try {
      for (int i = 0; i < JURISDICTIONS.length; i++) {
        String url = BASE + JURISDICTIONS[i][0] + "-" + year;
        String html = session.fetchText(url);
        if (html == null) {
          // atf.gov serves some pages under a Drupal alias with a "-0" suffix (north-dakota-2024)
          html = session.fetchText(url + "-0");
        }
        if (html == null) {
          if (i == 0 && year >= Year.now(ZoneOffset.UTC).getValue() - 1) {
            // ATF publishes a calendar year's pages in the following spring
            return out.iterator();
          }
          throw new IllegalStateException(TABLE + ": " + url + " answered 404");
        }
        parsePage(html, JURISDICTIONS[i][1], year, url, out);
      }
    } catch (IOException e) {
      throw new RuntimeException(TABLE + ": cannot read the ATF pages for " + year, e);
    }
    return out.iterator();
  }

  static void parsePage(String html, String state, int year, String url,
      List<Map<String, Object>> out) {
    Document doc = Jsoup.parse(html);
    String title = doc.title();
    // "Firearms Trace Data: Alabama - 2022"; some pages print no space before the hyphen
    if (!Pattern.compile("-\\s*" + year + "\\b").matcher(title).find()) {
      throw new IllegalStateException(TABLE + ": " + url + " title '" + title
          + "' is not for year " + year);
    }
    Set<String> keys = new HashSet<String>();
    Element total = null;
    for (Element h : doc.select("h4")) {
      if (h.text().startsWith("Total Number of Firearms Recovered and Traced")) {
        total = h;
      }
    }
    if (total == null || total.nextElementSibling() == null) {
      throw new IllegalStateException(TABLE + ": " + url + " has no total-traces headline");
    }
    add(out, keys, year, state, "total", "Firearms recovered and traced",
        count(total.nextElementSibling().text(), url), url);
    int tables = 0;
    Set<String> sections = new HashSet<String>();
    for (Element table : doc.select("table")) {
      Element anchor = null;
      for (Element p = table.previousElementSibling(); p != null; p = p.previousElementSibling()) {
        Element a = p.selectFirst("a.ck-anchor[id]");
        if (a != null) {
          anchor = a;
          break;
        }
      }
      String section = anchor == null ? null : SECTIONS.get(anchor.id());
      if (section == null) {
        throw new IllegalStateException(TABLE + ": " + url + " has a table under unrecognised "
            + "anchor '" + (anchor == null ? "" : anchor.id()) + "'");
      }
      tables++;
      sections.add(section);
      for (Element tr : table.select("tr")) {
        Element th = tr.selectFirst("th");
        Element td = tr.selectFirst("td");
        if (th == null || td == null) {
          throw new IllegalStateException(TABLE + ": " + url + " has a row without label and "
              + "count in section " + section);
        }
        add(out, keys, year, state, section, th.text().replace('​', ' ').trim(),
            count(td.text(), url), url);
      }
    }
    if (tables != SECTION_COUNT || sections.size() != SECTION_COUNT) {
      throw new IllegalStateException(TABLE + ": " + url + " has " + tables + " tables covering "
          + sections + ", expected one for each of " + SECTION_COUNT + " sections");
    }
  }

  private static void add(List<Map<String, Object>> out, Set<String> keys, int year,
      String state, String section, String category, long traces, String url) {
    String key = year + "|" + state + "|" + section + "|" + category;
    if (!keys.add(key)) {
      for (Map<String, Object> prev : out) {
        if (key.equals(prev.get("year") + "|" + prev.get("recovery_state") + "|"
            + prev.get("section") + "|" + prev.get("category"))
            && Long.valueOf(traces).equals(prev.get("traces"))) {
          // ATF printed the same row twice with the same count (kentucky-2025 caliber 9mm)
          LOGGER.warn("{}: {} prints '{}' twice with count {}; keeping one", TABLE, url,
              category, traces);
          return;
        }
      }
      throw new IllegalStateException(TABLE + ": " + url + " repeats key " + key);
    }
    Map<String, Object> r = new LinkedHashMap<String, Object>();
    r.put("year", Integer.valueOf(year));
    r.put("recovery_state", state);
    r.put("section", section);
    r.put("category", category);
    r.put("traces", Long.valueOf(traces));
    out.add(r);
  }

  static long count(String v, String url) {
    String t = v.replace(",", "").replace('​', ' ').trim();
    try {
      return Long.parseLong(t);
    } catch (NumberFormatException e) {
      throw new IllegalStateException(TABLE + ": " + url + " has non-integer count '" + v + "'",
          e);
    }
  }
}
