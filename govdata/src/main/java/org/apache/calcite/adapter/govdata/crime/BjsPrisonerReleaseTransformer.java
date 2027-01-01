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
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Builds {@code crime.bjs_prisoners_release} from the table zips of the BJS annual report
 * "Prisoners in YYYY - Statistical Tables". The configured source URL is the series list page;
 * every edition from {@link #FIRST_EDITION} on that it links is downloaded.
 *
 * <p>An edition tabulates its own year and the year before. Editions are applied oldest first,
 * so a year's values are the newest (revised) ones published. Facility capacity (table 21) is
 * printed for the edition year only and so comes from that year's own edition.
 */
public class BjsPrisonerReleaseTransformer implements ResponseTransformer {
  private static final Logger LOGGER =
      LoggerFactory.getLogger(BjsPrisonerReleaseTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** The first edition of the table layout parsed here; earlier years are in the NPS series. */
  static final int FIRST_EDITION = 2022;

  private static final Pattern EDITION_LINK = Pattern.compile(
      "href=\"(/library/publications/prisoners-(20\\d{2})-statistical-tables)\"");
  private static final Pattern ZIP_LINK = Pattern.compile("href=\"(/[^\"]+\\.zip)\"");
  private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?");
  private static final Charset CSV_CHARSET = Charset.forName("windows-1252");

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      throw new IllegalStateException("BJS prisoners: empty response for " + context.getUrl());
    }
    TreeMap<Integer, String> editions = editions(response);
    if (!editions.containsKey(FIRST_EDITION)) {
      throw new IllegalStateException("BJS prisoners: no " + FIRST_EDITION
          + " edition linked from " + context.getUrl());
    }
    Map<String, ObjectNode> rows = new LinkedHashMap<>();
    URI base = URI.create(context.getUrl());
    try {
      for (Map.Entry<Integer, String> edition : editions.entrySet()) {
        URI page = base.resolve(edition.getValue());
        String html = new String(download(page.toString()), CSV_CHARSET);
        Matcher zip = ZIP_LINK.matcher(html);
        if (!zip.find()) {
          throw new IllegalStateException("BJS prisoners: no table zip linked from " + page);
        }
        String zipUrl = page.resolve(zip.group(1)).toString();
        LOGGER.info("BJS prisoners: edition {} from {}", edition.getKey(), zipUrl);
        addEdition(rows, edition.getKey(), unzip(download(zipUrl)));
      }
    } catch (IOException e) {
      throw new IllegalStateException("BJS prisoners: download failed", e);
    }
    ArrayNode out = MAPPER.createArrayNode();
    for (ObjectNode row : rows.values()) {
      out.add(row);
    }
    return out.toString();
  }

  /** Edition year to publication page path, for editions from {@link #FIRST_EDITION}. */
  static TreeMap<Integer, String> editions(String listHtml) {
    TreeMap<Integer, String> out = new TreeMap<>();
    Matcher m = EDITION_LINK.matcher(listHtml);
    while (m.find()) {
      int year = Integer.parseInt(m.group(2));
      if (year >= FIRST_EDITION) {
        out.put(year, m.group(1));
      }
    }
    return out;
  }

  /** Merges one edition's tables, keyed by lower-case file name, into {@code rows}. */
  static void addEdition(Map<String, ObjectNode> rows, int edition, Map<String, String> files) {
    // Table 2: total prisoners under jurisdiction, and table 4: those sentenced to over a year.
    addBySex(rows, edition, files, 2, "sex and jurisdiction", "jurisdiction_population");
    addBySex(rows, edition, files, 4, "Sentenced prisoners", "sentenced_population");
    addRates(rows, edition, files);
    addPairs(rows, edition, files, 8, "Admissions", new String[] {
        "admissions", null, "new_court_commitments", "supervision_violation_admissions"}, 8);
    addPairs(rows, edition, files, 9, "Releases", new String[] {
        "releases", null, "unconditional_releases", "conditional_releases", "deaths"}, 10);
    addHeldElsewhere(rows, edition, files);
    addCapacity(rows, edition, files);
  }

  private static void addBySex(Map<String, ObjectNode> rows, int edition,
      Map<String, String> files, int table, String title, String column) {
    for (Record r : records(files, edition, table, title)) {
      List<String> v = r.values(9, 14);
      for (int y = 0; y < 2; y++) {
        for (int sex = 0; sex < 3; sex++) {
          put(row(rows, edition - 1 + y, r.name, sex, edition), column, v.get(y * 3 + sex));
        }
      }
    }
  }

  private static void addRates(Map<String, ObjectNode> rows, int edition,
      Map<String, String> files) {
    for (Record r : records(files, edition, 7, "Imprisonment rates")) {
      List<String> v = r.values(8, 8);
      for (int y = 0; y < 2; y++) {
        for (int sex = 0; sex < 3; sex++) {
          put(row(rows, edition - 1 + y, r.name, sex, edition), "imprisonment_rate",
              v.get(y * 4 + sex));
        }
        put(row(rows, edition - 1 + y, r.name, 0, edition), "adult_imprisonment_rate",
            v.get(y * 4 + 3));
      }
    }
  }

  /**
   * Tables 8 and 9: {previous total, total, change, percent change}, then a (previous, current)
   * pair per remaining column. A null column name marks the change pair.
   */
  private static void addPairs(Map<String, ObjectNode> rows, int edition,
      Map<String, String> files, int table, String title, String[] columns, int width) {
    for (Record r : records(files, edition, table, title)) {
      List<String> v = r.values(width, width);
      for (int c = 0; c < columns.length; c++) {
        if (columns[c] == null) {
          continue;
        }
        for (int y = 0; y < 2; y++) {
          put(row(rows, edition - 1 + y, r.name, 0, edition), columns[c], v.get(c * 2 + y));
        }
      }
    }
  }

  /** Table 14: five private-prison cells, then five local-jail cells. */
  private static void addHeldElsewhere(Map<String, ObjectNode> rows, int edition,
      Map<String, String> files) {
    for (Record r : records(files, edition, 14, "private prisons or local jails")) {
      List<String> v = r.values(10, 10);
      for (int y = 0; y < 2; y++) {
        ObjectNode row = row(rows, edition - 1 + y, r.name, 0, edition);
        put(row, "private_prison_population", v.get(y));
        put(row, "local_jail_population", v.get(5 + y));
      }
    }
  }

  /** Table 21: rated, operational and design capacity and custody count, in columns 3 to 6. */
  private static void addCapacity(Map<String, ObjectNode> rows, int edition,
      Map<String, String> files) {
    String[] columns = {"rated_capacity", "operational_capacity", "design_capacity",
        "capacity_custody_population"};
    for (Record r : records(files, edition, 21, "capacity")) {
      for (int c = 0; c < columns.length; c++) {
        put(row(rows, edition, r.name, 0, edition), columns[c], r.cells.get(2 + c));
      }
    }
  }

  /** A data row of a table: the jurisdiction name and the row's cells. */
  static final class Record {
    final String name;
    final List<String> cells;

    Record(String name, List<String> cells) {
      this.name = name;
      this.cells = cells;
    }

    /** The non-empty, non-percent-sign cells after the name; the count must be in range. */
    List<String> values(int min, int max) {
      List<String> out = new ArrayList<>();
      for (int i = 2; i < cells.size(); i++) {
        String c = cells.get(i).trim();
        if (!c.isEmpty() && !"%".equals(c)) {
          out.add(c);
        }
      }
      if (out.size() < min || out.size() > max) {
        throw new IllegalStateException("BJS prisoners: " + out.size() + " values for '" + name
            + "', expected " + min + " to " + max + ": " + cells);
      }
      return out;
    }
  }

  /**
   * The jurisdiction rows of table {@code table}, after checking its title. Data runs from the
   * national row (table 21 has none and starts at the federal row) to the "Note" line.
   */
  static List<Record> records(Map<String, String> files, int edition, int table, String title) {
    String file = String.format(Locale.ROOT, "p%02dstt%02d.csv", edition % 100, table);
    String csv = files.get(file);
    if (csv == null) {
      throw new IllegalStateException("BJS prisoners: " + file + " not in the " + edition
          + " zip");
    }
    String firstRow = table == 21 ? "Federal" : "U.S. total";
    boolean titled = false;
    boolean started = false;
    List<Record> out = new ArrayList<>();
    for (List<String> cells : VeraJailPopulationTransformer.parseCsv(csv)) {
      String first = cells.isEmpty() ? "" : cells.get(0).trim();
      if (first.startsWith("Table " + table + ".") && first.contains(title)) {
        titled = true;
      }
      if (started && first.startsWith("Note")) {
        break;
      }
      // A name sits in the first column for aggregates and in the second for states.
      if (cells.size() < 6) {
        continue;
      }
      String name = first.isEmpty() ? cells.get(1).trim() : first;
      int footnote = name.indexOf('/');
      if (footnote >= 0) {
        name = name.substring(0, footnote);
      }
      started = started || firstRow.equals(name);
      // Table 21 has a "State" heading row with no values above the states.
      if (started && !name.isEmpty() && !(table == 21 && "State".equals(name))) {
        out.add(new Record(name, cells));
      }
    }
    if (!titled || out.size() < 50) {
      throw new IllegalStateException("BJS prisoners: " + file + " is not the expected table '"
          + title + "' (title found: " + titled + ", rows: " + out.size() + ")");
    }
    return out;
  }

  private static ObjectNode row(Map<String, ObjectNode> rows, int year, String name, int sex,
      int edition) {
    String level = "U.S. total".equals(name) ? "us_total"
        : "Federal".equals(name) ? "federal" : "State".equals(name) ? "all_states" : "state";
    String abbr = "state".equals(level) ? BjsPrisonerSources.stateAbbr(name) : null;
    String key = year + "|" + level + "|" + abbr + "|" + sex;
    ObjectNode row = rows.get(key);
    if (row == null) {
      row = MAPPER.createObjectNode();
      row.put("year", year);
      BjsPrisonerSources.putJurisdiction(row, level, abbr);
      row.put("sex", BjsPrisonerSources.SEXES[sex]);
      rows.put(key, row);
    }
    row.put("report_year", edition);
    return row;
  }

  /** Stores a table cell; BJS's not-reported and not-applicable marks become null. */
  private static void put(ObjectNode row, String column, String cell) {
    String v = cell.trim().replace(",", "");
    if (!NUMBER.matcher(v).matches()) {
      row.putNull(column);
    } else if (v.indexOf('.') >= 0) {
      row.put(column, Double.parseDouble(v));
    } else {
      row.put(column, Long.parseLong(v));
    }
  }

  static Map<String, String> unzip(byte[] zip) throws IOException {
    Map<String, String> out = new HashMap<>();
    try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
      ZipEntry entry = in.getNextEntry();
      while (entry != null) {
        out.put(entry.getName().toLowerCase(Locale.ROOT), new String(readAll(in), CSV_CHARSET));
        entry = in.getNextEntry();
      }
    }
    return out;
  }

  static byte[] download(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    try (InputStream in = conn.getInputStream()) {
      return readAll(in);
    }
  }

  private static byte[] readAll(InputStream in) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[65536];
    int len;
    while ((len = in.read(buf)) > 0) {
      out.write(buf, 0, len);
    }
    return out.toByteArray();
  }
}
