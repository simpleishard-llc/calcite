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
package org.apache.calcite.adapter.govdata.housing;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code naic_homeowners_by_state}: the state totals of line 04
 * (Homeowners Multiple Peril) in the NAIC Market Share Reports for Property/Casualty Groups and
 * Companies.
 *
 * <p>The report gives, for each state, the industry's direct premiums written and earned (in
 * thousands of dollars) and the direct loss ratio. NAIC publishes only the latest edition at a
 * stable address and overwrites it each year, so the source URL is the latest edition and the
 * data year is read from the report's own heading. The 2021 edition stays at one more address
 * and is read too. Direct losses incurred are not printed; they are the loss ratio times direct
 * premiums earned, to the precision of the printed ratio.
 */
public class NaicHomeownersByStateProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(NaicHomeownersByStateProvider.class);

  private static final String TABLE = "naic_homeowners_by_state";
  private static final String EARLIER_EDITION =
      "https://content.naic.org/sites/default/files/MSR-PB%202021.pdf";
  /** 50 states, the District of Columbia and Puerto Rico always appear; others vary by year. */
  private static final int MIN_AREAS = 52;

  private static final Pattern EDITION_YEAR =
      Pattern.compile("^(20\\d{2}) Market Share Report - Total Premium$");
  private static final Pattern LINE_HEADING = Pattern.compile("^(\\d{2}(?:\\.\\d)?) - (.+)$");
  private static final Pattern STATE_NAME_ROW =
      Pattern.compile("^([A-Za-z][A-Za-z .]*?) 1 \\d+ \\S.*$");
  private static final Pattern TOTAL_ROW = Pattern.compile(
      "^\\*\\*STATE TOTAL\\*\\* (\\(?[\\d,]+\\)?) (\\(?[\\d,]+\\)?)\\s+(-?[\\d,.]+\\s*%|N/A)\\s+(?:-?[\\d,.]+\\s*%|N/A)\\s+100\\.00 %\\s+[\\d.]+ %\\s*$");

  /** name, USPS abbreviation, FIPS, geo level. */
  private static final String[][] AREAS = {
      {"Alabama", "AL", "01", "state"}, {"Alaska", "AK", "02", "state"},
      {"Arizona", "AZ", "04", "state"}, {"Arkansas", "AR", "05", "state"},
      {"California", "CA", "06", "state"}, {"Colorado", "CO", "08", "state"},
      {"Connecticut", "CT", "09", "state"}, {"Delaware", "DE", "10", "state"},
      {"District Of Columbia", "DC", "11", "state"}, {"Florida", "FL", "12", "state"},
      {"Georgia", "GA", "13", "state"}, {"Hawaii", "HI", "15", "state"},
      {"Idaho", "ID", "16", "state"}, {"Illinois", "IL", "17", "state"},
      {"Indiana", "IN", "18", "state"}, {"Iowa", "IA", "19", "state"},
      {"Kansas", "KS", "20", "state"}, {"Kentucky", "KY", "21", "state"},
      {"Louisiana", "LA", "22", "state"}, {"Maine", "ME", "23", "state"},
      {"Maryland", "MD", "24", "state"}, {"Massachusetts", "MA", "25", "state"},
      {"Michigan", "MI", "26", "state"}, {"Minnesota", "MN", "27", "state"},
      {"Mississippi", "MS", "28", "state"}, {"Missouri", "MO", "29", "state"},
      {"Montana", "MT", "30", "state"}, {"Nebraska", "NE", "31", "state"},
      {"Nevada", "NV", "32", "state"}, {"New Hampshire", "NH", "33", "state"},
      {"New Jersey", "NJ", "34", "state"}, {"New Mexico", "NM", "35", "state"},
      {"New York", "NY", "36", "state"}, {"North Carolina", "NC", "37", "state"},
      {"North Dakota", "ND", "38", "state"}, {"Ohio", "OH", "39", "state"},
      {"Oklahoma", "OK", "40", "state"}, {"Oregon", "OR", "41", "state"},
      {"Pennsylvania", "PA", "42", "state"}, {"Rhode Island", "RI", "44", "state"},
      {"South Carolina", "SC", "45", "state"}, {"South Dakota", "SD", "46", "state"},
      {"Tennessee", "TN", "47", "state"}, {"Texas", "TX", "48", "state"},
      {"Utah", "UT", "49", "state"}, {"Vermont", "VT", "50", "state"},
      {"Virginia", "VA", "51", "state"}, {"Washington", "WA", "53", "state"},
      {"West Virginia", "WV", "54", "state"}, {"Wisconsin", "WI", "55", "state"},
      {"Wyoming", "WY", "56", "state"},
      {"American Samoa", "AS", "60", "territory"}, {"Guam", "GU", "66", "territory"},
      {"Northern Mariana Islands", "MP", "69", "territory"},
      {"Puerto Rico", "PR", "72", "territory"}, {"Virgin Islands", "VI", "78", "territory"},
      {"Canada", null, null, "other"}, {"Aggregate Other Alien", null, null, "other"}};

  private static final Map<String, String[]> BY_NAME = new LinkedHashMap<String, String[]>();

  static {
    for (String[] area : AREAS) {
      BY_NAME.put(area[0].toUpperCase(Locale.ROOT), area);
    }
    BY_NAME.put("U.S. VIRGIN ISLANDS", BY_NAME.get("VIRGIN ISLANDS"));
    BY_NAME.put("N. MARIANA ISLANDS", BY_NAME.get("NORTHERN MARIANA ISLANDS"));
    BY_NAME.put("AGG. OTHER ALIEN", BY_NAME.get("AGGREGATE OTHER ALIEN"));
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    List<String> urls = new ArrayList<String>();
    urls.add(config.getSource().getUrl());
    urls.add(EARLIER_EDITION);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Map<Integer, String> seen = new LinkedHashMap<Integer, String>();
    for (String url : urls) {
      List<Map<String, Object>> parsed = parse(pdfText(url), url);
      int year = ((Integer) parsed.get(0).get("data_year")).intValue();
      if (seen.put(Integer.valueOf(year), url) != null) {
        // The same edition under two addresses is one edition.
        continue;
      }
      LOGGER.info("{}: {} edition gave {} rows from {}", TABLE, Integer.valueOf(year),
          Integer.valueOf(parsed.size()), url);
      rows.addAll(parsed);
    }
    return rows.iterator();
  }

  /** Parses the text of one edition; one row per area with a homeowners state total. */
  static List<Map<String, Object>> parse(String text, String url) throws IOException {
    String where = TABLE + ": " + url;
    Integer year = null;
    boolean homeowners = false;
    String area = null;
    Map<String, Map<String, Object>> rows = new LinkedHashMap<String, Map<String, Object>>();
    for (String raw : text.split("\\r?\\n")) {
      String line = raw.replace('\u00a0', ' ').replace('\u2010', '-').replace('\u2011', '-')
          .replaceAll("[ \\t]+", " ").trim();
      Matcher edition = EDITION_YEAR.matcher(line);
      if (edition.matches()) {
        Integer found = Integer.valueOf(edition.group(1));
        if (year != null && !year.equals(found)) {
          throw new IOException(where + " mixes editions " + year + " and " + found);
        }
        year = found;
        continue;
      }
      Matcher heading = LINE_HEADING.matcher(line);
      if (heading.matches()) {
        homeowners = "04".equals(heading.group(1));
        continue;
      }
      if (!homeowners) {
        continue;
      }
      Matcher first = STATE_NAME_ROW.matcher(line);
      if (first.matches() && BY_NAME.containsKey(first.group(1).toUpperCase(Locale.ROOT))) {
        area = first.group(1);
        continue;
      }
      if (line.startsWith("**STATE TOTAL**")) {
        Matcher total = TOTAL_ROW.matcher(line);
        if (!total.matches() || area == null || year == null) {
          throw new IOException(where + " has an unreadable state total (area " + area + "): " + line);
        }
        String[] info = BY_NAME.get(area.toUpperCase(Locale.ROOT));
        double written = thousands(total.group(1));
        double earned = thousands(total.group(2));
        String ratioText = total.group(3);
        Double ratio = null;
        Double incurred = null;
        if (!"N/A".equals(ratioText)) {
          ratio = Double.valueOf(ratioText.replace("%", "").replace(",", "").trim());
          incurred = Double.valueOf(Math.round(earned * ratio.doubleValue() / 100.0));
        }
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("data_year", year);
        row.put("geo_level", info[3]);
        row.put("state_fips", info[2]);
        row.put("state_abbr", info[1]);
        row.put("area_name", info[0]);
        row.put("direct_premiums_written", Double.valueOf(written));
        row.put("direct_premiums_earned", Double.valueOf(earned));
        row.put("direct_loss_ratio", ratio);
        row.put("direct_losses_incurred", incurred);
        row.put("source_url", url);
        if (rows.put(info[0], row) != null) {
          throw new IOException(where + " lists " + info[0] + " twice");
        }
        area = null;
      } else if (line.contains("STATE TOTAL")) {
        throw new IOException(where + " has an unreadable state total: " + line);
      }
    }
    if (year == null || rows.size() < MIN_AREAS) {
      throw new IOException(where + " gave " + rows.size() + " homeowners state totals for "
          + (year == null ? "no edition year" : "edition " + year));
    }
    return new ArrayList<Map<String, Object>>(rows.values());
  }

  /** A figure in thousands of dollars, negative when printed in parentheses, as dollars. */
  private static double thousands(String printed) {
    boolean negative = printed.startsWith("(");
    double value = Double.parseDouble(printed.replaceAll("[(),]", "")) * 1000.0;
    return negative ? -value : value;
  }

  private static String pdfText(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    int code = conn.getResponseCode();
    if (code != 200) {
      throw new IOException(TABLE + ": " + url + " returned HTTP " + code);
    }
    InputStream in = conn.getInputStream();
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
