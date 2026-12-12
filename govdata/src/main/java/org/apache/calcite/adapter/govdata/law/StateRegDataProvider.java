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

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.StorageAwareDataProvider;
import org.apache.calcite.adapter.file.storage.StorageProvider;
import org.apache.calcite.adapter.govdata.ZipDownloadUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * DataProvider for {@code state_regdata}: QuantGov State RegData (Mercatus Center) restriction
 * counts of each state's administrative code ({@code regulations}) and statutes
 * ({@code statutes}), summed from the per-document CSV files to one row per state and snapshot
 * year.
 *
 * <p>One fetch is one {@code source_type} dimension value and returns every snapshot year
 * available. The sources, newest first, so a snapshot year published by more than one release
 * keeps the newest release's figures:
 * <ol>
 *   <li>the current release zip for the source type linked from regdata.org (State RegData 8.3
 *       at the time of writing: snapshots 2020-2026), discovered at run time from the page's
 *       dataset metadata so a new release is picked up without a code change;</li>
 *   <li>State RegData 5.0 (snapshots 2020-2023 for regulations, 2021-2023 for statutes);</li>
 *   <li>the Definitive Edition regulations (snapshots 2017-2022).</li>
 * </ol>
 * The zips are read in place with {@link ZipFile}; only the member CSVs needed are streamed.
 */
