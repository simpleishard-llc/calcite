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
package org.apache.calcite.adapter.govdata.fiscal;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;
import org.apache.calcite.adapter.govdata.HeadedPageSession;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * State Department Country Reports on Human Rights Practices: one row per report year, country and
 * report subsection, with the section text. state.gov answers HTTP 403 to non-browser clients, so
 * the pages are read through a headed browser session ({@link HeadedPageSession}). For the year
 * in the {@code year} dimension the year's index page lists the country pages; every country page
 * must parse into sections or the run fails. A year whose index page answers 404 (not yet
 * published) yields no rows.
 */
public class CountryHumanRightsReportsTransformer implements StreamingResponseTransformer {

  static final String TABLE = "country_human_rights_reports";
  static final String ORIGIN = "https://www.state.gov";
  private static final Pattern COUNTRY_LINK =
      Pattern.compile("[\\s<]value=\"https://www\\.state\\.gov/reports/(\\d{4})-country-reports-on-human-"
          + "rights-practices/([a-z0-9_-]+)/?\"");

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        TABLE + " is a StreamingResponseTransformer; call fetchAndTransform");
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context) {
    int year = Integer.parseInt(context.getDimensionValues().get("year"));
    HeadedPageSession session = HeadedPageSession.get(context);
    String indexUrl = ORIGIN + "/reports/" + year + "-country-reports-on-human-rights-practices/";
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    try {
      String index = session.fetchText(indexUrl);
      if (index == null) {
        return out.iterator();
      }
      for (String slug : countrySlugs(index, year)) {
        String page = session.fetchText(ORIGIN + "/reports/" + year
            + "-country-reports-on-human-rights-practices/" + slug + "/");
        if (page == null) {
          throw new IllegalStateException(TABLE + ": " + year + " index links " + slug
              + " but the page answered 404");
        }
        out.addAll(parseCountry(page, year, slug));
      }
    } catch (IOException e) {
      throw new RuntimeException(TABLE + ": cannot read state.gov reports for " + year, e);
    }
    if (out.isEmpty()) {
      throw new IllegalStateException(TABLE + ": " + year + " index listed no country reports");
    }
    return out.iterator();
  }

  /**
   * The country page slugs in the year's index page country selector, in page order. The selector
   * lists the live pages: the table of links above it carries stale slugs (for example
   * cote-divoire, which answers 404 while the live page is cote-divoire__trashed) and lacks some
   * countries (Eritrea and Kosovo in 2024).
   */
  static List<String> countrySlugs(String indexHtml, int year) {
    Set<String> slugs = new java.util.LinkedHashSet<String>();
    Matcher m = COUNTRY_LINK.matcher(indexHtml);
    while (m.find()) {
      if (Integer.parseInt(m.group(1)) == year) {
        slugs.add(m.group(2));
      }
    }
    if (slugs.isEmpty()) {
      throw new IllegalStateException(TABLE + ": " + year + " index has no country selector");
    }
    return new ArrayList<String>(slugs);
  }

  /** One row per section or subsection of a country page. */
  static List<Map<String, Object>> parseCountry(String html, int year, String slug) {
    Document doc = Jsoup.parse(html);
    Element article = doc.selectFirst("article.state_report");
    if (article == null) {
      throw new IllegalStateException(TABLE + ": " + year + " " + slug + " has no report article");
    }
    Element title = article.selectFirst("h1");
    String country = title == null ? "" : title.text().trim();
    // Later reports title the page "2024 Country Reports on Human Rights Practices: Afghanistan".
    int colon = country.lastIndexOf(": ");
    if (colon >= 0 && country.contains("Country Reports on Human Rights Practices")) {
      country = country.substring(colon + 2).trim();
    }
    if (country.isEmpty()) {
      throw new IllegalStateException(TABLE + ": " + year + " " + slug + " has no country title");
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Set<String> keys = new HashSet<String>();
    String section = null;
    String subsection = null;
    StringBuilder text = new StringBuilder();
    int order = 0;
    for (Element e : article.select("h2.report__section-title, h3.report__section-subtitle, p, h4, li")) {
      if (!e.hasClass("report__section-title") && !e.hasClass("report__section-subtitle")
          && outsideBody(e)) {
        continue;
      }
      if (e.hasClass("report__section-title")) {
        order = flush(rows, keys, year, slug, country, order, section, subsection, text);
        section = e.text().trim();
        subsection = section;
      } else if (e.hasClass("report__section-subtitle")) {
        order = flush(rows, keys, year, slug, country, order, section, subsection, text);
        subsection = e.text().trim();
      } else if (section != null) {
        String t = e.text().trim();
        if (!t.isEmpty()) {
          if (text.length() > 0) {
            text.append("\n\n");
          }
          text.append(t);
        }
      }
    }
    flush(rows, keys, year, slug, country, order, section, subsection, text);
    if (rows.isEmpty()) {
      throw new IllegalStateException(TABLE + ": " + year + " " + slug + " parsed to no sections");
    }
    return rows;
  }

  /** True for text in the table of contents, navigation or share widgets rather than the report. */
  private static boolean outsideBody(Element e) {
    for (Element p : e.parents()) {
      if (p.hasClass("report-toc") || p.hasClass("report-toc__section") || "nav".equals(p.tagName())
          || "aside".equals(p.tagName()) || "header".equals(p.tagName())
          || "footer".equals(p.tagName())) {
        return true;
      }
    }
    return false;
  }

  private static int flush(List<Map<String, Object>> rows, Set<String> keys, int year,
      String slug, String country, int order, String section, String subsection,
      StringBuilder text) {
    if (section == null || text.length() == 0) {
      text.setLength(0);
      return order;
    }
    int next = order + 1;
    Map<String, Object> r = new LinkedHashMap<String, Object>();
    r.put("year", Integer.valueOf(year));
    r.put("country_slug", slug.replace("__trashed", ""));
    r.put("country", country);
    r.put("subsection_order", Integer.valueOf(next));
    r.put("section", section);
    r.put("subsection", subsection);
    r.put("text", text.toString());
    if (!keys.add(year + "|" + slug + "|" + next)) {
      throw new IllegalStateException(TABLE + ": " + year + " " + slug + " repeats order " + next);
    }
    rows.add(r);
    text.setLength(0);
    return next;
  }
}
