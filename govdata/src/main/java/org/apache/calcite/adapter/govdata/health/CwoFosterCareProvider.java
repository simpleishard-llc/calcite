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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DataProvider for {@code health.foster_care_state_annual}: the state pages of the HHS
 * Administration for Children and Families Child Welfare Outcomes data site, whose foster care
 * figures come from AFCARS. Each page carries one state (or DC, or Puerto Rico) for the five
 * latest federal fiscal years as server-rendered HTML tables; the provider reads the by-state
 * index, fetches every state page it links and emits one row per state and fiscal year.
 *
 * <p>The site prints {@code N/A} (not collected), {@code DQ*} (failed the report's data quality
 * threshold) and {@code --} (missing) in place of a value; those become NULL. Any other
 * non-numeric cell, or a table whose layout differs from the expected one, throws.
 */
public class CwoFosterCareProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(CwoFosterCareProvider.class);

  /** The 50 states, the District of Columbia and Puerto Rico. */
  private static final int JURISDICTIONS = 52;
  private static final String STATE_PATH = "/cwodatasite/byState/";
  private static final String CONTEXT_HEADING = " [Context Data]";
  private static final String[] FLOW_CATEGORIES = {
      "Category", "In Foster Care on 10/1 FY", "Entered Foster Care in FY",
      "Exited Foster Care in FY", "In Foster Care on 9/30 FY"};

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String indexUrl = config.getSource() != null ? config.getSource().getUrl() : null;
    if (indexUrl == null || indexUrl.isEmpty()) {
      throw new IOException("CWO foster care: source.url (by-state index page) is required");
    }
    HttpClient client = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(30))
        .build();
    URI index = URI.create(indexUrl);
    Set<URI> pages = statePages(get(client, index), index);
    if (pages.size() < JURISDICTIONS) {
      throw new IOException("CWO foster care: index links " + pages.size()
          + " state pages, expected " + JURISDICTIONS);
    }
    List<Map<String, Object>> rows = new ArrayList<>();
    for (URI page : pages) {
      rows.addAll(parseStatePage(get(client, page), page.toString()));
    }
    LOGGER.info("CWO foster care: {} rows from {} state pages", rows.size(), pages.size());
    return rows.iterator();
  }

  private static String get(HttpClient client, URI uri) throws IOException {
    HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofMinutes(2)).GET().build();
    try {
      HttpResponse<String> response =
          client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      if (response.statusCode() != 200) {
        throw new IOException("CWO foster care: HTTP " + response.statusCode() + " for " + uri);
      }
      return response.body();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("CWO foster care: interrupted fetching " + uri, e);
    }
  }

  static Set<URI> statePages(String html, URI index) {
    Set<URI> pages = new LinkedHashSet<>();
    for (Element a : Jsoup.parse(html).select("a[href^=" + STATE_PATH + "]")) {
      String href = a.attr("href");
      if (href.length() > STATE_PATH.length()) {
        pages.add(index.resolve(href));
      }
    }
    return pages;
  }

  static List<Map<String, Object>> parseStatePage(String html, String url) throws IOException {
    Document doc = Jsoup.parse(html);
    String stateName = stateName(doc, url);
    String abbr = abbr(stateName);
    if (abbr == null) {
      throw new IOException("CWO foster care: unknown state name \"" + stateName + "\" on " + url);
    }

    Table population = Table.find(doc, "General Child Population", url);
    Table summary = Table.find(doc, "Child Welfare Summary", url);
    Table flow = Table.find(doc, "Overview Foster Care Information", url);
    Table waiting = Table.find(doc, "Children Waiting for Adoption", url);
    Table adopted = Table.find(doc, "Children Adopted", url);
    Table exits = Table.find(doc, "Exits of Children From Foster Care (%)", url);

    List<String> categories = flow.row("Category", FLOW_CATEGORIES.length - 1);
    for (int i = 0; i < categories.size(); i++) {
      if (!FLOW_CATEGORIES[i + 1].equals(categories.get(i))) {
        throw new IOException("CWO foster care: foster care overview column \"" + categories.get(i)
            + "\" where \"" + FLOW_CATEGORIES[i + 1] + "\" was expected on " + url);
      }
    }

    List<String> years = summary.years();
    int n = years.size();
    for (Table t : new Table[] {population, waiting, adopted, exits}) {
      if (!years.equals(t.years())) {
        throw new IOException("CWO foster care: tables disagree on fiscal years on " + url);
      }
    }
    List<String> flowYears = flow.years();
    List<String> repeated = new ArrayList<>();
    for (int i = 0; i < categories.size(); i++) {
      repeated.addAll(years);
    }
    if (!repeated.equals(flowYears)) {
      throw new IOException("CWO foster care: foster care overview years " + flowYears
          + " do not repeat " + years + " on " + url);
    }

    List<String> childPopulation = population.row("Total children under 18 years", n);
    List<String> poverty = population.row("Child population in poverty (%)", n);
    List<String> victims = summary.row("Child maltreatment victims", n);
    List<String> entryRate = summary.row("Foster care entry rate", n);
    List<String> inCare = summary.row("Children in foster care on 9/30", n);
    List<String> totals = flow.row("Total number", n * 4);
    List<String> stay = flow.row("Median length of stay (months)", n * 4);
    List<String> waitingTotal = waiting.row("Total waiting children", n);
    List<String> waitingTpr =
        waiting.row("Number of waiting children whose parents' rights have been terminated", n);
    List<String> adoptedTotal = adopted.row("Total children adopted", n);
    List<String> exitAdoption = exits.row("Adoption", n);
    List<String> exitGuardianship = exits.row("Guardianship", n);
    List<String> exitReunification = exits.row("Reunification", n);
    List<String> exitOther = exits.row("Other", n);
    List<String> exitTotal = exits.row("Total", n);

    List<Map<String, Object>> rows = new ArrayList<>();
    for (int i = 0; i < n; i++) {
      Long inCareSep30 = count(totals.get(3 * n + i), url);
      Long summaryInCare = count(inCare.get(i), url);
      if (inCareSep30 == null ? summaryInCare != null : !inCareSep30.equals(summaryInCare)) {
        throw new IOException("CWO foster care: in care on 9/30 differs between tables ("
            + inCareSep30 + " vs " + summaryInCare + ") for FY" + years.get(i) + " on " + url);
      }
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("fiscal_year", Integer.valueOf(years.get(i)));
      row.put("state_abbr", abbr);
      row.put("state_name", stateName);
      row.put("child_population", count(childPopulation.get(i), url));
      row.put("child_poverty_pct", decimal(poverty.get(i), url));
      row.put("child_maltreatment_victims", count(victims.get(i), url));
      row.put("in_care_oct_1", count(totals.get(i), url));
      row.put("entered_care", count(totals.get(n + i), url));
      row.put("exited_care", count(totals.get(2 * n + i), url));
      row.put("in_care_sep_30", inCareSep30);
      row.put("entry_rate_per_1000", decimal(entryRate.get(i), url));
      row.put("median_months_in_care_oct_1", decimal(stay.get(i), url));
      row.put("median_months_in_care_exited", decimal(stay.get(2 * n + i), url));
      row.put("median_months_in_care_sep_30", decimal(stay.get(3 * n + i), url));
      row.put("waiting_for_adoption", count(waitingTotal.get(i), url));
      row.put("waiting_parental_rights_terminated", count(waitingTpr.get(i), url));
      row.put("children_adopted", count(adoptedTotal.get(i), url));
      row.put("exit_adoption_pct", decimal(exitAdoption.get(i), url));
      row.put("exit_guardianship_pct", decimal(exitGuardianship.get(i), url));
      row.put("exit_reunification_pct", decimal(exitReunification.get(i), url));
      row.put("exit_other_pct", decimal(exitOther.get(i), url));
      row.put("exits_reported", count(exitTotal.get(i), url));
      row.put("source_url", url);
      row.put("type", "foster_care_state_annual");
      rows.add(row);
    }
    return rows;
  }

  private static String stateName(Document doc, String url) throws IOException {
    for (Element h : doc.select("h2")) {
      String text = h.text().trim();
      if (text.endsWith(CONTEXT_HEADING)) {
        return text.substring(0, text.length() - CONTEXT_HEADING.length()).trim();
      }
    }
    throw new IOException("CWO foster care: no \"<state>" + CONTEXT_HEADING + "\" heading on "
        + url);
  }

  private static String abbr(String name) {
    if ("District of Columbia".equals(name)) {
      return "DC";
    }
    if ("Puerto Rico".equals(name)) {
      return "PR";
    }
    return HealthStateCodes.abbr(name);
  }

  private static boolean absent(String v) {
    return "N/A".equals(v) || "DQ*".equals(v) || "--".equals(v);
  }

  static Long count(String v, String url) throws IOException {
    if (absent(v)) {
      return null;
    }
    if (!v.matches("\\d{1,3}(,\\d{3})*|\\d+")) {
      throw new IOException("CWO foster care: \"" + v + "\" is not a count on " + url);
    }
    return Long.valueOf(v.replace(",", ""));
  }

  static Double decimal(String v, String url) throws IOException {
    if (absent(v)) {
      return null;
    }
    if (!v.matches("\\d+(\\.\\d+)?")) {
      throw new IOException("CWO foster care: \"" + v + "\" is not a number on " + url);
    }
    return Double.valueOf(v);
  }

  /** One captioned table of a state page, addressed by its row labels. */
  private static final class Table {
    private final Element element;
    private final String caption;
    private final String url;

    private Table(Element element, String caption, String url) {
      this.element = element;
      this.caption = caption;
      this.url = url;
    }

    static Table find(Document doc, String captionPrefix, String url) throws IOException {
      for (Element table : doc.select("table")) {
        Element caption = table.selectFirst("caption");
        if (caption != null && caption.text().trim().startsWith(captionPrefix)) {
          return new Table(table, captionPrefix, url);
        }
      }
      throw new IOException("CWO foster care: table \"" + captionPrefix + "\" not found on " + url);
    }

    /** The value cells of the first row labelled {@code label}; there must be {@code size}. */
    List<String> row(String label, int size) throws IOException {
      List<String> values = cells(label);
      if (values.size() != size) {
        throw new IOException("CWO foster care: row \"" + label + "\" of \"" + caption + "\" has "
            + values.size() + " values, expected " + size + " on " + url);
      }
      return values;
    }

    List<String> years() throws IOException {
      List<String> values = cells("Year");
      for (String v : values) {
        if (!v.matches("20\\d\\d")) {
          throw new IOException("CWO foster care: \"" + v + "\" is not a fiscal year in \""
              + caption + "\" on " + url);
        }
      }
      return values;
    }

    private List<String> cells(String label) throws IOException {
      for (Element tr : element.select("tr")) {
        List<Element> cells = tr.select("> th, > td");
        if (!cells.isEmpty() && label.equals(cells.get(0).text().replace('’', '\'').trim())) {
          List<String> values = new ArrayList<>();
          for (Element c : cells.subList(1, cells.size())) {
            values.add(c.text().trim());
          }
          return values;
        }
      }
      throw new IOException("CWO foster care: row \"" + label + "\" not found in \"" + caption
          + "\" on " + url);
    }
  }
}
