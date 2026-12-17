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
package org.apache.calcite.adapter.govdata.ag;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for the USDA NASS Census of Agriculture "Ranking of Congressional Districts"
 * report (AC-22-S-2), published as one fixed-width text file ({@code CDRANK.txt}) holding 65
 * ranking tables. QuickStats carries no congressional-district aggregation level, so this
 * file is the only machine-readable district-level source.
 *
 * <p>Every table is laid out the same way: a {@code Table N.  title} line, a
 * {@code Ranking of Congressional Districts by ...:  YEAR} subtitle, a two-line column header
 * between dashed rules, then one row per district
 * ({@code State ....: district rank value [farms]}). Pages repeat the header, so the parser
 * re-reads it each time. A row has either three tokens (district, rank, one value) or four
 * (district, rank, value, farms). The source writes a suppressed value as {@code (D)} (also in
 * the rank column, as the district is then unranked) and a value under half the unit as
 * {@code (Z)}; those become a null number plus a flag.
 */
public class CensusDistrictRankingsProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(CensusDistrictRankingsProvider.class);

  private static final String DEFAULT_UA = "Mozilla/5.0 (compatible; govdata-etl/1.0)";

  private static final Pattern TABLE_LINE = Pattern.compile("^Table (\\d+)\\.  (.+?)\\s*$");
  private static final Pattern SUBTITLE =
      Pattern.compile("^\\s*Ranking of Congressional Districts(?: by ([^:]+?))?:\\s+(\\d{4})"
          + "(?: \\(continued\\))?\\s*$");
  private static final Pattern DATA_ROW =
      Pattern.compile("^([A-Za-z][A-Za-z .]*?)(?:\\s+\\d/)?\\s*\\.{3,}\\s*:(.*)$");
  private static final Pattern FOOTNOTE = Pattern.compile("\\s*\\d/");
  private static final Pattern NUMBER = Pattern.compile("^[0-9][0-9,]*$");

  private static final Map<String, String> STATE_FIPS = new HashMap<String, String>();

  static {
    String[] pairs = {
        "Alabama", "01", "Alaska", "02", "Arizona", "04", "Arkansas", "05", "California", "06",
        "Colorado", "08", "Connecticut", "09", "Delaware", "10", "Florida", "12", "Georgia", "13",
        "Hawaii", "15", "Idaho", "16", "Illinois", "17", "Indiana", "18", "Iowa", "19",
        "Kansas", "20", "Kentucky", "21", "Louisiana", "22", "Maine", "23", "Maryland", "24",
        "Massachusetts", "25", "Michigan", "26", "Minnesota", "27", "Mississippi", "28",
        "Missouri", "29", "Montana", "30", "Nebraska", "31", "Nevada", "32",
        "New Hampshire", "33", "New Jersey", "34", "New Mexico", "35", "New York", "36",
        "North Carolina", "37", "North Dakota", "38", "Ohio", "39", "Oklahoma", "40",
        "Oregon", "41", "Pennsylvania", "42", "Rhode Island", "44", "South Carolina", "45",
        "South Dakota", "46", "Tennessee", "47", "Texas", "48", "Utah", "49", "Vermont", "50",
        "Virginia", "51", "Washington", "53", "West Virginia", "54", "Wisconsin", "55",
        "Wyoming", "56"};
    for (int i = 0; i < pairs.length; i += 2) {
      STATE_FIPS.put(pairs[i], pairs[i + 1]);
    }
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String url = config.getSource() != null ? config.getSource().getUrl() : null;
    if (url == null || url.isEmpty()) {
      throw new IOException("Census district rankings: source.url is required");
    }
    String userAgent = DEFAULT_UA;
    Map<String, String> headers = config.getSource().getHeaders();
    if (headers != null && headers.get("User-Agent") != null) {
      userAgent = headers.get("User-Agent");
    }
    final String ua = userAgent;
    List<Map<String, Object>> rows;
    try (BufferedReader reader = new BufferedReader(new InputStreamReader(
        rawCache.openStream(url, () -> open(url, ua).getInputStream()),
        StandardCharsets.ISO_8859_1))) {
      rows = parse(reader, url);
    }
    LOGGER.info("Census district rankings: parsed {} rows from {}", rows.size(), url);
    return rows.iterator();
  }

  /** Parses the whole report into one row per table x district. Package-private for tests. */
  static List<Map<String, Object>> parse(BufferedReader reader, String origin)
      throws IOException {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    int tableNo = 0;
    String tableTitle = null;
    String basis = null;
    int year = 0;
    String valueLabel = null;
    int headerRules = 0;
    List<String[]> headerCells = new ArrayList<String[]>();
    boolean inTable = false;
    String pendingTitle = null;
    int pendingNo = 0;
    String line;
    int lineNo = 0;
    while ((line = reader.readLine()) != null) {
      lineNo++;
      Matcher t = TABLE_LINE.matcher(line);
      if (t.matches()) {
        pendingNo = Integer.parseInt(t.group(1));
        pendingTitle = t.group(2);
        inTable = false;
        continue;
      }
      Matcher s = SUBTITLE.matcher(line);
      if (pendingTitle != null && s.matches()) {
        tableNo = pendingNo;
        tableTitle = pendingTitle;
        basis = s.group(1) == null ? null : s.group(1).trim();
        year = Integer.parseInt(s.group(2));
        pendingTitle = null;
        headerRules = 0;
        headerCells.clear();
        valueLabel = null;
        inTable = true;
        continue;
      }
      if (!inTable) {
        continue;
      }
      if (line.startsWith("-----")) {
        headerRules++;
        if (headerRules == 2) {
          valueLabel = headerLabel(headerCells, 3);
          if (valueLabel == null) {
            throw new IOException("Census district rankings: no value column header for table "
                + tableNo + " in " + origin + " near line " + lineNo);
          }
        }
        continue;
      }
      if (headerRules == 1) {
        headerCells.add(line.split(":", -1));
        continue;
      }
      if (headerRules < 2) {
        continue;
      }
      Matcher d = DATA_ROW.matcher(line);
      if (!d.matches()) {
        continue;
      }
      rows.add(toRow(d.group(1).trim(), d.group(2), tableNo, tableTitle, basis, year,
          valueLabel, line, origin));
    }
    if (rows.isEmpty()) {
      throw new IOException("Census district rankings: no data rows found in " + origin);
    }
    return rows;
  }

  private static String headerLabel(List<String[]> cells, int col) {
    StringBuilder sb = new StringBuilder();
    for (String[] row : cells) {
      if (row.length > col && !row[col].trim().isEmpty()) {
        if (sb.length() > 0) {
          sb.append(' ');
        }
        sb.append(row[col].trim());
      }
    }
    String label = FOOTNOTE.matcher(sb.toString()).replaceAll("").replaceAll("\\s+", " ").trim();
    return label.isEmpty() ? null : label;
  }

  private static Map<String, Object> toRow(String state, String rest, int tableNo,
      String tableTitle, String basis, int year, String valueLabel, String line, String origin)
      throws IOException {
    String fips = STATE_FIPS.get(state);
    if (fips == null) {
      throw new IOException("Census district rankings: unknown state '" + state + "' in " + origin
          + ": " + line);
    }
    String[] tok = rest.replace("At Large", "AtLarge").trim().split("\\s+");
    if (tok.length != 3 && tok.length != 4) {
      throw new IOException("Census district rankings: expected 3 or 4 fields, got "
          + tok.length + " in " + origin + ": " + line);
    }
    String district;
    String districtNo;
    if ("AtLarge".equals(tok[0])) {
      district = "At Large";
      districtNo = "00";
    } else if (NUMBER.matcher(tok[0]).matches()) {
      district = tok[0];
      districtNo = String.format("%02d", Integer.parseInt(tok[0]));
    } else {
      throw new IOException("Census district rankings: bad district '" + tok[0] + "' in "
          + origin + ": " + line);
    }
    // A district whose value is withheld is unranked: the source writes (D) in the rank column.
    boolean unranked = "(D)".equals(tok[1]);
    if (!unranked && !NUMBER.matcher(tok[1]).matches()) {
      throw new IOException("Census district rankings: bad rank '" + tok[1] + "' in " + origin
          + ": " + line);
    }
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("year", Integer.valueOf(year));
    row.put("table_no", Integer.valueOf(tableNo));
    row.put("table_title", tableTitle);
    row.put("ranking_basis", basis);
    row.put("state_name", state);
    row.put("state_fips", fips);
    row.put("congressional_district", district);
    row.put("cd_fips", fips + districtNo);
    row.put("rank", unranked ? null : Integer.valueOf(Integer.parseInt(tok[1])));
    row.put("value_label", valueLabel);
    row.put("value_unit", unitOf(valueLabel));
    putValue(row, tok[2], origin, line);
    if (tok.length == 4) {
      if (!NUMBER.matcher(tok[3]).matches()) {
        throw new IOException("Census district rankings: unrecognised farms count '" + tok[3]
            + "' in " + origin + ": " + line);
      }
      row.put("farms", Integer.valueOf(Integer.parseInt(tok[3].replace(",", ""))));
    } else {
      row.put("farms", null);
    }
    return row;
  }

  private static String unitOf(String label) {
    if (label.contains("($1,000)")) {
      return "USD thousands";
    }
    if (label.startsWith("Acres")) {
      return "acres";
    }
    return "count";
  }

  private static void putValue(Map<String, Object> row, String raw, String origin, String line)
      throws IOException {
    if (NUMBER.matcher(raw).matches()) {
      row.put("value", Double.valueOf(Double.parseDouble(raw.replace(",", ""))));
      row.put("value_flag", null);
    } else if ("(D)".equals(raw) || "(Z)".equals(raw)) {
      row.put("value", null);
      row.put("value_flag", raw.substring(1, 2));
    } else {
      throw new IOException("Census district rankings: unrecognised value '" + raw + "' in "
          + origin + ": " + line);
    }
  }

  private HttpURLConnection open(String url, String userAgent) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setRequestProperty("User-Agent", userAgent);
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(300000);
    conn.setInstanceFollowRedirects(true);
    NetworkOutageWait.connect(conn);
    int code = conn.getResponseCode();
    if (code < 200 || code >= 300) {
      throw new IOException("Census district rankings: HTTP " + code + " for " + url);
    }
    return conn;
  }
}
