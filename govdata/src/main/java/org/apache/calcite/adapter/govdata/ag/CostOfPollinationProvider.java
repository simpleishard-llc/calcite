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
import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code ag.nass_cost_of_pollination}: the fixed-width tables of every NASS
 * Cost of Pollination report published at USDA's agricultural library archive (ESMIS).
 *
 * <p>A report holds a current-year and a prior-year table for each of six regions (6 and 7 are
 * reported together). The same reference year therefore appears in two consecutive reports, and
 * the later one may revise the earlier; every report's rows are kept, keyed by its release date.
 * The December 2016 report (2015 and 2016) has no regional total row, and none is computed.
 * A report's table, label or value this class does not recognise fails the load.
 */
public class CostOfPollinationProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(CostOfPollinationProvider.class);

  static final String CROP = "crop";
  static final String ALL_OTHER = "all_other";
  static final String TOTAL = "total";

  private static final Pattern TABLE_TITLE =
      Pattern.compile("^Total Value of Pollination - Region ([0-9]+(?: & [0-9]+)?): ([0-9]{4})\\s*$");
  private static final Pattern REGION_LIST =
      Pattern.compile("^Region ([0-9]+(?: & [0-9]+)?):\\t+(.*)$");
  private static final Pattern GROUP_LINE = Pattern.compile("^([A-Z][A-Za-z ]*?)[\\s.]*:\\s*$");
  private static final Pattern EMPTY_LINE = Pattern.compile("^\\s*:\\s*$");
  private static final String NUM = "([0-9][0-9,]*(?:\\.[0-9]+)?)";
  private static final Pattern DATA_LINE = Pattern.compile(
      "^(.+?)\\s*:\\s+" + NUM + "\\s+" + NUM + "\\s+" + NUM + "\\s+" + NUM + "\\s+" + NUM
          + "\\s*$");
  private static final Pattern FOOTNOTE = Pattern.compile("\\s+[0-9]/");
  private static final Pattern TRAILING_DOTS = Pattern.compile("[\\s.]+$");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String yearValue = variables.get("year");
    if (yearValue == null) {
      throw new IOException("Cost of Pollination: no year dimension value");
    }
    int year = Integer.parseInt(yearValue);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (CostOfPollinationReleaseIndex.Release release
        : CostOfPollinationReleaseIndex.releases(config.getSource().getUrl())) {
      final String url = release.txtUrl;
      byte[] body;
      try (InputStream in = rawCache.openStream(url,
          () -> CompleteBody.of(WasdeReleaseIndex.open(url)))) {
        body = readAll(in);
      }
      List<Map<String, Object>> report =
          parse(new String(body, StandardCharsets.UTF_8), release.date, url);
      int kept = 0;
      for (Map<String, Object> row : report) {
        if (((Integer) row.get("year")).intValue() == year) {
          rows.add(row);
          kept++;
        }
      }
      LOGGER.info("Cost of Pollination: report {} gave {} rows, {} for {}", url, report.size(),
          kept, year);
    }
    return rows.iterator();
  }

  private static byte[] readAll(InputStream in) throws IOException {
    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    byte[] chunk = new byte[8192];
    int n;
    while ((n = in.read(chunk)) != -1) {
      buf.write(chunk, 0, n);
    }
    return buf.toByteArray();
  }

  /** Rows of every regional table in one report's text. */
  static List<Map<String, Object>> parse(String text, LocalDate releaseDate, String source)
      throws IOException {
    String[] lines = text.split("\r?\n", -1);
    Map<String, String> states = regionStates(lines, source);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Set<String> tables = new HashSet<String>();
    for (int i = 0; i < lines.length; i++) {
      Matcher title = TABLE_TITLE.matcher(lines[i]);
      if (!title.matches()) {
        continue;
      }
      String region = title.group(1);
      int year = Integer.parseInt(title.group(2));
      if (!tables.add(region + "/" + year)) {
        throw new IOException("Cost of Pollination: table " + region + " " + year
            + " appears twice in " + source);
      }
      String regionStates = states.get(region);
      if (regionStates == null) {
        throw new IOException("Cost of Pollination: no state list for region " + region + " in "
            + source);
      }
      i = table(lines, i + 1, region, regionStates, year, releaseDate, source, rows);
    }
    if (tables.isEmpty()) {
      throw new IOException("Cost of Pollination: no regional tables in " + source);
    }
    if (tables.size() != 12) {
      throw new IOException("Cost of Pollination: " + tables.size()
          + " regional tables in " + source + ", expected 12 (6 regions x 2 years)");
    }
    return rows;
  }

  private static Map<String, String> regionStates(String[] lines, String source)
      throws IOException {
    Map<String, String> states = new LinkedHashMap<String, String>();
    for (int i = 0; i < lines.length; i++) {
      Matcher m = REGION_LIST.matcher(lines[i]);
      if (!m.matches()) {
        continue;
      }
      StringBuilder list = new StringBuilder(m.group(2).trim());
      while (i + 1 < lines.length && !lines[i + 1].trim().isEmpty()) {
        list.append(' ').append(lines[++i].trim());
      }
      if (states.put(m.group(1), list.toString().replaceAll("\\s+", " ")) != null) {
        throw new IOException("Cost of Pollination: region " + m.group(1)
            + " listed twice in " + source);
      }
    }
    return states;
  }

  /** Reads one table body; returns the index of its closing rule. */
  private static int table(String[] lines, int from, String region, String regionStates,
      int year, LocalDate releaseDate, String source, List<Map<String, Object>> rows)
      throws IOException {
    int i = from;
    while (i < lines.length && !lines[i].contains("1,000 dollars")) {
      if (i - from > 20) {
        throw new IOException("Cost of Pollination: no units line for region " + region + " "
            + year + " in " + source);
      }
      i++;
    }
    String group = null;
    boolean total = false;
    Set<String> crops = new HashSet<String>();
    for (i++; i < lines.length && !lines[i].startsWith("---"); i++) {
      String line = lines[i];
      if (EMPTY_LINE.matcher(line).matches() || line.trim().isEmpty()) {
        continue;
      }
      Matcher data = DATA_LINE.matcher(line);
      if (data.matches()) {
        String label = TRAILING_DOTS.matcher(FOOTNOTE.matcher(data.group(1)).replaceAll(""))
            .replaceAll("").trim();
        String rowType = CROP;
        String rowGroup = group;
        if ("Total".equals(label)) {
          rowType = TOTAL;
          rowGroup = null;
          total = true;
        } else if ("All other".equals(label)) {
          rowType = ALL_OTHER;
          rowGroup = null;
        } else if (group == null) {
          throw new IOException("Cost of Pollination: crop '" + label + "' before any crop group"
              + " in region " + region + " " + year + " of " + source);
        }
        if (!crops.add(label)) {
          throw new IOException("Cost of Pollination: crop '" + label + "' twice in region "
              + region + " " + year + " of " + source);
        }
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("year", year);
        row.put("release_date", releaseDate.toString());
        row.put("region", region);
        row.put("region_states", regionStates);
        row.put("crop_group", rowGroup);
        row.put("crop", label);
        row.put("row_type", rowType);
        row.put("paid_pollinated_acres", Long.valueOf(number(data.group(2))));
        row.put("price_per_acre", Double.valueOf(number(data.group(3))));
        row.put("colonies_used", Long.valueOf(number(data.group(4))));
        row.put("price_per_colony", Double.valueOf(number(data.group(5))));
        row.put("total_value_thousand_usd", Long.valueOf(number(data.group(6))));
        rows.add(row);
        continue;
      }
      Matcher g = GROUP_LINE.matcher(line);
      if (g.matches()) {
        if (total) {
          throw new IOException("Cost of Pollination: group '" + g.group(1)
              + "' after the total row of region " + region + " " + year + " in " + source);
        }
        group = g.group(1);
        continue;
      }
      throw new IOException("Cost of Pollination: unrecognised line in region " + region + " "
          + year + " of " + source + ": '" + line + "'");
    }
    return i;
  }

  private static String number(String value) {
    return value.replace(",", "");
  }
}
