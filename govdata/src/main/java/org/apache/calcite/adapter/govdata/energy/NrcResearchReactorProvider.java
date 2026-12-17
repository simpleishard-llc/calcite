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
package org.apache.calcite.adapter.govdata.energy;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.HeadedPageSession;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DataProvider for the NRC's licensed U.S. research and test (non-power) reactors: one row per
 * reactor, from the NRC Facility Finder.
 *
 * <p>www.nrc.gov answers HTTP 403 (Akamai) to every non-browser client, so pages are read through
 * a headed browser session ({@link HeadedPageSession}) configured by the table's source
 * parameters. The index page ({@code source.url}) lists the reactors in its "Research and Test
 * Reactors" section, each linking to a detail page that carries location, license number, docket
 * number, license issue date, reactor type and licensed power. A page that does not carry every
 * one of those fields, or an index with no reactors, fails the load: the table is overwritten and
 * a partial load would drop reactors.
 */
public class NrcResearchReactorProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(NrcResearchReactorProvider.class);

  private static final String SECTION_ID = "research-test";
  private static final DateTimeFormatter US_DATE = DateTimeFormatter.ofPattern("MM/dd/yyyy");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String url = config.getSource() != null ? config.getSource().getUrl() : null;
    if (url == null || url.isEmpty()) {
      throw new IOException("NRC research reactors: source.url (facility index page) is required");
    }
    HeadedPageSession browser = HeadedPageSession.get(config.getSource().getParameters());
    String index = browser.fetchText(url);
    if (index == null) {
      throw new IOException("NRC research reactors: HTTP 404 from " + url);
    }
    List<String[]> links = parseIndex(index, url);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Set<String> dockets = new HashSet<String>();
    for (String[] link : links) {
      String page = browser.fetchText(link[1]);
      if (page == null) {
        throw new IOException("NRC research reactors: HTTP 404 from " + link[1]);
      }
      Map<String, Object> row = parseFacility(page, link[0], link[1]);
      if (!dockets.add((String) row.get("docket_number"))) {
        throw new IOException("NRC research reactors: docket " + row.get("docket_number")
            + " listed twice (" + link[1] + ")");
      }
      rows.add(row);
    }
    LOGGER.info("NRC research reactors: {} reactors", rows.size());
    return rows.iterator();
  }

  /** The (name, absolute url) of each reactor in the index's research-and-test section. */
  static List<String[]> parseIndex(String html, String baseUrl) throws IOException {
    Document doc = Jsoup.parse(html, baseUrl);
    Element heading = doc.getElementById(SECTION_ID);
    if (heading == null) {
      throw new IOException("NRC research reactors: no #" + SECTION_ID + " section in " + baseUrl);
    }
    Element table = heading.nextElementSibling();
    while (table != null && table.selectFirst("table") == null) {
      table = table.nextElementSibling();
    }
    if (table == null) {
      throw new IOException("NRC research reactors: no table after #" + SECTION_ID);
    }
    List<String[]> links = new ArrayList<String[]>();
    for (Element a : table.select("table a[href]")) {
      links.add(new String[] {a.text().trim(), a.absUrl("href")});
    }
    if (links.isEmpty()) {
      throw new IOException("NRC research reactors: no reactors listed in " + baseUrl);
    }
    return links;
  }

  /** One reactor's row from its Facility Finder page. */
  static Map<String, Object> parseFacility(String html, String name, String url)
      throws IOException {
    Document doc = Jsoup.parse(html, url);
    Map<String, String> labelled = new LinkedHashMap<String, String>();
    // The label sits in a cell of its own, as <strong> directly or inside a <p>; the value is the
    // next cell. Both layouts occur across the pages.
    for (Element cell : doc.select("article table td:has(strong)")) {
      String key = cell.text().trim();
      Element value = cell.nextElementSibling();
      if (key.endsWith(":") && value != null) {
        labelled.put(key.substring(0, key.length() - 1).trim(), value.text().trim());
      }
    }
    String[] location = require(labelled, "Location", url).split(",");
    if (location.length != 2 || location[1].trim().length() != 2) {
      throw new IOException("NRC research reactors: location is not 'City, ST': "
          + labelled.get("Location") + " in " + url);
    }
    String license = labelled.containsKey("License Number")
        ? labelled.get("License Number") : require(labelled, "Licensee Number", url);
    String slug = url.substring(url.lastIndexOf('/') + 1);
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("facility_slug", slug);
    row.put("facility_name", name);
    row.put("city", location[0].trim());
    row.put("state_abbr", location[1].trim());
    row.put("license_number", license);
    row.put("docket_number", require(labelled, "Docket Number", url));
    row.put("operating_license_issued", date(require(labelled, "Operating License Issued", url),
        url));
    row.put("reactor_type", require(labelled, "Reactor Type", url));
    row.put("power_level_kw", power(require(labelled, "Power Level (kW)", url), url));
    return row;
  }

  private static String require(Map<String, String> labelled, String key, String url)
      throws IOException {
    String v = labelled.get(key);
    if (v == null || v.isEmpty()) {
      throw new IOException("NRC research reactors: field '" + key + "' missing from " + url);
    }
    return v;
  }

  private static String date(String text, String url) throws IOException {
    try {
      return LocalDate.parse(text, US_DATE).toString();
    } catch (DateTimeParseException e) {
      throw new IOException("NRC research reactors: not a date: '" + text + "' in " + url, e);
    }
  }

  private static Double power(String text, String url) throws IOException {
    try {
      return Double.valueOf(text.replace(",", ""));
    } catch (NumberFormatException e) {
      throw new IOException("NRC research reactors: power is not numeric: '" + text + "' in "
          + url, e);
    }
  }
}
