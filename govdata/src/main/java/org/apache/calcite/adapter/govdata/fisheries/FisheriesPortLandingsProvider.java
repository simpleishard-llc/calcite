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
package org.apache.calcite.adapter.govdata.fisheries;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code noaa_port_landings}: commercial landings and ex-vessel value at major
 * U.S. fishing ports, from the port tables of NOAA's annual <i>Fisheries of the United
 * States</i> reports. FOSS publishes no port-level REST resource.
 *
 * <p>The edition for data year Y prints Y-1 and Y, so a landing year is read from edition Y and
 * from edition Y+1, whose figures for Y are the revision and replace the first ones. A port that
 * only the earlier edition lists keeps its figures. The editions and their file names are read
 * from {@link #REPORTS_URL}. A landing year later than the newest edition yields no rows.
 */
public class FisheriesPortLandingsProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(FisheriesPortLandingsProvider.class);

  /** Page listing every edition of the report. */
  static final String REPORTS_URL =
      "https://www.fisheries.noaa.gov/resource/document/fisheries-united-states-reports";

  private static final String SITE = "https://www.fisheries.noaa.gov";
  private static final String USER_AGENT = "govdata-etl/1.0";
  private static final int MAX_ATTEMPTS = 4;

  /** The 1999 edition is the earliest listed, and carries 1998. */
  private static final int FIRST_EDITION = 1999;

  private static final Pattern PDF_LINK =
      Pattern.compile("href=\"([^\"]+?\\.pdf(?:\\?[^\"]*)?)\"", Pattern.CASE_INSENSITIVE);
  private static final Pattern DIRECTORY_YEAR = Pattern.compile("/fus/fus(\\d{2})/");
  private static final Pattern FILE_YEAR = Pattern.compile(
      "(?:fus|fisheries-of-the-united-states)[-_]?(?:report[-_])?(20\\d{2})",
      Pattern.CASE_INSENSITIVE);

  private static final BigDecimal MILLION = new BigDecimal("1000000");

  /**
   * Values NOAA printed that its own landings data rules out: the 2021 edition gives these two
   * ports a 2021 value above the 2021 commercial total of their whole state in the FOSS landings
   * API (Virginia $222.0M, Mississippi $35.6M), and no later edition restates either. Keyed by
   * year and port; the value is withheld only while it still equals the printed one.
   */
  private static final Map<String, BigDecimal> IMPOSSIBLE_DOLLARS =
      new LinkedHashMap<String, BigDecimal>();

  static {
    IMPOSSIBLE_DOLLARS.put("2021|Reedville, VA", new BigDecimal("466.5"));
    IMPOSSIBLE_DOLLARS.put("2021|Pascagoula-Moss Point, MS", new BigDecimal("210.5"));
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String yearValue = variables.get("effective_year");
    if (yearValue == null) {
      throw new IOException("noaa_port_landings: no effective_year variable");
    }
    int year = Integer.parseInt(yearValue);
    TreeMap<Integer, String> editions =
        editions(new String(get(REPORTS_URL), StandardCharsets.UTF_8));
    if (year > editions.lastKey()) {
      LOGGER.info("noaa_port_landings: {} is later than the newest edition ({})", year,
          editions.lastKey());
      return new ArrayList<Map<String, Object>>().iterator();
    }
    Map<Integer, FisheriesPortTable.Table> tables =
        new TreeMap<Integer, FisheriesPortTable.Table>();
    for (int edition = Math.max(year, FIRST_EDITION); edition <= year + 1; edition++) {
      if (edition > editions.lastKey()) {
        continue;
      }
      String url = editions.get(edition);
      if (url == null) {
        throw new IOException("noaa_port_landings: no " + edition + " edition linked on "
            + REPORTS_URL);
      }
      tables.put(edition, readEdition(url, edition));
    }
    if (tables.isEmpty()) {
      throw new IOException("noaa_port_landings: no edition covers " + year);
    }
    List<Map<String, Object>> rows = rows(year, tables);
    LOGGER.info("noaa_port_landings: {} ports for {} from editions {}", rows.size(), year,
        tables.keySet());
    return rows.iterator();
  }

  private FisheriesPortTable.Table readEdition(String url, int edition) throws IOException {
    File pdf = File.createTempFile("fus-" + edition + "-", ".pdf");
    try {
      try (OutputStream out = Files.newOutputStream(pdf.toPath())) {
        out.write(get(url));
      }
      return FisheriesPortTable.read(pdf, edition);
    } finally {
      Files.delete(pdf.toPath());
    }
  }

  /** Edition data year to PDF URL, from the reports page. */
  static TreeMap<Integer, String> editions(String page) throws IOException {
    TreeMap<Integer, String> editions = new TreeMap<Integer, String>();
    Matcher link = PDF_LINK.matcher(page);
    while (link.find()) {
      String url = link.group(1);
      if (url.startsWith("/")) {
        url = SITE + url;
      }
      Integer year = editionYear(url);
      if (year == null) {
        continue;
      }
      String previous = editions.put(year, url);
      if (previous != null && !previous.equals(url)) {
        throw new IOException("noaa_port_landings: two files for the " + year + " edition: "
            + previous + " and " + url);
      }
    }
    if (editions.isEmpty()) {
      throw new IOException("noaa_port_landings: no report PDFs linked on " + REPORTS_URL);
    }
    return editions;
  }

  static Integer editionYear(String url) {
    Matcher directory = DIRECTORY_YEAR.matcher(url);
    if (directory.find()) {
      int two = Integer.parseInt(directory.group(1));
      return two >= 90 ? 1900 + two : 2000 + two;
    }
    Matcher file = FILE_YEAR.matcher(url.substring(url.lastIndexOf('/') + 1));
    return file.find() ? Integer.valueOf(file.group(1)) : null;
  }

  /** One row per port listed for {@code year}; later editions replace earlier figures. */
  static List<Map<String, Object>> rows(int year,
      Map<Integer, FisheriesPortTable.Table> tables) {
    Map<String, FisheriesPortTable.Entry> ports =
        new LinkedHashMap<String, FisheriesPortTable.Entry>();
    Map<String, BigDecimal> pounds = new LinkedHashMap<String, BigDecimal>();
    Map<String, Integer> poundsEdition = new LinkedHashMap<String, Integer>();
    Map<String, BigDecimal> dollars = new LinkedHashMap<String, BigDecimal>();
    Map<String, Integer> dollarsEdition = new LinkedHashMap<String, Integer>();
    for (Map.Entry<Integer, FisheriesPortTable.Table> e : new TreeMap<Integer,
        FisheriesPortTable.Table>(tables).entrySet()) {
      int edition = e.getKey();
      collect(e.getValue().pounds, year, edition, ports, pounds, poundsEdition);
      collect(e.getValue().dollars, year, edition, ports, dollars, dollarsEdition);
    }
    Set<String> keys = new LinkedHashSet<String>(ports.keySet());
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (String key : keys) {
      FisheriesPortTable.Entry port = ports.get(key);
      BigDecimal value = dollars.get(key);
      Integer valueEdition = dollarsEdition.get(key);
      String note = null;
      BigDecimal impossible = IMPOSSIBLE_DOLLARS.get(year + "|" + key);
      if (impossible != null && value != null && value.compareTo(impossible) == 0) {
        note = "dollars withheld: the " + valueEdition + " report prints $" + impossible
            + " million, above the state's total commercial value for " + year;
        value = null;
        valueEdition = null;
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("landing_year", year);
      row.put("port_name", port.portName());
      row.put("state_abbr", port.stateAbbr);
      row.put("port_name_published", port.publishedName);
      row.put("pounds", units(pounds.get(key)));
      row.put("dollars", units(value));
      row.put("pounds_report_year", poundsEdition.get(key));
      row.put("dollars_report_year", valueEdition);
      row.put("source_note", note);
      rows.add(row);
    }
    return rows;
  }

  private static void collect(Map<String, FisheriesPortTable.Entry> list, int year, int edition,
      Map<String, FisheriesPortTable.Entry> ports, Map<String, BigDecimal> values,
      Map<String, Integer> editionOf) {
    for (Map.Entry<String, FisheriesPortTable.Entry> e : list.entrySet()) {
      BigDecimal value = edition == year ? e.getValue().current : e.getValue().prior;
      if (value != null) {
        ports.put(e.getKey(), e.getValue());
        values.put(e.getKey(), value);
        editionOf.put(e.getKey(), edition);
      }
    }
  }

  private static Double units(BigDecimal millions) {
    return millions == null ? null : millions.multiply(MILLION).doubleValue();
  }

  private static byte[] get(String url) throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      try {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(30000);
        c.setReadTimeout(180000);
        c.setRequestProperty("User-Agent", USER_AGENT);
        int status = c.getResponseCode();
        if (status == 200) {
          try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[65536];
            for (int n = in.read(buffer); n >= 0; n = in.read(buffer)) {
              out.write(buffer, 0, n);
            }
            return out.toByteArray();
          }
        }
        if (status != 429 && status < 500) {
          throw new IllegalStateException("noaa_port_landings: HTTP " + status + " for " + url);
        }
        last = new IOException("noaa_port_landings: HTTP " + status + " for " + url);
      } catch (IOException e) {
        last = e;
      }
      LOGGER.warn("noaa_port_landings: attempt {} of {} failed: {}", attempt, MAX_ATTEMPTS,
          last.getMessage());
      try {
        Thread.sleep(5000L * attempt);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("noaa_port_landings: interrupted fetching " + url, e);
      }
    }
    throw last;
  }
}
