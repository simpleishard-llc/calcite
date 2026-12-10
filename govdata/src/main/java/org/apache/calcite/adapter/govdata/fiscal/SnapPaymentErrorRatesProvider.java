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

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code snap_payment_error_rates}: the USDA SNAP Quality Control payment
 * error rate charts, one PDF per federal fiscal year, FY2003 onward.
 *
 * <p>The error rate page links each chart by its fiscal year, so a new year needs no
 * configuration. Fiscal 2016, 2020 and 2021 have no published rates and the page links an
 * announcement instead; any other year without a PDF fails the run. A chart is one line per
 * state or territory (overpayment, underpayment and total error rate, in percent) and a national
 * line. Fiscal 2015 published only some states and no national rate.
 */
public class SnapPaymentErrorRatesProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(SnapPaymentErrorRatesProvider.class);

  private static final String TABLE = "snap_payment_error_rates";
  private static final int FIRST_YEAR = 2003;
  /** Years for which no rates were published. */
  private static final Set<Integer> UNPUBLISHED_YEARS =
      new HashSet<Integer>(Arrays.asList(2016, 2020, 2021));
  /** The one chart that lists only some states and no national rate. */
  private static final int PARTIAL_YEAR = 2015;
  /** 50 states, the District of Columbia, Guam and the Virgin Islands. */
  private static final int AREAS = 53;
  /** The total is published rounded on its own, so it can differ a little from the parts. */
  private static final double ROUNDING_TOLERANCE = 0.5;

  private static final Pattern YEAR_LINK = Pattern.compile("20\\d{2}");
  private static final Pattern RELEASE_LINK =
      Pattern.compile("FY\\s*(\\d{2}) Payment Error Rates");
  private static final Pattern CHART_YEAR =
      Pattern.compile("(?:FISCAL YEAR|FY)\\s*(20\\d{2})", Pattern.CASE_INSENSITIVE);
  /** A rate, optionally starred (corrected) and optionally followed by a "2/" footnote mark. */
  private static final String RATE = "\\*?(\\d{1,2}(?:\\.\\d+)?)(\\s+\\d/)?";
  private static final Pattern ROW = Pattern.compile(
      "^\\s*([A-Za-z][A-Za-z. ]*?)\\s+" + RATE + "\\s+" + RATE + "\\s+" + RATE + "\\s*$");
  private static final String ASSIGNED_FOOTNOTE = "Error rates were assigned";

  private static final String[][] STATES = {
      {"Alabama", "AL", "01"}, {"Alaska", "AK", "02"}, {"Arizona", "AZ", "04"},
      {"Arkansas", "AR", "05"}, {"California", "CA", "06"}, {"Colorado", "CO", "08"},
      {"Connecticut", "CT", "09"}, {"Delaware", "DE", "10"},
      {"District of Columbia", "DC", "11"}, {"Florida", "FL", "12"}, {"Georgia", "GA", "13"},
      {"Guam", "GU", "66"}, {"Hawaii", "HI", "15"}, {"Idaho", "ID", "16"},
      {"Illinois", "IL", "17"}, {"Indiana", "IN", "18"}, {"Iowa", "IA", "19"},
      {"Kansas", "KS", "20"}, {"Kentucky", "KY", "21"}, {"Louisiana", "LA", "22"},
      {"Maine", "ME", "23"}, {"Maryland", "MD", "24"}, {"Massachusetts", "MA", "25"},
      {"Michigan", "MI", "26"}, {"Minnesota", "MN", "27"}, {"Mississippi", "MS", "28"},
      {"Missouri", "MO", "29"}, {"Montana", "MT", "30"}, {"Nebraska", "NE", "31"},
      {"Nevada", "NV", "32"}, {"New Hampshire", "NH", "33"}, {"New Jersey", "NJ", "34"},
      {"New Mexico", "NM", "35"}, {"New York", "NY", "36"}, {"North Carolina", "NC", "37"},
      {"North Dakota", "ND", "38"}, {"Ohio", "OH", "39"}, {"Oklahoma", "OK", "40"},
      {"Oregon", "OR", "41"}, {"Pennsylvania", "PA", "42"}, {"Rhode Island", "RI", "44"},
      {"South Carolina", "SC", "45"}, {"South Dakota", "SD", "46"}, {"Tennessee", "TN", "47"},
      {"Texas", "TX", "48"}, {"Utah", "UT", "49"}, {"Vermont", "VT", "50"},
      {"Virgin Islands", "VI", "78"}, {"Virginia", "VA", "51"}, {"Washington", "WA", "53"},
      {"West Virginia", "WV", "54"}, {"Wisconsin", "WI", "55"}, {"Wyoming", "WY", "56"}};

  private static final Map<String, String[]> BY_NAME = new HashMap<String, String[]>();

  static {
    for (String[] state : STATES) {
      BY_NAME.put(state[0].toUpperCase(Locale.ROOT), state);
    }
    String[] dc = BY_NAME.get("DISTRICT OF COLUMBIA");
    BY_NAME.put("DIST. OF COL.", dc);
    BY_NAME.put("DIST. OF COLUMBIA", dc);
    BY_NAME.put("DIST.OF COLUMBIA", dc);
  }

  /** The labels the charts have used for the national line. */
  private static final Set<String> NATIONAL_LABELS =
      new HashSet<String>(Arrays.asList("TOTAL", "NATIONAL", "UNITED STATES"));

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String indexUrl = config.getSource().getUrl();
    String html;
    InputStream page = FiscalHttp.openGetWithRetry(indexUrl).getInputStream();
    try {
      html = FiscalHttp.readAll(page);
    } finally {
      page.close();
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (Map.Entry<Integer, String> chart : charts(html, indexUrl).entrySet()) {
      int year = chart.getKey().intValue();
      List<Map<String, Object>> parsed = parse(pdfText(chart.getValue()), year, chart.getValue());
      LOGGER.info("{}: FY{} gave {} rows from {}", TABLE, chart.getKey(),
          Integer.valueOf(parsed.size()), chart.getValue());
      rows.addAll(parsed);
    }
    return rows.iterator();
  }

  /** The chart PDF of every published fiscal year the error rate page links. */
  static Map<Integer, String> charts(String html, String baseUrl) throws IOException {
    Document doc = Jsoup.parse(html, baseUrl);
    Map<Integer, String> found = new TreeMap<Integer, String>();
    for (Element a : doc.select("a[href]")) {
      String text = a.text().replace(' ', ' ').trim();
      Matcher release = RELEASE_LINK.matcher(text);
      int year;
      if (YEAR_LINK.matcher(text).matches()) {
        year = Integer.parseInt(text);
      } else if (release.matches()) {
        year = 2000 + Integer.parseInt(release.group(1));
      } else {
        continue;
      }
      String url = a.absUrl("href");
      if (url.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
        found.put(Integer.valueOf(year), url);
      }
    }
    if (found.isEmpty()) {
      throw new IOException(TABLE + ": " + baseUrl + " links no error rate chart");
    }
    int latest = ((TreeMap<Integer, String>) found).lastKey().intValue();
    for (int year = FIRST_YEAR; year <= latest; year++) {
      if (!found.containsKey(year) && !UNPUBLISHED_YEARS.contains(year)) {
        throw new IOException(TABLE + ": " + baseUrl + " links no FY" + year + " chart PDF");
      }
    }
    return found;
  }

  /** Parses the text of one fiscal year's chart. */
  static List<Map<String, Object>> parse(String text, int fiscalYear, String url)
      throws IOException {
    String where = TABLE + ": FY" + fiscalYear + " chart " + url;
    Matcher chartYear = CHART_YEAR.matcher(text);
    if (!chartYear.find() || Integer.parseInt(chartYear.group(1)) != fiscalYear) {
      throw new IOException(where + " is not headed with that fiscal year");
    }
    boolean hasAssignedFootnote = text.contains(ASSIGNED_FOOTNOTE);
    Map<String, Map<String, Object>> rows = new LinkedHashMap<String, Map<String, Object>>();
    for (String raw : text.split("\\r?\\n")) {
      String line = raw.replace(' ', ' ').trim();
      Matcher m = ROW.matcher(line);
      if (!m.matches()) {
        // A state line this pattern cannot read would otherwise vanish from the table.
        if (startsWithAreaAndNumber(line)) {
          throw new IOException(where + " has an unreadable line: " + line);
        }
        continue;
      }
      String label = m.group(1).replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
      String[] state = BY_NAME.get(label);
      boolean national = NATIONAL_LABELS.contains(label);
      if (state == null && !national) {
        throw new IOException(where + " has an unknown area: " + line);
      }
      boolean assigned = m.group(3) != null || m.group(5) != null || m.group(7) != null;
      if (assigned && !hasAssignedFootnote) {
        throw new IOException(where + " has a footnote mark with an unknown meaning: " + line);
      }
      double over = Double.parseDouble(m.group(2));
      double under = Double.parseDouble(m.group(4));
      double total = Double.parseDouble(m.group(6));
      if (Math.abs(over + under - total) > ROUNDING_TOLERANCE) {
        throw new IOException(where + " rates do not add up: " + line);
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("fiscal_year", fiscalYear);
      row.put("geo_level", national ? "national" : "state");
      row.put("state_fips", national ? null : state[2]);
      row.put("state_abbr", national ? null : state[1]);
      row.put("state_name", national ? "United States" : state[0]);
      row.put("overpayment_rate", over);
      row.put("underpayment_rate", under);
      row.put("payment_error_rate", total);
      row.put("rate_assigned", assigned);
      row.put("source_url", url);
      if (rows.put(national ? "US" : state[1], row) != null) {
        throw new IOException(where + " lists an area twice: " + line);
      }
    }
    int states = rows.size() - (rows.containsKey("US") ? 1 : 0);
    if (fiscalYear == PARTIAL_YEAR ? states == 0 : states != AREAS || !rows.containsKey("US")) {
      throw new IOException(where + " gave " + states + " states and "
          + (rows.containsKey("US") ? "a" : "no") + " national line");
    }
    return new ArrayList<Map<String, Object>>(rows.values());
  }

  private static boolean startsWithAreaAndNumber(String line) {
    String upper = line.toUpperCase(Locale.ROOT);
    for (String name : BY_NAME.keySet()) {
      if (upper.startsWith(name + " ")
          && upper.substring(name.length()).trim().matches("^\\*?\\d.*")) {
        return true;
      }
    }
    return false;
  }

  private static String pdfText(String url) throws IOException {
    InputStream in = FiscalHttp.openGetWithRetry(url).getInputStream();
    try {
      PDDocument document = PDDocument.load(in);
      try {
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setSortByPosition(true);
        return stripper.getText(document);
      } finally {
        document.close();
      }
    } finally {
      in.close();
    }
  }
}
