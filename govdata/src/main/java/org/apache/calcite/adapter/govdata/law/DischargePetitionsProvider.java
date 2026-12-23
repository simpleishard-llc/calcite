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
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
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
 * DataProvider for {@code discharge_petitions} and {@code discharge_petition_signatures}: House
 * discharge petitions and the members who signed them, read from the House Clerk's discharge
 * petition pages (clerk.house.gov/DischargePetition), no key needed.
 *
 * <p>The Clerk lists petitions per Congress, 10 to a page, at
 * {@code /DischargePetition/DischargePetitions?Page=N&CongressNum=C} (105th Congress, 1997,
 * onward). From the 112th Congress each petition has its own page,
 * {@code /DischargePetition/<id>}, holding a signature table; earlier petitions link only to a
 * static scan on the Clerk's site, so they have a list row and no signatures. The {@code year}
 * dimension is the calendar year of the petition date; the Congress follows from it.
 *
 * <p>A page that does not have the expected shape throws: a changed page is a fault to fix, not
 * a petition to skip.
 */
public class DischargePetitionsProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(DischargePetitionsProvider.class);

  static final String PETITIONS = "discharge_petitions";
  static final String SIGNATURES = "discharge_petition_signatures";

  /** First Congress the Clerk's petition list covers (verified live 2026-12-23). */
  static final int FIRST_CONGRESS = 105;

  /** First Congress whose petitions have a page with a signature table (verified live). */
  static final int FIRST_DETAIL_CONGRESS = 112;

  /** Signatures needed to discharge a committee: a majority of the 435 seats. */
  static final int DISCHARGE_THRESHOLD = 218;

  private static final String SITE = "https://clerk.house.gov";
  private static final long REQUEST_PAUSE_MS = 500L;
  private static final int PAGE_SIZE = 10;
  private static final int FETCH_ATTEMPTS = 4;
  private static final String USER_AGENT = "Mozilla/5.0 (compatible; govdata-etl)";

  private static final DateTimeFormatter LONG_DATE =
      DateTimeFormatter.ofPattern("MMMM d, uuuu", Locale.US);
  private static final DateTimeFormatter SIGNED_DATE =
      DateTimeFormatter.ofPattern("MM/dd/uuuu", Locale.US);
  private static final Pattern ORDINAL = Pattern.compile("(\\d+)(st|nd|rd|th)\\b");
  private static final Pattern RESULTS = Pattern.compile("of (\\d+) Results");
  private static final Pattern PETITION_NUMBER = Pattern.compile("Discharge Petition No\\. (\\d+)");
  private static final Pattern COMMITTEE =
      Pattern.compile("discharge the\\s+(.+?)\\s+from the consideration", Pattern.DOTALL);
  private static final Pattern BIOGUIDE = Pattern.compile("/Members/([A-Z]\\d{6})");
  private static final Pattern DETAIL_ID = Pattern.compile("^/DischargePetition/(\\d{8,10})(?:\\?.*)?$");

  /** One petition as the list shows it. */
  static final class Petition {
    int congress;
    int number;
    String description;
    String billNumber;
    String billUrl;
    LocalDate petitionDate;
    LocalDate referralDate;
    String sponsorName;
    String sponsorBioguideId;
    /** Id in the Clerk's detail URL; null when the petition has no page of its own. */
    String detailId;
    String petitionUrl;
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String table = config.getName();
    if (!PETITIONS.equals(table) && !SIGNATURES.equals(table)) {
      throw new IOException("DischargePetitionsProvider does not serve table '" + table + "'");
    }
    String yearText = variables.get("year");
    if (yearText == null || yearText.isEmpty()) {
      throw new IOException(table + ": the 'year' dimension is required");
    }
    int year = Integer.parseInt(yearText);
    int congress = MemberRollCallVotesProvider.congressOf(year);
    if (congress < FIRST_CONGRESS) {
      throw new IOException(table + ": the Clerk's petition list starts with the "
          + FIRST_CONGRESS + "th Congress (requested " + year + ")");
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (Petition p : listCongress(congress)) {
      if (p.petitionDate.getYear() != year) {
        continue;
      }
      List<Map<String, Object>> signatures = null;
      String committee = committeeOf(p.description);
      if (p.detailId != null) {
        Document detail = load(SITE + "/DischargePetition/" + p.detailId);
        String named = committeeOf(detail.text());
        if (named != null) {
          committee = named;
        }
        signatures = parseSignatures(detail);
        if (signatures.isEmpty()) {
          throw new IOException(p.petitionUrl + ": petition page has no signatures; the page"
              + " changed shape");
        }
      }
      if (PETITIONS.equals(table)) {
        rows.add(petitionRow(p, signatures, committee));
      } else if (signatures != null) {
        for (Map<String, Object> s : signatures) {
          Map<String, Object> row = new LinkedHashMap<String, Object>();
          row.put("congress", p.congress);
          row.put("petition_number", p.number);
          row.putAll(s);
          rows.add(row);
        }
      }
    }
    LOGGER.info("{}: {} (Congress {}) {} rows", table, year, congress, rows.size());
    return rows.iterator();
  }

  static Map<String, Object> petitionRow(Petition p, List<Map<String, Object>> signatures,
      String committee) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("congress", p.congress);
    row.put("petition_number", p.number);
    row.put("description", p.description);
    row.put("committee", committee);
    row.put("bill_number", p.billNumber);
    row.put("bill_url", p.billUrl);
    row.put("petition_date", p.petitionDate.toString());
    row.put("referral_date", p.referralDate == null ? null : p.referralDate.toString());
    row.put("sponsor_name", p.sponsorName);
    row.put("sponsor_bioguide_id", p.sponsorBioguideId);
    row.put("signature_count", signatures == null ? null : Integer.valueOf(signatures.size()));
    row.put("reached_threshold",
        signatures == null ? null : Boolean.valueOf(signatures.size() >= DISCHARGE_THRESHOLD));
    row.put("petition_url", p.petitionUrl);
    return row;
  }

  /** The committee a petition would discharge, from the petition's own text; null when unnamed. */
  static String committeeOf(String description) {
    if (description == null) {
      return null;
    }
    Matcher m = COMMITTEE.matcher(description);
    if (m.find()) {
      return m.group(1).replaceAll("\\s+", " ").trim();
    }
    Matcher old = Pattern.compile("^(?:The )?(Committee on [^,]+?) from the consideration",
        Pattern.CASE_INSENSITIVE).matcher(description.trim());
    return old.find() ? old.group(1) : null;
  }

  /** All petitions the Clerk lists for one Congress, every page. */
  private List<Petition> listCongress(int congress) throws IOException {
    List<Petition> all = new ArrayList<Petition>();
    int total = -1;
    for (int page = 1; total < 0 || all.size() < total; page++) {
      Document doc = load(SITE + "/DischargePetition/DischargePetitions?Page=" + page
          + "&CongressNum=" + congress);
      List<Petition> onPage = parseList(doc, congress);
      Matcher m = RESULTS.matcher(doc.text());
      if (!m.find()) {
        if (page == 1 && onPage.isEmpty()) {
          return all;
        }
        throw new IOException("Congress " + congress + " page " + page
            + ": no 'of N Results' count; the list page changed shape");
      }
      total = Integer.parseInt(m.group(1));
      if (onPage.isEmpty() || page > total / PAGE_SIZE + 2) {
        throw new IOException("Congress " + congress + " page " + page + ": expected " + total
            + " petitions, have " + all.size() + " and the page lists none");
      }
      all.addAll(onPage);
    }
    return all;
  }

  /** Parses one list page into petitions. */
  static List<Petition> parseList(Document doc, int congress) throws IOException {
    List<Petition> out = new ArrayList<Petition>();
    for (Element row : doc.select("div.discharge-petition-result")) {
      Petition p = new Petition();
      p.congress = congress;
      Matcher n = PETITION_NUMBER.matcher(row.text());
      if (!n.find()) {
        throw new IOException("Congress " + congress + ": petition row without a number");
      }
      p.number = Integer.parseInt(n.group(1));
      p.description = labelled(row, "Description:");
      p.billNumber = labelled(row, "Bill Number:");
      Element billLink = row.selectFirst("a[aria-label^=Bill Number]");
      p.billUrl = billLink == null ? null : billLink.attr("href");
      String petitionDate = labelled(row, "Petition Date:");
      if (petitionDate == null) {
        throw new IOException("Congress " + congress + " petition " + p.number
            + ": no petition date");
      }
      p.petitionDate = parseLongDate(petitionDate);
      String referral = labelled(row, "Referral Date:");
      p.referralDate = referral == null ? null : parseLongDate(referral);
      p.sponsorName = labelled(row, "Sponsor:");
      Element sponsorLink = row.selectFirst("a[href^=/Members/]");
      if (sponsorLink != null) {
        Matcher b = BIOGUIDE.matcher(sponsorLink.attr("href"));
        p.sponsorBioguideId = b.find() ? b.group(1) : null;
      }
      for (Element a : row.select("a[href^=/DischargePetition/]")) {
        Matcher d = DETAIL_ID.matcher(a.attr("href"));
        if (d.matches()) {
          p.detailId = d.group(1);
          p.petitionUrl = SITE + "/DischargePetition/" + p.detailId;
          break;
        }
      }
      if (p.petitionUrl == null) {
        Element view = row.selectFirst("a:containsOwn(View Petition)");
        p.petitionUrl = view == null ? null : view.attr("href");
      }
      out.add(p);
    }
    return out;
  }

  /** The text of the {@code <p>} that holds a label, minus the label; null when empty. */
  private static String labelled(Element row, String label) {
    for (Element l : row.select("label")) {
      if (label.equals(l.text().trim())) {
        Element p = l.parent();
        String text = p.text().replace(l.text(), "").replaceAll("\\s+", " ").trim();
        return text.isEmpty() ? null : text;
      }
    }
    return null;
  }

  static LocalDate parseLongDate(String text) throws IOException {
    String plain = ORDINAL.matcher(text.trim()).replaceAll("$1");
    try {
      return LocalDate.parse(plain, LONG_DATE);
    } catch (java.time.format.DateTimeParseException e) {
      throw new IOException("Unparseable Clerk date '" + text + "'", e);
    }
  }

  /** Parses a petition page's signature table, one map per signature. */
  static List<Map<String, Object>> parseSignatures(Document doc) throws IOException {
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    for (Element tr : doc.select("table#signatures-table tbody tr:not(#nomatch)")) {
      Elements td = tr.select("td");
      if (td.size() < 8) {
        throw new IOException("Signature row with " + td.size() + " cells; the page changed shape");
      }
      Map<String, Object> s = new LinkedHashMap<String, Object>();
      s.put("signature_number", Integer.valueOf(td.get(0).text().replace(".", "").trim()));
      Element link = td.get(1).selectFirst("a[href^=/Members/]");
      String bioguide = null;
      if (link != null) {
        Matcher b = BIOGUIDE.matcher(link.attr("href"));
        bioguide = b.find() ? b.group(1) : null;
      }
      s.put("bioguide_id", bioguide);
      s.put("member_name", td.get(2).text().trim());
      s.put("state", td.get(3).text().trim());
      s.put("state_code", td.get(4).text().trim());
      String district = td.get(5).text().trim();
      s.put("district", district.isEmpty() ? null : district);
      s.put("party", td.get(6).text().trim());
      Element hidden = td.get(7).selectFirst("span");
      if (hidden == null) {
        throw new IOException("Signature row without a machine-readable date");
      }
      s.put("signed_date",
          LocalDate.parse(hidden.text().trim().split(" ")[0], SIGNED_DATE).toString());
      out.add(s);
    }
    return out;
  }

  private Document load(String url) throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= FETCH_ATTEMPTS; attempt++) {
      try {
        Thread.sleep(REQUEST_PAUSE_MS * attempt);
      } catch (InterruptedException ie) {
        Thread.currentThread().interrupt();
        throw new IOException("Interrupted before requesting " + url, ie);
      }
      HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
      try {
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setConnectTimeout(30000);
        conn.setReadTimeout(60000);
        int status = conn.getResponseCode();
        if (status != HttpURLConnection.HTTP_OK) {
          last = new IOException("HTTP " + status + " from " + url);
          if (status == HttpURLConnection.HTTP_NOT_FOUND) {
            throw last;
          }
          continue;
        }
        try (InputStream in = conn.getInputStream()) {
          return Jsoup.parse(in, StandardCharsets.UTF_8.name(), SITE);
        }
      } catch (java.net.SocketException | java.net.SocketTimeoutException e) {
        last = e;
      } finally {
        conn.disconnect();
      }
    }
    throw new IOException("Failed after " + FETCH_ATTEMPTS + " attempts: " + url, last);
  }
}
