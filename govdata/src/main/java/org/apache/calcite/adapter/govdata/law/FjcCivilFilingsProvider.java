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

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.housing.HmdaLoanLevelAggregateProvider.ResumableHttpStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * DataProvider for {@code law.federal_civil_filings}: civil cases filed in the U.S. district courts,
 * counted by statistical filing month, judicial district and nature-of-suit code, from the Federal
 * Judicial Center's Integrated Database.
 *
 * <p>The file's name changes when it is re-uploaded ({@code cv88on.zip}, {@code cv88on_0.zip}), so
 * the table's source URL is the FJC civil data page and the name is read from it.
 *
 * <p>The source is one zip holding one tab-delimited file with a record per civil case, covering the
 * cases terminated since statistical year 1988 and the cases pending at the last update. Filings
 * are dated by {@code FDATEUSE}, the filing date the Administrative Office uses in its published
 * tables. Years before {@link #FIRST_YEAR} are not emitted: the file holds only those of their cases
 * that were still open when it begins.
 *
 * <p>Only the first nine fields are read. A few hundred records carry a stray tab inside a party
 * name, which follows them.
 */
public class FjcCivilFilingsProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(FjcCivilFilingsProvider.class);

  static final String USER_AGENT = "Apache-Calcite-GovData/1.0";
  /** First calendar year the file holds every filing of. */
  static final int FIRST_YEAR = 1988;
  private static final String ENTRY = "cv88on.txt";
  private static final Pattern FILE_LINK = Pattern.compile(
      "href=\"(?:https://www\\.fjc\\.gov)?(/sites/default/files/idb/textfiles/cv88on(?:_\\d+)?\\.zip)\"");
  private static final String[] LEADING_COLUMNS = {
      "CIRCUIT", "DISTRICT", "OFFICE", "DOCKET", "ORIGIN", "FILEDATE", "FDATEUSE", "JURIS", "NOS"};
  private static final int CIRCUIT = 0;
  private static final int DISTRICT = 1;
  private static final int ORIGIN = 4;
  private static final int FDATEUSE = 6;
  private static final int NOS = 8;
  private static final int TIMEOUT_MS = 60_000;
  private static final long BACKOFF_MS = 5_000L;

  // Aggregation key: (months since January FIRST_YEAR, district index, nature-of-suit code).
  private static final int DISTRICT_SPAN = 1_000;
  private static final int MONTH_SPAN = 1_000_000;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String page = config.getSource().getUrl();
    String url = new URL(new URL(page), filePath(page(page), page)).toString();
    // The cache entry is named for the release as well as the file: FJC can replace a file under
    // the same name, and a cache entry is trusted on existence alone.
    String release = lastModified(url);
    LOGGER.info("FJC IDB civil: reading {} (released {})", url, release);
    try (InputStream in = rawCache.openStream(url + "#" + release,
        () -> ResumableHttpStream.open("FJC IDB civil", USER_AGENT, url, BACKOFF_MS));
         ZipInputStream zip = new ZipInputStream(in)) {
      ZipEntry entry = zip.getNextEntry();
      if (entry == null || !ENTRY.equals(entry.getName())) {
        throw new IOException("FJC IDB: expected " + ENTRY + " in " + url + ", found "
            + (entry == null ? "no entry" : entry.getName()));
      }
      Map<Integer, long[]> counts = aggregate(
          new BufferedReader(new InputStreamReader(zip, StandardCharsets.ISO_8859_1), 1 << 20));
      return rows(counts);
    }
  }

  /** The path of the one cumulative civil text file the page links. */
  static String filePath(String html, String pageUrl) throws IOException {
    Set<String> paths = new LinkedHashSet<String>();
    Matcher m = FILE_LINK.matcher(html);
    while (m.find()) {
      paths.add(m.group(1));
    }
    if (paths.size() != 1) {
      throw new IOException("FJC IDB: expected one civil text file link on " + pageUrl
          + ", found " + paths);
    }
    return paths.iterator().next();
  }

  private static HttpURLConnection connect(String url, String method) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
    conn.setConnectTimeout(TIMEOUT_MS);
    conn.setReadTimeout(TIMEOUT_MS);
    conn.setRequestMethod(method);
    conn.setRequestProperty("User-Agent", USER_AGENT);
    int status = conn.getResponseCode();
    if (status != HttpURLConnection.HTTP_OK) {
      throw new IOException("FJC IDB: HTTP " + status + " from " + url);
    }
    return conn;
  }

  private static String page(String url) throws IOException {
    try (InputStream in = connect(url, "GET").getInputStream()) {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[1 << 16];
      int n;
      while ((n = in.read(buf)) != -1) {
        out.write(buf, 0, n);
      }
      return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
  }

  private static String lastModified(String url) throws IOException {
    HttpURLConnection conn = connect(url, "HEAD");
    long modified = conn.getLastModified();
    if (modified == 0) {
      throw new IOException("FJC IDB: no Last-Modified from " + url);
    }
    return Long.toString(modified);
  }

  /**
   * Counts the case records by month, district and nature of suit. Each value is
   * {all filings, original proceedings, removals from state court}.
   */
  static Map<Integer, long[]> aggregate(BufferedReader reader) throws IOException {
    String header = reader.readLine();
    String expected = String.join("\t", LEADING_COLUMNS) + "\t";
    if (header == null || !header.startsWith(expected)) {
      throw new IOException("FJC IDB: unexpected header " + header);
    }
    Map<Integer, long[]> counts = new HashMap<Integer, long[]>();
    String[] fields = new String[LEADING_COLUMNS.length];
    long line = 1;
    long records = 0;
    long early = 0;
    String record;
    while ((record = reader.readLine()) != null) {
      line++;
      int from = 0;
      for (int i = 0; i < fields.length; i++) {
        int tab = record.indexOf('\t', from);
        if (tab < 0) {
          throw new IOException("FJC IDB line " + line + ": fewer than " + (fields.length + 1)
              + " fields");
        }
        fields[i] = record.substring(from, tab);
        from = tab + 1;
      }
      // MM/dd/yyyy
      String date = fields[FDATEUSE];
      if (date.length() != 10 || date.charAt(2) != '/' || date.charAt(5) != '/') {
        throw new IOException("FJC IDB line " + line + ": FDATEUSE '" + date + "' is not a date");
      }
      int month = Integer.parseInt(date.substring(0, 2));
      int year = Integer.parseInt(date.substring(6));
      if (month < 1 || month > 12) {
        throw new IOException("FJC IDB line " + line + ": FDATEUSE '" + date + "' is not a date");
      }
      if (year < FIRST_YEAR) {
        early++;
        continue;
      }
      int district = FjcCivilCodes.districtIndex(fields[DISTRICT], fields[CIRCUIT], line);
      String nos = fields[NOS];
      if (!isNatureOfSuit(nos)) {
        throw new IOException("FJC IDB line " + line + ": NOS '" + nos
            + "' is not a three-digit code");
      }
      int key = ((year - FIRST_YEAR) * 12 + month - 1) * MONTH_SPAN
          + district * DISTRICT_SPAN + Integer.parseInt(nos);
      long[] c = counts.get(Integer.valueOf(key));
      if (c == null) {
        c = new long[3];
        counts.put(Integer.valueOf(key), c);
      }
      c[0]++;
      if ("1".equals(fields[ORIGIN])) {
        c[1]++;
      } else if ("2".equals(fields[ORIGIN])) {
        c[2]++;
      }
      records++;
    }
    if (records == 0) {
      throw new IOException("FJC IDB: no filings from " + FIRST_YEAR + " onward in " + (line - 1)
          + " records");
    }
    LOGGER.info("FJC IDB civil: {} filings from {} onward in {} rows; {} earlier filings left out",
        Long.valueOf(records), Integer.valueOf(FIRST_YEAR), Integer.valueOf(counts.size()),
        Long.valueOf(early));
    return counts;
  }

  private static boolean isNatureOfSuit(String s) {
    if (s.length() != 3) {
      return false;
    }
    for (int i = 0; i < 3; i++) {
      if (s.charAt(i) < '0' || s.charAt(i) > '9') {
        return false;
      }
    }
    return true;
  }

  /** The aggregated rows in month order, each built as it is read. */
  static Iterator<Map<String, Object>> rows(final Map<Integer, long[]> counts) {
    final int[] keys = new int[counts.size()];
    int i = 0;
    for (Integer key : counts.keySet()) {
      keys[i++] = key.intValue();
    }
    Arrays.sort(keys);
    return new Iterator<Map<String, Object>>() {
      private int next;

      @Override public boolean hasNext() {
        return next < keys.length;
      }

      @Override public Map<String, Object> next() {
        if (!hasNext()) {
          throw new NoSuchElementException();
        }
        int key = keys[next++];
        return row(key, counts.remove(Integer.valueOf(key)));
      }
    };
  }

  private static Map<String, Object> row(int key, long[] c) {
    int months = key / MONTH_SPAN;
    int year = FIRST_YEAR + months / 12;
    int month = months % 12 + 1;
    FjcCivilCodes.District district =
        FjcCivilCodes.district(key % MONTH_SPAN / DISTRICT_SPAN);
    String nos = Integer.toString(key % DISTRICT_SPAN);
    Map<String, Object> m = new LinkedHashMap<String, Object>();
    m.put("year", Integer.valueOf(year));
    m.put("month", Integer.valueOf(month));
    // The federal fiscal year runs October through September.
    m.put("fiscal_year", Integer.valueOf(month >= 10 ? year + 1 : year));
    m.put("circuit", district.circuit);
    m.put("district_code", district.code);
    m.put("state_abbr", district.stateAbbr());
    m.put("nature_of_suit_code", nos);
    m.put("nature_of_suit", FjcCivilCodes.natureOfSuit(nos));
    m.put("filings", Long.valueOf(c[0]));
    m.put("original_proceeding_filings", Long.valueOf(c[1]));
    m.put("removed_filings", Long.valueOf(c[2]));
    return m;
  }
}
