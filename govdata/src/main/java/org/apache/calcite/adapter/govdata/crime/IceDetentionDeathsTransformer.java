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
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Builds {@code crime.ice_detention_deaths} from two ICE publications.
 *
 * <ul>
 * <li>The Detainee Death Reporting page (the configured source URL), FY2018 onward: one table row
 * per death with date, name and a link to the report PDF. Age, sex and citizenship are read from
 * the PDF. No report carries a labelled facility field, so the facility comes from the reviewed
 * list {@code crime/ice_death_report_facilities.json}; a report missing from it is loaded with
 * {@code facility_status = 'not_yet_reviewed'} and no facility.</li>
 * <li>The "List of Deaths in ICE Custody" PDF, FY2004 through 2017-06-05, parsed by
 * {@link IceDeathListParser}.</li>
 * </ul>
 */
public class IceDetentionDeathsTransformer implements ResponseTransformer {
  private static final Logger LOGGER =
      LoggerFactory.getLogger(IceDetentionDeathsTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  static final String LIST_URL =
      "https://www.ice.gov/doclib/foia/reports/detaineedeaths-2003-2017.pdf";
  private static final String FACILITIES = "/crime/ice_death_report_facilities.json";
  private static final long PAUSE_MILLIS = 500;

  private static final DateTimeFormatter PAGE_DATE =
      DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US);

  /** "• Age: 34", as printed in the labelled reports. */
  private static final Pattern LABEL_AGE = Pattern.compile("\\bAge\\s*:\\s*(\\d{1,3})\\b");
  private static final Pattern LABEL_SEX =
      Pattern.compile("\\b(?:Sex|Gender)\\s*:\\s*(Male|Female)\\b");
  private static final Pattern LABEL_CITIZENSHIP = Pattern.compile(
      "Country of Citizenship\\s*:\\s*([^•]+?)\\s*(?=•|Marital|Children|Immigration)");
  /** "a 43-year-old male citizen of Georgia, was ...", as written in the narrative reports. */
  private static final Pattern PROSE_AGE =
      Pattern.compile("\\b(\\d{1,3})\\s*-\\s*year\\s*-?\\s*old\\b");
  private static final Pattern PROSE_SEX =
      Pattern.compile("year\\s*-?\\s*old,?\\s+(male|female)\\b");
  private static final Pattern PROSE_CITIZENSHIP = Pattern.compile(
      "\\b(?:citizen|national)(?:\\s+and\\s+(?:citizen|national))?\\s+of\\s+(?:the\\s+)?"
          + "([A-Z][A-Za-z’' ]+?)(?=\\s*[,.;(]|\\s+(?:was|who|entered|and was)\\b)");

  @Override public String transform(String response, RequestContext context) {
    String pageUrl = context.getUrl();
    try {
      ArrayNode rows = MAPPER.createArrayNode();
      JsonNode facilities = loadFacilities();
      int unreviewed = 0;
      Document page = Jsoup.parse(response, pageUrl);
      for (Element tr : page.select("table tr")) {
        Elements cells = tr.select("td");
        if (cells.isEmpty()) {
          continue;
        }
        Element link = tr.selectFirst("a[href]");
        if (cells.size() < 2 || link == null) {
          throw new IOException("death table row without date, name and report link: "
              + tr.text());
        }
        // some links are plain http, which ice.gov answers with a redirect to https
        String url = link.absUrl("href").replaceFirst("^http://", "https://");
        LocalDate date = LocalDate.parse(clean(cells.get(0).text()), PAGE_DATE);
        ObjectNode row = rows.addObject();
        putDate(row, date);
        row.put("detainee_name", clean(cells.get(1).text()));
        readReport(row, url);
        String file = URLDecoder.decode(
            url.substring(url.lastIndexOf('/') + 1).replace("+", "%2B"), "UTF-8");
        JsonNode facility = facilities.get(file);
        if (facility == null) {
          unreviewed++;
          LOGGER.warn("ICE death report not in the reviewed facility list: {}", url);
        }
        row.put("facility_status",
            facility == null ? "not_yet_reviewed" : facility.get("status").asText());
        copy(row, "facility_name", facility, "name");
        copy(row, "facility_city", facility, "city");
        copy(row, "facility_state", facility, "state");
        copy(row, "facility_key", facility, "key");
        row.putNull("country_of_birth");
        row.putNull("death_location");
        row.putNull("cause_of_death");
        row.put("source_series", "detainee_death_report");
        row.put("report_url", url);
        Thread.sleep(PAUSE_MILLIS);
      }
      if (rows.size() == 0) {
        throw new IOException("no death rows found on " + pageUrl);
      }
      int reports = rows.size();
      IceDeathListParser.parse(IceSources.download(LIST_URL), LIST_URL, rows);
      LOGGER.info("ICE deaths: {} death reports ({} without a reviewed facility), {} list rows",
          reports, unreviewed, rows.size() - reports);
      return MAPPER.writeValueAsString(rows);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new RuntimeException("ICE deaths: interrupted", e);
    } catch (Exception e) {
      throw new RuntimeException("ICE deaths: failed to build rows from " + pageUrl, e);
    }
  }

  static void putDate(ObjectNode row, LocalDate date) {
    row.put("death_date", date.toString());
    row.put("fiscal_year", date.getMonthValue() >= 10 ? date.getYear() + 1 : date.getYear());
  }

  private static void readReport(ObjectNode row, String url) throws IOException {
    String text;
    try (PDDocument pdf = PDDocument.load(IceSources.download(url))) {
      PDFTextStripper stripper = new PDFTextStripper();
      stripper.setSortByPosition(true);
      text = clean(stripper.getText(pdf));
    }
    if (text.isEmpty()) {
      throw new IOException("death report has no text layer: " + url);
    }
    putDemographics(row, text);
  }

  /** Age, sex and citizenship; each is null when the report does not state it. */
  static void putDemographics(ObjectNode row, String text) {
    String age = first(text, LABEL_AGE, PROSE_AGE);
    if (age == null) {
      row.putNull("age");
    } else {
      row.put("age", Integer.parseInt(age));
    }
    String sex = first(text, LABEL_SEX, PROSE_SEX);
    row.put("sex", sex == null ? null
        : sex.substring(0, 1).toUpperCase(Locale.ROOT) + sex.substring(1).toLowerCase(Locale.ROOT));
    String country = first(text, LABEL_CITIZENSHIP, PROSE_CITIZENSHIP);
    row.put("country_of_citizenship",
        country == null ? null : country.replaceAll("[`.,;\\s]+$", ""));
  }

  private static String first(String text, Pattern... patterns) {
    for (Pattern pattern : patterns) {
      Matcher m = pattern.matcher(text);
      if (m.find()) {
        return m.group(1).trim();
      }
    }
    return null;
  }

  private static void copy(ObjectNode row, String column, JsonNode facility, String field) {
    JsonNode value = facility == null ? null : facility.get(field);
    row.put(column, value == null ? null : value.asText());
  }

  static JsonNode loadFacilities() throws IOException {
    try (InputStream in = IceDetentionDeathsTransformer.class.getResourceAsStream(FACILITIES)) {
      if (in == null) {
        throw new IOException("missing classpath resource " + FACILITIES);
      }
      return MAPPER.readTree(in).get("reports");
    }
  }

  static String clean(String s) {
    return s.replace(' ', ' ').replace("​", "").replaceAll("\\s+", " ").trim();
  }
}
