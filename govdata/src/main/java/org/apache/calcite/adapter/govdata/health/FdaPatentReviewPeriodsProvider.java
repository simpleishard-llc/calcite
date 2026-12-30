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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code fda_patent_review_periods}: FDA's "Determination of Regulatory Review
 * Period for Purposes of Patent Extension" notices in the Federal Register, one row per product
 * named in a notice published in the requested year.
 *
 * <p>Per year it lists the notices through the keyless Federal Register API
 * ({@code /api/v1/documents.json}, agency {@code food-and-drug-administration}, the notice title
 * as search term), reads each notice's text from the Federal Register's raw-text rendition and
 * parses the determination paragraph ("the applicable regulatory review period for X is N days.
 * Of this time, T days occurred during the testing phase ... while A days occurred during the
 * approval phase") and the numbered dates it was derived from. A notice that states no
 * determination keeps a row with {@code parse_status} saying so; a corrected notice, which
 * restates only the lengths, is a row of {@code notice_type} CORRECTION with no dates.
 */
public class FdaPatentReviewPeriodsProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(FdaPatentReviewPeriodsProvider.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String API = "https://www.federalregister.gov/api/v1/documents.json";
  private static final String TITLE = "Determination of Regulatory Review Period for Purposes of "
      + "Patent Extension";
  private static final int MAX_ATTEMPTS = 6;
  private static final long INITIAL_BACKOFF_MS = 2000;
  // The Federal Register answers HTTP 429 when two pipeline threads fetch at once, so the pacing
  // is shared by every provider instance in the process.
  private static final long REQUEST_INTERVAL_MS = 1000;
  private static final Object PACE = new Object();
  private static long lastRequestMs;
  private static final DateTimeFormatter LONG_DATE =
      DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US);

  private static final String MONTHS = "(?:January|February|March|April|May|June|July|August|"
      + "September|October|November|December)";
  private static final String DATE = "(" + MONTHS + " \\d{1,2}, \\d{4})";
  private static final Pattern DETERMINATION = Pattern.compile(
      "regulatory review period for ((?:(?!regulatory review period for ).)+?) is ([\\d,]+) days"
          + "\\.? Of this time, ([\\d,]+) days "
          + "(?:occurred )?during the testing phase of the regulatory review period, while "
          + "([\\d,]+) days (?:occurred )?during the approval phase");
  private static final Pattern DATE_ITEM = Pattern.compile(
      "\\b([1-3])\\. The date [^:]{0,500}?: (?:" + DATE + ")?");
  private static final Pattern APPLICATION = Pattern.compile(
      "\\((NDA|BLA|PMA|ANDA|NADA|ANADA|HDE)\\s*(?:No\\.\\s*)?([A-Z]?\\d[\\dA-Z\\-/]*)\\)");
  private static final Pattern PRODUCT_TYPE = Pattern.compile(
      "(human drug product|human biological product|animal drug product|medical device|device|"
          + "food additive|color additive)");

  private final HttpClient client = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(30)).followRedirects(HttpClient.Redirect.NORMAL).build();

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    int year = Integer.parseInt(variables.get("year"));
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    int page = 1;
    int totalPages = 1;
    int notices = 0;
    while (page <= totalPages) {
      JsonNode root = MAPPER.readTree(get(listUrl(year, page)));
      totalPages = root.path("total_pages").asInt(0);
      for (JsonNode doc : root.path("results")) {
        String documentNumber = required(doc, "document_number");
        String publicationDate = required(doc, "publication_date");
        String title = required(doc, "title");
        String textUrl = required(doc, "raw_text_url");
        notices++;
        rows.addAll(parseNotice(documentNumber, publicationDate, title, year,
            stripMarkup(get(textUrl)), textUrl));
      }
      page++;
    }
    LOGGER.info("fda_patent_review_periods: {} product rows from the {} notices of {}",
        rows.size(), notices, year);
    return rows.iterator();
  }

  private static String listUrl(int year, int page) throws IOException {
    String enc = "UTF-8";
    return API + "?conditions%5Bagencies%5D%5B%5D=food-and-drug-administration"
        + "&conditions%5Bterm%5D=" + URLEncoder.encode("\"" + TITLE + "\"", enc)
        + "&conditions%5Btype%5D%5B%5D=NOTICE"
        + "&conditions%5Bpublication_date%5D%5Byear%5D=" + year
        + "&order=oldest&per_page=1000&page=" + page
        + "&fields%5B%5D=document_number&fields%5B%5D=publication_date&fields%5B%5D=title"
        + "&fields%5B%5D=raw_text_url";
  }

  /** Parses one notice into one row per product it names; package-private for tests. */
  static List<Map<String, Object>> parseNotice(String documentNumber, String publicationDate,
      String title, int year, String text, String url) {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    boolean correction = title.contains("Correction") || title.contains("Correcting");
    Matcher determination = DETERMINATION.matcher(text);
    List<String[]> found = new ArrayList<String[]>();
    int firstEnd = -1;
    while (determination.find()) {
      if (firstEnd < 0) {
        firstEnd = determination.end();
      }
      found.add(new String[] {determination.group(1).trim(), determination.group(2),
          determination.group(3), determination.group(4)});
    }
    if (found.isEmpty()) {
      Map<String, Object> row = baseRow(documentNumber, publicationDate, year, url);
      row.put("notice_type", correction ? "CORRECTION" : "DETERMINATION");
      row.put("product_name", productFromTitle(title));
      row.put("parse_status", "NO_DETERMINATION_TEXT");
      rows.add(row);
      return rows;
    }
    for (String[] f : found) {
      Map<String, Object> row = baseRow(documentNumber, publicationDate, year, url);
      row.put("product_name", f[0]);
      row.put("total_review_days", number(f[1]));
      row.put("testing_phase_days", number(f[2]));
      row.put("approval_phase_days", number(f[3]));
      row.put("notice_type", correction ? "CORRECTION" : "DETERMINATION");
      row.put("parse_status", "OK");
      rows.add(row);
    }
    if (correction) {
      return rows;
    }
    if (rows.size() != 1) {
      // Several determinations in one notice share one dates block only when it is one product.
      for (Map<String, Object> row : rows) {
        row.put("parse_status", "MULTIPLE_PRODUCTS_IN_NOTICE");
      }
      return rows;
    }
    Map<String, Object> row = rows.get(0);
    String tail = text.substring(firstEnd);
    String[] dates = new String[4];
    Matcher item = DATE_ITEM.matcher(tail);
    while (item.find()) {
      dates[Integer.parseInt(item.group(1))] = item.group(2);
    }
    if (dates[2] == null || dates[3] == null) {
      row.put("parse_status", "DATES_NOT_FOUND");
      return rows;
    }
    row.put("ind_effective_date", dates[1] == null ? null : isoDate(dates[1]));
    row.put("submission_date", isoDate(dates[2]));
    row.put("approval_date", isoDate(dates[3]));
    String scope = tail.substring(0, Math.min(tail.length(), 3000));
    Matcher application = APPLICATION.matcher(scope);
    if (application.find()) {
      row.put("application_type", application.group(1));
      row.put("application_number", applicationNumber(application.group(1),
          application.group(2)));
    }
    Matcher type = PRODUCT_TYPE.matcher(scope);
    if (type.find()) {
      row.put("product_type", productType(type.group(1)));
    }
    return rows;
  }

  private static Map<String, Object> baseRow(String documentNumber, String publicationDate,
      int year, String url) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("document_number", documentNumber);
    row.put("publication_date", publicationDate);
    row.put("notice_url", url);
    row.put("year", Integer.valueOf(year));
    return row;
  }

  private static String productFromTitle(String title) {
    int i = title.indexOf("Extension");
    String rest = i < 0 ? title : title.substring(i + "Extension".length());
    return rest.replaceFirst("^[;:\\s-]+", "").trim();
  }

  private static String productType(String phrase) {
    switch (phrase) {
    case "human drug product":
      return "HUMAN_DRUG";
    case "human biological product":
      return "HUMAN_BIOLOGIC";
    case "animal drug product":
      return "ANIMAL_DRUG";
    case "food additive":
      return "FOOD_ADDITIVE";
    case "color additive":
      return "COLOR_ADDITIVE";
    default:
      return "MEDICAL_DEVICE";
    }
  }

  /** NDA/BLA/ANDA numbers in fda_drug_approvals form (NDA021395); PMA and others as written. */
  private static String applicationNumber(String type, String raw) {
    if ("NDA".equals(type) || "BLA".equals(type) || "ANDA".equals(type)) {
      String digits = raw.replaceAll("[/].*$", "").replace("-", "");
      StringBuilder padded = new StringBuilder(digits);
      while (padded.length() < 6) {
        padded.insert(0, '0');
      }
      return type + padded;
    }
    return raw;
  }

  private static String isoDate(String longDate) {
    return LocalDate.parse(longDate, LONG_DATE).toString();
  }

  private static Integer number(String digits) {
    return Integer.valueOf(digits.replace(",", ""));
  }

  private static String required(JsonNode node, String field) throws IOException {
    JsonNode v = node.get(field);
    if (v == null || v.isNull() || v.asText().isEmpty()) {
      throw new IOException("fda_patent_review_periods: Federal Register listing entry without "
          + field + ": " + node);
    }
    return v.asText();
  }

  /** Drops the HTML wrapper, page markers and line breaks of the raw-text rendition. */
  static String stripMarkup(String raw) {
    return raw.replaceAll("\\[\\[Page \\d+\\]\\]", " ").replaceAll("<[^>]+>", "")
        .replaceAll("\\s+", " ");
  }

  private String get(String url) throws IOException {
    long backoff = INITIAL_BACKOFF_MS;
    IOException last = null;
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      synchronized (PACE) {
        long wait = lastRequestMs + REQUEST_INTERVAL_MS - System.currentTimeMillis();
        if (wait > 0) {
          sleep(wait);
        }
        lastRequestMs = System.currentTimeMillis();
      }
      try {
        HttpResponse<String> response = client.send(
            HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(2)).GET().build(),
            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        int status = response.statusCode();
        if (status == 200 && !response.body().isEmpty()) {
          return response.body();
        }
        last = new IOException("fda_patent_review_periods: HTTP " + status + " ("
            + response.body().length() + " bytes) for " + url);
        if (status != 200 && status != 429 && status < 500) {
          throw last;
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("fda_patent_review_periods: interrupted fetching " + url, e);
      } catch (IOException e) {
        last = e;
      }
      if (attempt < MAX_ATTEMPTS) {
        LOGGER.warn("fda_patent_review_periods: attempt {} of {} failed: {}", attempt,
            MAX_ATTEMPTS, last.getMessage());
        sleep(backoff);
        backoff *= 2;
      }
    }
    throw last;
  }

  private static void sleep(long ms) throws IOException {
    try {
      Thread.sleep(ms);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("fda_patent_review_periods: interrupted", e);
    }
  }
}
