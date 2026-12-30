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
package org.apache.calcite.adapter.govdata.edu;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses NCES Digest of Education Statistics table 211.60 (estimated average annual salary of
 * teachers in public elementary and secondary schools, by state) into one row per
 * (state, school year).
 *
 * <p>Each Digest edition republishes the table for "selected" school years only (1969-70,
 * 1979-80, 1989-90, 1999-2000, 2009-10 and the three most recent years) and revises earlier
 * figures, so the state-by-year series is assembled from every edition from 2017 through 2022.
 * Editions are visited oldest to newest and a later edition overwrites an earlier one for the same
 * (state, school year). NCES did not publish the table in the 2023 and later editions (HTTP 404,
 * verified 2026-12-02), so 2021-22 is the last school year it carries; the source of the figures is
 * the National Education Association's Estimates of School Statistics.
 *
 * <p>Layout (identical across the six editions, verified 2026-12-02): the header row of
 * school-year labels lists the current-dollar years, then the same years again for constant
 * dollars, then percent-change columns. Only the current-dollar block is emitted, because the
 * constant-dollar base year differs per edition. The source URL is the newest edition; the older
 * editions are downloaded here by substituting the edition into the URL.
 */
public class TeacherSalariesTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Editions to merge, oldest first; the last one is the URL the pipeline fetches. */
  private static final int[] EDITIONS = {2017, 2018, 2019, 2020, 2021, 2022};

  private static final Pattern EDITION_IN_URL = Pattern.compile("d(\\d{2})/tables/dt(\\d{2})_");
  private static final Pattern YEAR_LABEL = Pattern.compile("^(\\d{4})-(\\d{2}|\\d{4})$");
  private static final Pattern NUMBER = Pattern.compile("^\\$?([0-9][0-9,]*)$");

  private static final Map<String, Integer> STATE_FIPS = buildStateFips();

  @Override public String transform(String response, RequestContext context) {
    String url = context.getUrl();
    Matcher m = EDITION_IN_URL.matcher(url);
    if (!m.find() || !m.group(1).equals(m.group(2))
        || 2000 + Integer.parseInt(m.group(1)) != EDITIONS[EDITIONS.length - 1]) {
      throw new IllegalStateException("teacher_salaries: source url " + url
          + " is not the " + EDITIONS[EDITIONS.length - 1] + " edition of table 211.60");
    }
    // key: state|schoolYear -> row; LinkedHashMap keeps first-seen order, later editions replace.
    Map<String, ObjectNode> merged = new LinkedHashMap<String, ObjectNode>();
    try {
      for (int edition : EDITIONS) {
        String html = edition == EDITIONS[EDITIONS.length - 1] ? response
            : download(m.replaceFirst("d" + twoDigits(edition) + "/tables/dt" + twoDigits(edition)
                + "_"));
        for (ObjectNode row : parse(html, edition)) {
          merged.put(row.get("state_name").asText() + "|" + row.get("school_year").asText(), row);
        }
      }
    } catch (IOException e) {
      throw new RuntimeException("teacher_salaries: failed to download table 211.60", e);
    }
    ArrayNode out = MAPPER.createArrayNode();
    for (ObjectNode row : merged.values()) {
      out.add(row);
    }
    return out.toString();
  }

  private static String twoDigits(int edition) {
    return String.valueOf(edition % 100);
  }

  /** Parses one edition's table into rows, failing loudly if the layout is not as expected. */
  static List<ObjectNode> parse(String html, int edition) {
    Document doc = Jsoup.parse(html);
    List<String> years = null;
    List<ObjectNode> rows = new ArrayList<ObjectNode>();
    Map<String, Boolean> seen = new HashMap<String, Boolean>();
    for (Element tr : doc.select("tr")) {
      List<String> cells = new ArrayList<String>();
      for (Element c : tr.select("th, td")) {
        // A label such as "1999-<br />2000" reads back as "1999- 2000"; rejoin it.
        cells.add(c.text().replace('\u00a0', ' ').trim().replaceAll("(\\d)-\\s+(\\d)", "$1-$2"));
      }
      if (years == null) {
        List<String> labels = new ArrayList<String>();
        for (String c : cells) {
          if (YEAR_LABEL.matcher(c).matches()) {
            labels.add(c);
          }
        }
        if (labels.size() >= 2) {
          if (labels.size() % 2 != 0) {
            throw new IllegalStateException("teacher_salaries " + edition
                + ": odd number of year headers " + labels);
          }
          years = labels.subList(0, labels.size() / 2);
          if (!years.equals(labels.subList(labels.size() / 2, labels.size()))) {
            throw new IllegalStateException("teacher_salaries " + edition
                + ": current and constant dollar year headers differ " + labels);
          }
        }
        continue;
      }
      if (cells.size() < 1 + 2 * years.size()) {
        continue;
      }
      String name = stateName(cells.get(0));
      if (name == null) {
        continue;
      }
      for (int i = 0; i < years.size(); i++) {
        Matcher n = NUMBER.matcher(cells.get(1 + i));
        if (!n.matches()) {
          throw new IllegalStateException("teacher_salaries " + edition + ": " + name + " "
              + years.get(i) + " is not a dollar amount: '" + cells.get(1 + i) + "'");
        }
        ObjectNode row = MAPPER.createObjectNode();
        row.put("state_name", name);
        if (STATE_FIPS.containsKey(name)) {
          row.put("state_fips", STATE_FIPS.get(name));
          row.put("geo_level", "state");
        } else {
          row.putNull("state_fips");
          row.put("geo_level", "national");
        }
        Matcher y = YEAR_LABEL.matcher(years.get(i));
        y.matches();
        int start = Integer.parseInt(y.group(1));
        String endPart = y.group(2);
        int end = endPart.length() == 4 ? Integer.parseInt(endPart)
            : (start / 100) * 100 + Integer.parseInt(endPart);
        if (end == start / 100 * 100 && endPart.length() == 2 && Integer.parseInt(endPart) < start % 100) {
          end += 100;
        }
        row.put("school_year", years.get(i));
        row.put("school_year_end", end);
        row.put("avg_salary_current_usd", Long.parseLong(n.group(1).replace(",", "")));
        row.put("source_edition", edition);
        row.put("type", "teacher_salaries");
        rows.add(row);
      }
      seen.put(name, Boolean.TRUE);
    }
    if (years == null) {
      throw new IllegalStateException("teacher_salaries " + edition + ": year header row not found");
    }
    if (seen.size() != 52) {
      throw new IllegalStateException("teacher_salaries " + edition + ": expected 52 rows"
          + " (50 states, DC, United States) but parsed " + seen.size());
    }
    return rows;
  }

  /** Returns the canonical jurisdiction name, or null when the row is not a data row. */
  private static String stateName(String cell) {
    if ("United States".equals(cell) || STATE_FIPS.containsKey(cell)) {
      return cell;
    }
    // Editions before 2021 split the name over two rows; the numbers sit on the second one.
    if ("Columbia".equals(cell)) {
      return "District of Columbia";
    }
    return null;
  }

  private static String download(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    try (InputStream is = conn.getInputStream()) {
      byte[] buf = new byte[8192];
      ByteArrayOutputStream bos = new ByteArrayOutputStream();
      int n;
      while ((n = is.read(buf)) > 0) {
        bos.write(buf, 0, n);
      }
      return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }
  }

  private static Map<String, Integer> buildStateFips() {
    String[] names = {"Alabama", "Alaska", "Arizona", "Arkansas", "California", "Colorado",
        "Connecticut", "Delaware", "District of Columbia", "Florida", "Georgia", "Hawaii", "Idaho",
        "Illinois", "Indiana", "Iowa", "Kansas", "Kentucky", "Louisiana", "Maine", "Maryland",
        "Massachusetts", "Michigan", "Minnesota", "Mississippi", "Missouri", "Montana", "Nebraska",
        "Nevada", "New Hampshire", "New Jersey", "New Mexico", "New York", "North Carolina",
        "North Dakota", "Ohio", "Oklahoma", "Oregon", "Pennsylvania", "Rhode Island",
        "South Carolina", "South Dakota", "Tennessee", "Texas", "Utah", "Vermont", "Virginia",
        "Washington", "West Virginia", "Wisconsin", "Wyoming"};
    int[] fips = {1, 2, 4, 5, 6, 8, 9, 10, 11, 12, 13, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25,
        26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39, 40, 41, 42, 44, 45, 46, 47, 48, 49,
        50, 51, 53, 54, 55, 56};
    Map<String, Integer> m = new HashMap<String, Integer>();
    for (int i = 0; i < names.length; i++) {
      m.put(names[i], fips[i]);
    }
    return m;
  }
}
