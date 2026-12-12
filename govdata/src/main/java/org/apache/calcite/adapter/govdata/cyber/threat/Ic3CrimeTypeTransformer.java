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
 * own two-column layouts the same parser cannot read. From {@value #FIRST_DESCRIPTOR_REPORT} on,
 * the report's own "Descriptors" list (Cryptocurrency, AI Related, ...) is added with
 * {@code is_descriptor = true}.
 */
public class Ic3CrimeTypeTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  static final int FIRST_CLEAN_REPORT = 2020;
  // Reports before 2024 print descriptors several to a line beside footnote text.
  static final int FIRST_DESCRIPTOR_REPORT = 2024;
  private static final int FIRST_YEAR = FIRST_CLEAN_REPORT - 2;
  private static final int MIN_CRIME_TYPES = 20;

  private static final Pattern COLUMN_HEADER =
      Pattern.compile("^Crime Type\\s+(\\d{4})\\s+(\\d{4})\\s+(\\d{4})$");
  private static final Pattern MEASURE_LINE =
      Pattern.compile("(?i)^By (?:Victim|Complaint) (Count|Loss)\\b.*");
  private static final Pattern CRIME_TYPES_HEADING =
      Pattern.compile("(?i)^(\\d{4}) Crime Types\\b.*");
  // "Descriptors", "Descriptor**" or "Descriptor***" opens the medium/tool tags after the types.
  private static final Pattern DESCRIPTORS_LINE = Pattern.compile("^Descriptors?\\*{0,3}$");
  // A descriptor name (its first words may sit on the line above) and one figure.
  private static final Pattern DESCRIPTOR_ROW =
      Pattern.compile("^([A-Za-z][A-Za-z /]*?)\\s+(\\$?\\d{1,3}(?:,\\d{3})*)$");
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

    Map<String, Long> descriptorCounts = new LinkedHashMap<String, Long>();
    Map<String, Long> descriptorLosses = new LinkedHashMap<String, Long>();
    if (year == reportYear && year >= FIRST_DESCRIPTOR_REPORT) {
      for (String page : pages) {
        readDescriptors(page, reportYear, descriptorCounts, descriptorLosses, url);
      }
      if (!descriptorCounts.keySet().equals(descriptorLosses.keySet())) {
        throw new IllegalStateException("Descriptor count and loss lists do not line up in "
            + url + ": counts=" + descriptorCounts.keySet() + " losses="
            + descriptorLosses.keySet());
      }
    }

    ArrayNode rows = MAPPER.createArrayNode();
    addRows(rows, counts, losses, false, url);
    addRows(rows, descriptorCounts, descriptorLosses, true, url);
    return MAPPER.writeValueAsString(rows);
  }

  private static void addRows(ArrayNode rows, Map<String, Long> counts,
      Map<String, Long> losses, boolean descriptor, String url) {
    for (Map.Entry<String, Long> entry : counts.entrySet()) {
      Long count = entry.getValue();
      Long loss = losses.get(entry.getKey());
      if (count == null && loss == null) {
        continue; // not captured that year
      }
      ObjectNode row = rows.addObject();
      row.put("crime_type", Ic3Reports.crimeType(entry.getKey()));
      row.put("crime_type_published", entry.getKey());
      row.put("is_descriptor", descriptor);
      row.put("complaint_count", count);
      row.put("loss_usd", loss);
      row.put("source_url", url);
    }
  }

  /**
   * Reads the "Descriptors" block that closes the report year's own crime-type list (the page
   * headed "{year} Crime Types", count and loss on separate pages). Earlier years have no
   * descriptor figures in a later report, so only the report year is read.
   */
  private static void readDescriptors(String page, int reportYear, Map<String, Long> counts,
      Map<String, Long> losses, String url) {
    String[] lines = page.split("\n");
    boolean crimeTypePage = false;
    boolean loss = false;
    boolean measured = false;
    int start = -1;
    for (int i = 0; i < lines.length; i++) {
      String line = lines[i].trim();
      Matcher heading = CRIME_TYPES_HEADING.matcher(line);
      if (heading.matches() && Integer.parseInt(heading.group(1)) == reportYear) {
        crimeTypePage = true;
      }
      Matcher measure = MEASURE_LINE.matcher(line);
      if (measure.matches()) {
        measured = true;
        loss = "loss".equalsIgnoreCase(measure.group(1));
      }
      if (start < 0 && DESCRIPTORS_LINE.matcher(line).matches()) {
        start = i + 1;
      }
    }
    if (!crimeTypePage || !measured || start < 0) {
      return;
    }
    Map<String, Long> target = loss ? losses : counts;
    if (!target.isEmpty()) {
      throw new IllegalStateException("Second descriptor " + (loss ? "loss" : "count")
          + " list in " + url);
    }
    String pending = "";
    for (int i = start; i < lines.length; i++) {
      String line = lines[i].trim();
      if (line.isEmpty()) {
        continue;
      }
      if (line.startsWith("*") || line.startsWith("Please see")) {
        break;
      }
      Matcher entry = DESCRIPTOR_ROW.matcher(line);
      if (entry.matches()) {
        String name = (pending + " " + entry.group(1)).trim();
        target.put(name, amount(entry.group(2), loss, line));
        pending = "";
      } else {
        pending = (pending + " " + line).trim();
      }
    }
    if (!pending.isEmpty()) {
      throw new IllegalStateException("Descriptor without a figure: " + pending + " in " + url);
    }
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
