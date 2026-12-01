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

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * IC3 complaints from critical-infrastructure organizations by sector for one data year.
 *
 * <p>The 2021-2023 reports print the ransomware counts as text ("Healthcare and Public Health
 * 249"). From 2024 the report shows ransomware and data breach counts only as a bar chart whose
 * sector names are vector drawings, not text, so which figure belongs to which sector cannot be
 * read from the file. Those years are transcribed here from the chart, and the transcription is
 * accepted only when its figures are exactly the figures printed on the report's chart page.
 */
public class Ic3CriticalInfrastructureTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final int FIRST_YEAR = 2021;
  private static final int FIRST_CHART_YEAR = 2024;
  private static final int TEXT_SECTORS = 14;
  private static final String RANSOMWARE = "ransomware";
  private static final String DATA_BREACH = "data_breach";

  private static final Pattern TEXT_HEADING =
      Pattern.compile("^Infrastructure Sectors (?:Victimized|Affected) by Ransomware$");
  private static final Pattern TEXT_ROW = Pattern.compile("^([A-Z][A-Za-z ]+?) (\\d+)$");
  private static final Pattern STATED_TOTAL = Pattern.compile(
      "IC3 received ([\\d,]+) complaints (?:that indicated|from) organizations belonging to a "
          + "critical infrastructure sector");

  private static final Map<String, String> SECTOR_NAMES = sectorNames();

  /** Chart transcriptions: sector, ransomware, data breach; 0 means the chart shows no bar. */
  private static final Map<Integer, String[]> CHARTS = charts();

  @Override public String transform(String response, RequestContext context) {
    int year = Ic3Reports.dataYear(context);
    if (year < FIRST_YEAR) {
      throw new IllegalStateException("IC3 sector figures start at data year " + FIRST_YEAR);
    }
    String url = Ic3Reports.REPORTS_BASE + year + "_IC3Report.pdf";
    try {
      byte[] pdf = Ic3Reports.downloadPdf(url);
      ArrayNode rows = year < FIRST_CHART_YEAR
          ? textRows(Ic3Reports.pageTexts(pdf), url)
          : chartRows(chartLabels(pdf), year, url);
      return MAPPER.writeValueAsString(rows);
    } catch (IOException e) {
      throw new IllegalStateException("IC3 sector figures: failed to read " + url, e);
    }
  }

  static ArrayNode textRows(List<String> pages, String url) {
    Map<String, Integer> sectors = new LinkedHashMap<String, Integer>();
    for (String page : pages) {
      String[] lines = page.split("\n");
      for (int i = 0; i < lines.length; i++) {
        if (!TEXT_HEADING.matcher(lines[i].trim()).matches()) {
          continue;
        }
        for (int j = i + 1; j < lines.length; j++) {
          String line = lines[j].trim();
          if (line.isEmpty()) {
            continue;
          }
          Matcher m = TEXT_ROW.matcher(line);
          if (!m.matches()) {
            break;
          }
          if (sectors.put(sector(m.group(1)), Integer.valueOf(m.group(2))) != null) {
            throw new IllegalStateException("Sector listed twice: " + line + " in " + url);
          }
        }
      }
    }
    if (sectors.size() != TEXT_SECTORS) {
      throw new IllegalStateException("Expected " + TEXT_SECTORS + " sectors, found "
          + sectors.keySet() + " in " + url);
    }
    Matcher total = STATED_TOTAL.matcher(String.join(" ", pages).replaceAll("\\s+", " "));
    if (!total.find()) {
      throw new IllegalStateException("Critical infrastructure total not stated in " + url);
    }
    int stated = Integer.parseInt(total.group(1).replace(",", ""));
    int sum = 0;
    for (int count : sectors.values()) {
      sum += count;
    }
    // The 2022 report's sectors add to one fewer than its stated total.
    if (sum > stated || stated - sum > 1) {
      throw new IllegalStateException("Sectors add to " + sum + ", report states " + stated
          + " in " + url);
    }
    ArrayNode rows = MAPPER.createArrayNode();
    for (Map.Entry<String, Integer> e : sectors.entrySet()) {
      add(rows, e.getKey(), RANSOMWARE, e.getValue(), url);
    }
    return rows;
  }

  /** For each page that names the chart, the whole numbers set in the chart's label size. */
  static List<List<Integer>> chartLabels(byte[] pdf) throws IOException {
    try (PDDocument document = PDDocument.load(pdf)) {
      List<List<Integer>> pages = new ArrayList<List<Integer>>();
      for (int page = 1; page <= document.getNumberOfPages(); page++) {
        final List<Integer> labels = new ArrayList<Integer>();
        PDFTextStripper stripper = new PDFTextStripper() {
          @Override protected void writeString(String text, List<TextPosition> positions)
              throws IOException {
            float size = positions.get(0).getFontSizeInPt();
            if (size >= 7.5f && size <= 9.5f && text.trim().matches("\\d{1,4}")) {
              labels.add(Integer.valueOf(text.trim()));
            }
            super.writeString(text, positions);
          }
        };
        stripper.setSortByPosition(true);
        stripper.setStartPage(page);
        stripper.setEndPage(page);
        if (stripper.getText(document).contains("Cyber Threats to Critical Infrastructure")) {
          Collections.sort(labels);
          pages.add(labels);
        }
      }
      return pages;
    }
  }

  static ArrayNode chartRows(List<List<Integer>> labelPages, int year, String url) {
    String[] chart = CHARTS.get(year);
    if (chart == null) {
      throw new IllegalStateException("No sector chart transcription for data year " + year
          + ": read the chart in " + url + " and add it to "
          + Ic3CriticalInfrastructureTransformer.class.getName());
    }
    ArrayNode rows = MAPPER.createArrayNode();
    List<Integer> transcribed = new ArrayList<Integer>();
    for (String entry : chart) {
      String[] parts = entry.split(":");
      String name = sector(parts[0]);
      String[] types = {RANSOMWARE, DATA_BREACH};
      for (int i = 0; i < types.length; i++) {
        int count = Integer.parseInt(parts[i + 1]);
        if (count > 0) {
          add(rows, name, types[i], count, url);
          transcribed.add(count);
        }
      }
    }
    Collections.sort(transcribed);
    if (!labelPages.contains(transcribed)) {
      throw new IllegalStateException("The " + year + " sector chart transcription "
          + transcribed + " does not match the figures in " + url + ": " + labelPages);
    }
    return rows;
  }

  private static void add(ArrayNode rows, String sector, String threat, int count, String url) {
    ObjectNode row = rows.addObject();
    row.put("sector", sector);
    row.put("threat_type", threat);
    row.put("complaint_count", count);
    row.put("source_url", url);
  }

  private static String sector(String published) {
    String name = SECTOR_NAMES.get(published);
    if (name == null) {
      throw new IllegalStateException("Unknown critical infrastructure sector: " + published);
    }
    return name;
  }

  private static Map<String, String> sectorNames() {
    String[] canonical = {"Chemical", "Commercial Facilities", "Communications",
        "Critical Manufacturing", "Dams", "Defense Industrial Base", "Emergency Services",
        "Energy", "Financial Services", "Food and Agriculture", "Government Facilities",
        "Healthcare and Public Health", "Information Technology", "Nuclear", "Transportation",
        "Water and Wastewater Systems"};
    Map<String, String> m = new HashMap<String, String>();
    for (String name : canonical) {
      m.put(name, name);
    }
    m.put("Communication", "Communications");
    m.put("Healthcare/Public Health", "Healthcare and Public Health");
    m.put("Water and Wastewater", "Water and Wastewater Systems");
    m.put("Water/Wastewater", "Water and Wastewater Systems");
    return Collections.unmodifiableMap(m);
  }

  private static Map<Integer, String[]> charts() {
    Map<Integer, String[]> m = new HashMap<Integer, String[]>();
    m.put(2024, new String[] {
        "Defense Industrial Base:3:1", "Emergency Services:6:14",
        "Water and Wastewater:11:10", "Communication:17:27", "Chemical:35:22",
        "Energy:38:23", "Transportation:57:62", "Food and Agriculture:81:50",
        "Commercial Facilities:111:68", "Information Technology:138:196",
        "Financial Services:190:176", "Government Facilities:220:180",
        "Healthcare/Public Health:238:206", "Critical Manufacturing:258:71"});
    m.put(2025, new String[] {
        "Dams:0:1", "Nuclear:0:1", "Emergency Services:24:17", "Water/Wastewater:25:11",
        "Defense Industrial Base:34:9", "Communications:51:28", "Energy:54:31",
        "Chemical:59:8", "Transportation:80:82", "Food and Agriculture:89:51",
        "Commercial Facilities:164:84", "Information Technology:232:199",
        "Government Facilities:233:174", "Financial Services:258:189",
        "Critical Manufacturing:355:52", "Healthcare and Public Health:460:182"});
    return Collections.unmodifiableMap(m);
  }
}
