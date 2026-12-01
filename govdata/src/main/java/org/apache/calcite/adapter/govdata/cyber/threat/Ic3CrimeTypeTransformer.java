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
package org.apache.calcite.adapter.govdata.cyber.threat;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * National IC3 complaints and losses by crime type for one data year, read from the three-year
 * comparison tables ("By Complaint Count", "By Complaint Loss") of an annual report.
 *
 * <p>A data year from {@value #FIRST_CLEAN_REPORT} on is read from its own report. Earlier
 * years are read from the prior-year columns of the {@value #FIRST_CLEAN_REPORT} report, whose
 * own two-column layouts the same parser cannot read.
 */
public class Ic3CrimeTypeTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  static final int FIRST_CLEAN_REPORT = 2020;
  private static final int FIRST_YEAR = FIRST_CLEAN_REPORT - 2;
  private static final int MIN_CRIME_TYPES = 20;

  private static final Pattern COLUMN_HEADER =
      Pattern.compile("^Crime Type\\s+(\\d{4})\\s+(\\d{4})\\s+(\\d{4})$");
  private static final Pattern MEASURE_LINE =
      Pattern.compile("(?i)^By (?:Victim|Complaint) (Count|Loss)\\b.*");
  // Name, then the three year columns. A leading '*' marks a category new that year.
  private static final Pattern ROW =
      Pattern.compile("^\\*?\\s*([A-Za-z][^$*0-9]*?)\\s*((?:\\$|\\*|N/A|\\d).*)$");
  // The 2021 report prints one loss with a period as a thousands separator ("$142,643.253");
  // only whole three-digit groups are accepted after either separator.
  private static final Pattern VALUE =
      Pattern.compile("^(\\*|N/A|\\$?\\d+(?:[,.]\\d{3})*)(?=\\s|$)");

  @Override public String transform(String response, RequestContext context) {
    int year = Ic3Reports.dataYear(context);
    if (year < FIRST_YEAR) {
      throw new IllegalStateException("IC3 crime types start at data year " + FIRST_YEAR);
    }
    int reportYear = Math.max(year, FIRST_CLEAN_REPORT);
    String url = Ic3Reports.REPORTS_BASE + reportYear + "_IC3Report.pdf";
    try {
      return parse(Ic3Reports.pageTexts(Ic3Reports.downloadPdf(url)), reportYear, year, url);
    } catch (IOException e) {
      throw new IllegalStateException("IC3 crime types: failed to read " + url, e);
    }
  }

  static String parse(List<String> pages, int reportYear, int year, String url)
      throws IOException {
    Map<String, Long> counts = new LinkedHashMap<String, Long>();
    Map<String, Long> losses = new LinkedHashMap<String, Long>();
    int column = reportYear - year;
    for (String page : pages) {
      String[] lines = page.split("\n");
      String previous = "";
      for (int i = 0; i < lines.length; i++) {
        String line = lines[i].trim();
        if (line.isEmpty()) {
          continue;
        }
        Matcher header = COLUMN_HEADER.matcher(line);
        Matcher measure = MEASURE_LINE.matcher(previous);
        if (header.matches() && Integer.parseInt(header.group(1)) == reportYear
            && measure.matches()) {
          boolean loss = "loss".equalsIgnoreCase(measure.group(1));
          Map<String, Long> target = loss ? losses : counts;
          if (!target.isEmpty()) {
            throw new IllegalStateException("Second " + measure.group(1)
                + " comparison table in " + url);
          }
          readTable(lines, i + 1, column, loss, target);
        }
        previous = line;
      }
    }
    if (counts.size() < MIN_CRIME_TYPES || !counts.keySet().equals(losses.keySet())) {
      throw new IllegalStateException("Count and loss comparison tables do not line up in " + url
          + ": counts=" + counts.keySet() + " losses=" + losses.keySet());
    }

    ArrayNode rows = MAPPER.createArrayNode();
    for (Map.Entry<String, Long> entry : counts.entrySet()) {
      Long count = entry.getValue();
      Long loss = losses.get(entry.getKey());
      if (count == null && loss == null) {
        continue; // not captured that year
      }
      ObjectNode row = rows.addObject();
      row.put("crime_type", Ic3Reports.crimeType(entry.getKey()));
      row.put("crime_type_published", entry.getKey());
      row.put("complaint_count", count);
      row.put("loss_usd", loss);
      row.put("source_url", url);
    }
    return MAPPER.writeValueAsString(rows);
  }

  private static void readTable(String[] lines, int from, int column, boolean loss,
      Map<String, Long> target) {
    for (int i = from; i < lines.length; i++) {
      String line = lines[i].trim();
      if (line.isEmpty()) {
        continue;
      }
      Matcher row = ROW.matcher(line);
      if (!row.matches() || line.contains("Crime Type")) {
        return;
      }
      String rest = row.group(2);
      String value = null;
      for (int c = 0; c <= column; c++) {
        Matcher m = VALUE.matcher(rest);
        if (!m.find()) {
          throw new IllegalStateException("Unreadable column " + c + " in row: " + line);
        }
        value = m.group(1);
        rest = rest.substring(m.end()).trim();
      }
      String name = row.group(1).trim();
      if (target.containsKey(name)) {
        throw new IllegalStateException("Crime type listed twice: " + name);
      }
      target.put(name, amount(value, loss, line));
    }
  }

  private static Long amount(String value, boolean loss, String line) {
    if ("*".equals(value) || "N/A".equals(value)) {
      return null;
    }
    // The PDFs space out some figures digit by digit ("1 1 , 0 3 4"); a one-digit count or a
    // loss with neither '$' nor a thousands separator is such a fragment, not a figure.
    boolean fragment = loss
        ? !value.startsWith("$") && value.indexOf(',') < 0 && !"0".equals(value)
        : value.length() < 2;
    if (fragment) {
      throw new IllegalStateException("Fragmented figure '" + value + "' in row: " + line);
    }
    return Long.valueOf(value.replace("$", "").replace(",", "").replace(".", ""));
  }
}