public class StateRegDataProvider implements StorageAwareDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(StateRegDataProvider.class);

  private static final String REGDATA_HOME = "https://regdata.org/";
  private static final Pattern RELEASE_ZIP =
      Pattern.compile("https://downloads\\.regdata\\.org/state-regdata/[0-9.]+/"
          + "State_RegData_[0-9.]+_(Regulations|Statutes)\\.zip");
  private static final String S3 = "https://quantgov-bulk-downloads.s3.amazonaws.com/";

  /** regdata.org's CDN refuses the default client User-Agent with HTTP 403. */
  private static final Map<String, String> BROWSER_HEADERS =
      Collections.singletonMap("User-Agent", "Mozilla/5.0 (X11; Linux x86_64)");

  private static final Pattern BY_YEAR_MEMBER =
      Pattern.compile("(?:^|/)data_by_year/(\\d{4})_(regulation|statute)_restrictions\\.csv$");
  private static final Pattern RELEASE_MEMBER =
      Pattern.compile("^[^/]+/(regulations|statutes)\\.csv$");
  private static final Pattern PER_STATE_MEMBER =
      Pattern.compile("(?:^|/)data/[a-z_]+/[a-z_]+_restrictions\\.csv$");

  private static final Map<String, String> STATE_ABBR = stateAbbreviations();

  /** Release-format identifiers ("new_york", "district_of_columbia") to state names. */
  private static final Map<String, String> RELEASE_STATE_NAMES = releaseStateNames();

  /** Downloaded zips by URL, kept for the life of the provider so the regulations and statutes
   *  fetches of one run download the large combined zip once. Deleted on JVM exit. */
  private final Map<String, File> downloaded = new HashMap<String, File>();

  @Override public void setStorageProvider(StorageProvider sp, String cacheDir) {
    // Not used: the zips are read from a local staging file, not cached in storage.
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String sourceType = variables.get("source_type");
    boolean regulations = "regulations".equals(sourceType);
    if (!regulations && !"statutes".equals(sourceType)) {
      throw new IOException("state_regdata: the 'source_type' dimension must be regulations or"
          + " statutes, got '" + sourceType + "'");
    }
    String kind = regulations ? "regulation" : "statute";

    List<String> zips = new ArrayList<String>();
    zips.add(discoverReleaseZip(kind));
    zips.add(S3 + (regulations ? "State-RegData-5-0_Regulations.zip"
        : "State-RegData-5-0_Statutes.zip"));
    if (regulations) {
      zips.add(S3 + "State-RegData-Definitive-Edition_Regulations.zip");
    }

    // (state name, snapshot year) -> totals, first source to supply a key wins.
    Map<String, Totals> result = new TreeMap<String, Totals>();
    for (String url : zips) {
      File zip = download(url);
      Map<String, Totals> fromZip = aggregateZip(zip, kind, url);
      int added = 0;
      for (Map.Entry<String, Totals> e : fromZip.entrySet()) {
        if (!result.containsKey(e.getKey())) {
          result.put(e.getKey(), e.getValue());
          added++;
        }
      }
      LOGGER.info("state_regdata {}: {} state-years from {}, {} new", sourceType,
          fromZip.size(), url, added);
    }

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(result.size());
    for (Totals t : result.values()) {
      rows.add(t.toRow());
    }
    return rows.iterator();
  }

  private String discoverReleaseZip(String kind) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(REGDATA_HOME).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", BROWSER_HEADERS.get("User-Agent"));
    try {
      NetworkOutageWait.connect(conn);
      int status = conn.getResponseCode();
      if (status != HttpURLConnection.HTTP_OK) {
        throw new IOException("state_regdata: HTTP " + status + " from " + REGDATA_HOME);
      }
      try (BufferedReader reader = new BufferedReader(
          new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
        String line;
        while ((line = reader.readLine()) != null) {
          Matcher m = RELEASE_ZIP.matcher(line);
          while (m.find()) {
            if (m.group(1).equalsIgnoreCase(kind + "s")) {
              return m.group();
            }
          }
        }
      }
    } finally {
      conn.disconnect();
    }
    throw new IOException("state_regdata: no State_RegData_<version>_"
        + (kind.equals("regulation") ? "Regulations" : "Statutes")
        + ".zip link found on " + REGDATA_HOME);
  }

  private synchronized File download(String url) throws IOException {
    File f = downloaded.get(url);
    if (f != null && f.exists()) {
      return f;
    }
    f = StagingDirectory.newTempFile("state-regdata-", ".zip");
    f.deleteOnExit();
    LOGGER.info("state_regdata: downloading {}", url);
    ZipDownloadUtils.downloadToFile(url, BROWSER_HEADERS, f);
    downloaded.put(url, f);
    return f;
  }

  /** Sums every matching member of {@code zip}; keys are {@code "<state name>|<year>"}. */
  static Map<String, Totals> aggregateZip(File zip, String kind, String url)
      throws IOException {
    Map<String, Totals> out = new LinkedHashMap<String, Totals>();
    Set<String> seenMembers = new HashSet<String>();
    try (ZipFile zf = new ZipFile(zip)) {
      boolean hasByYear = false;
      boolean hasRelease = false;
      Enumeration<? extends ZipEntry> scan = zf.entries();
      while (scan.hasMoreElements() && !hasRelease) {
        String n = scan.nextElement().getName();
        hasRelease = RELEASE_MEMBER.matcher(n).find();
        hasByYear = hasByYear || BY_YEAR_MEMBER.matcher(n).find();
      }
      Enumeration<? extends ZipEntry> en = zf.entries();
      while (en.hasMoreElements()) {
        ZipEntry entry = en.nextElement();
        String name = entry.getName();
        if (entry.isDirectory() || name.startsWith("__MACOSX/")) {
          continue;
        }
        Matcher byYear = BY_YEAR_MEMBER.matcher(name);
        boolean match;
        if (hasRelease) {
          // Release 8.3 and later: one file of every document record per source type.
          Matcher rel = RELEASE_MEMBER.matcher(name);
          match = rel.find() && rel.group(1).equals(kind + "s");
        } else if (hasByYear) {
          // Zips with a data_by_year directory carry each snapshot twice (by year and per
          // state); the by-year files are the ones read.
          match = byYear.find() && byYear.group(2).equals(kind);
        } else {
          // The Definitive Edition ships per-state files only.
          match = PER_STATE_MEMBER.matcher(name).find()
              && name.contains("_statutes/") == "statute".equals(kind)
              && !name.contains("/data_by_year/");
        }
        if (!match) {
          continue;
        }
        seenMembers.add(name);
        try (InputStream in = zf.getInputStream(entry)) {
          sumCsv(new InputStreamReader(in, StandardCharsets.UTF_8), name, out);
        }
      }
    }
    if (seenMembers.isEmpty()) {
      throw new IOException("state_regdata: no " + kind + " restrictions CSV found in " + url);
    }
    // A state-year with no recorded collection date is a value the publisher carried from
    // another year, not a snapshot, so it has no snapshot_date to report.
    for (Iterator<Map.Entry<String, Totals>> it = out.entrySet().iterator(); it.hasNext();) {
      Map.Entry<String, Totals> e = it.next();
      if (e.getValue().date.isEmpty()) {
        LOGGER.warn("state_regdata {}: {} has no collection date in {}, not a snapshot, skipped",
            kind, e.getKey(), url);
        it.remove();
      }
    }
    return out;
  }

  private static void sumCsv(Reader reader, String member, Map<String, Totals> out)
      throws IOException {
    CsvReader csv = new CsvReader(reader);
    List<String> header = csv.next();
    if (header == null) {
      throw new IOException("state_regdata: empty CSV " + member);
    }
    Map<String, Integer> idx = new HashMap<String, Integer>();
    for (int i = 0; i < header.size(); i++) {
      idx.put(header.get(i), i);
    }
    boolean release = idx.containsKey("observation_year");
    String stateCol = release ? "state" : "jurisdiction_name";
    for (String col : new String[] {stateCol, "date_collected", "restrictions", "words",
        "shall", "must", "may_not", "prohibited", "required"}) {
      if (!idx.containsKey(col)) {
        throw new IOException("state_regdata: column " + col + " missing from " + member
            + " (header " + header + ")");
      }
    }
    List<String> row;
    while ((row = csv.next()) != null) {
      if (row.size() == 1 && row.get(0).isEmpty()) {
        continue;
      }
      String state = row.get(idx.get(stateCol));
      if (release) {
        state = RELEASE_STATE_NAMES.get(state);
        if (state == null) {
          throw new IOException("state_regdata: unknown jurisdiction '"
              + row.get(idx.get(stateCol)) + "' in " + member);
        }
      } else if (!STATE_ABBR.containsKey(state)) {
        throw new IOException("state_regdata: unknown jurisdiction '" + state + "' in " + member);
      }
      String date = row.get(idx.get("date_collected"));
      if (!date.isEmpty() && date.length() < 10) {
        throw new IOException("state_regdata: bad date_collected '" + date + "' in " + member);
      }
      if (date.isEmpty() && !release) {
        throw new IOException("state_regdata: bad date_collected '" + date + "' in " + member);
      }
      int year = Integer.parseInt(release ? row.get(idx.get("observation_year"))
          : date.substring(0, 4));
      String key = state + "|" + year;
      Totals t = out.get(key);
      if (t == null) {
        t = new Totals(state, year);
        out.put(key, t);
      }
      t.add(date, num(row, idx, "restrictions"), num(row, idx, "words"), num(row, idx, "shall"),
          num(row, idx, "must"), num(row, idx, "may_not"), num(row, idx, "prohibited"),
          num(row, idx, "required"));
    }
  }

  private static long num(List<String> row, Map<String, Integer> idx, String col) {
    String v = row.get(idx.get(col));
    return v.isEmpty() ? 0L : Math.round(Double.parseDouble(v));
  }

  /** Running totals for one state and snapshot year. */
  static final class Totals {
    final String state;
    final int year;
    String date = "";
    long documents;
    long restrictions;
    long words;
    long shall;
    long must;
    long mayNot;
    long prohibited;
    long required;

    Totals(String state, int year) {
      this.state = state;
      this.year = year;
    }

    void add(String d, long r, long w, long sh, long mu, long mn, long pr, long rq) {
      if (d.compareTo(date) > 0) {
        date = d;
      }
      documents++;
      restrictions += r;
      words += w;
      shall += sh;
      must += mu;
      mayNot += mn;
      prohibited += pr;
      required += rq;
    }

    Map<String, Object> toRow() {
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("state_abbr", STATE_ABBR.get(state));
      row.put("state_name", state);
      row.put("snapshot_year", year);
      row.put("snapshot_date", date.substring(0, 10));
      row.put("document_count", documents);
      row.put("restrictions", restrictions);
      row.put("words", words);
      row.put("shall_count", shall);
      row.put("must_count", must);
      row.put("may_not_count", mayNot);
      row.put("prohibited_count", prohibited);
      row.put("required_count", required);
      return row;
    }
  }

  /** Minimal RFC 4180 reader: quoted fields may hold commas, doubled quotes and newlines. */
  private static final class CsvReader {
    private final BufferedReader in;

    CsvReader(Reader r) {
      this.in = new BufferedReader(r, 1 << 16);
    }

    /** The next record, or null at end of input. */
    List<String> next() throws IOException {
      int c = in.read();
      if (c < 0) {
        return null;
      }
      List<String> fields = new ArrayList<String>();
      StringBuilder sb = new StringBuilder();
      boolean quoted = false;
      while (c >= 0) {
        if (quoted) {
          if (c == '"') {
            in.mark(1);
            int n = in.read();
            if (n == '"') {
              sb.append('"');
            } else {
              quoted = false;
              if (n >= 0) {
                in.reset();
              }
            }
          } else {
            sb.append((char) c);
          }
        } else if (c == '"' && sb.length() == 0) {
          quoted = true;
        } else if (c == ',') {
          fields.add(sb.toString());
          sb.setLength(0);
        } else if (c == '\n') {
          break;
        } else if (c != '\r') {
          sb.append((char) c);
        }
        c = in.read();
      }
      fields.add(sb.toString());
      return fields;
    }
  }

  private static Map<String, String> releaseStateNames() {
    Map<String, String> m = new HashMap<String, String>();
    for (String name : STATE_ABBR.keySet()) {
      m.put(name.toLowerCase(java.util.Locale.ROOT).replace(' ', '_'), name);
    }
    return Collections.unmodifiableMap(m);
  }

  private static Map<String, String> stateAbbreviations() {
    String[] pairs = {"Alabama", "AL", "Alaska", "AK", "Arizona", "AZ", "Arkansas", "AR",
        "California", "CA", "Colorado", "CO", "Connecticut", "CT", "Delaware", "DE",
        "District of Columbia", "DC", "Florida", "FL", "Georgia", "GA", "Hawaii", "HI",
        "Idaho", "ID", "Illinois", "IL", "Indiana", "IN", "Iowa", "IA", "Kansas", "KS",
        "Kentucky", "KY", "Louisiana", "LA", "Maine", "ME", "Maryland", "MD",
        "Massachusetts", "MA", "Michigan", "MI", "Minnesota", "MN", "Mississippi", "MS",
        "Missouri", "MO", "Montana", "MT", "Nebraska", "NE", "Nevada", "NV",
        "New Hampshire", "NH", "New Jersey", "NJ", "New Mexico", "NM", "New York", "NY",
        "North Carolina", "NC", "North Dakota", "ND", "Ohio", "OH", "Oklahoma", "OK",
        "Oregon", "OR", "Pennsylvania", "PA", "Puerto Rico", "PR", "Rhode Island", "RI", "South Carolina", "SC",
        "South Dakota", "SD", "Tennessee", "TN", "Texas", "TX", "Utah", "UT", "Vermont", "VT",
        "Virginia", "VA", "Washington", "WA", "West Virginia", "WV", "Wisconsin", "WI",
        "Wyoming", "WY"};
    Map<String, String> m = new HashMap<String, String>();
    for (int i = 0; i < pairs.length; i += 2) {
      m.put(pairs[i], pairs[i + 1]);
    }
    return Collections.unmodifiableMap(m);
  }
}
