/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
// storage-provider-guard:ignore-file — the source PDF is a transient local temp artifact
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;
import org.apache.calcite.adapter.govdata.CurlDownload;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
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
 * Streams Table 1 of the USITC publication "U.S. imports for consumption, duties collected, and
 * ratio of duties to value" (1891 to the latest year).
 *
 * <p>The table is published as a PDF. Each data line carries the year (with a sub-period in
 * parentheses for 1918 and 1930), duty-free value and share, dutiable value and share, total
 * value, duties collected, and the two ratios; values are in thousands of dollars. Tariff-law
 * headings between blocks name the law of the rows that follow. The "Annual average" lines are
 * not rows.
 *
 * <p>Parsing fails the run, rather than yielding a partial table, when a line that starts like a
 * data row does not parse, when a row does not satisfy the table's own arithmetic, or when the
 * years are not contiguous from 1891.
 */
public class UsitcImportDutyHistoryTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(UsitcImportDutyHistoryTransformer.class);

  static final int FIRST_YEAR = 1891;
  /** Last year the publication reports on a fiscal-year basis (its footnote 1). */
  private static final int LAST_FISCAL_YEAR = 1918;

  /** Rounding allowance, in thousands of dollars, for free + dutiable = total. */
  private static final long SUM_TOLERANCE_THOUSAND = 2;
  /** Published percentages carry one decimal. */
  private static final double PCT_TOLERANCE = 0.0501;

  private static final String TABLE_START = "Table 1 U.S. Imports for consumption";
  private static final String TABLE_END = "Source:";

  private static final String NUM = "(\\d{1,3}(?:,\\d{3})*)";
  private static final String PCT = "(\\d{1,3}\\.\\d)";
  private static final Pattern ROW =
      Pattern.compile("^(\\d{4})(?:\\s+\\(([^)]+)\\))?\\s+" + NUM + "\\s+" + PCT + "\\s+" + NUM
          + "\\s+" + PCT + "\\s+" + NUM + "\\s+" + NUM + "\\s+" + PCT + "\\s+" + PCT + "$");
  private static final Pattern ROW_START = Pattern.compile("^\\d{4}\\b.*");
  private static final Pattern LAW = Pattern.compile("^(.+ Law|Tariff Act of \\d{4})$");
  private static final Pattern EDITION =
      Pattern.compile("(?m)^\\s*((?:January|February|March|April|May|June|July|August|September"
          + "|October|November|December) \\d{4})\\s*$");

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String url = context.getUrl();
    if (url == null || url.isEmpty()) {
      throw new IllegalStateException("UsitcImportDutyHistoryTransformer: no URL in context");
    }
    LOGGER.info("usitc_import_duty_history: downloading {}", url);
    Path pdf = Files.createTempFile("usitc-ave-table-", ".pdf");
    String text;
    try {
      CurlDownload.download(url, context.getHeaders(), pdf);
      try (PDDocument doc = PDDocument.load(pdf.toFile())) {
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setSortByPosition(true);
        text = stripper.getText(doc);
      }
    } finally {
      Files.deleteIfExists(pdf);
    }
    List<Map<String, Object>> rows = parse(text);
    LOGGER.info("usitc_import_duty_history: {} rows, {}-{}", rows.size(), FIRST_YEAR,
        rows.get(rows.size() - 1).get("year"));
    return rows.iterator();
  }

  /** Parses the extracted publication text. Package-visible for tests. */
  static List<Map<String, Object>> parse(String text) throws IOException {
    Matcher edition = EDITION.matcher(text);
    if (!edition.find()) {
      throw new IOException("usitc_import_duty_history: publication month not found on cover");
    }
    String publication = edition.group(1);

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Set<String> keys = new HashSet<String>();
    boolean inTable = false;
    boolean ended = false;
    String law = null;
    int lastYear = FIRST_YEAR - 1;
    BufferedReader br = new BufferedReader(new StringReader(text));
    for (String raw = br.readLine(); raw != null; raw = br.readLine()) {
      String line = raw.replace(' ', ' ').trim();
      if (!inTable) {
        inTable = line.startsWith(TABLE_START);
        continue;
      }
      if (line.startsWith(TABLE_END)) {
        ended = true;
        break;
      }
      Matcher lawMatch = LAW.matcher(line);
      if (lawMatch.matches()) {
        law = lawMatch.group(1);
        continue;
      }
      if (!ROW_START.matcher(line).matches()) {
        continue;
      }
      Matcher m = ROW.matcher(line);
      if (!m.matches()) {
        throw new IOException("usitc_import_duty_history: unreadable data line: " + line);
      }
      if (law == null) {
        throw new IOException("usitc_import_duty_history: no tariff-law heading before: " + line);
      }
      int year = Integer.parseInt(m.group(1));
      if (year != lastYear && year != lastYear + 1) {
        throw new IOException("usitc_import_duty_history: year " + year + " follows " + lastYear);
      }
      lastYear = year;
      String subPeriod = m.group(2);
      String period = period(subPeriod);
      if (!keys.add(year + "/" + period)) {
        throw new IOException("usitc_import_duty_history: repeated row " + year + " " + period);
      }

      long free = thousands(m.group(3));
      double freeShare = Double.parseDouble(m.group(4));
      long dutiable = thousands(m.group(5));
      double dutiableShare = Double.parseDouble(m.group(6));
      long total = thousands(m.group(7));
      long duties = thousands(m.group(8));
      double aveDutiable = Double.parseDouble(m.group(9));
      double aveTotal = Double.parseDouble(m.group(10));
      if (Math.abs(free + dutiable - total) > SUM_TOLERANCE_THOUSAND) {
        throw new IOException("usitc_import_duty_history: free + dutiable != total: " + line);
      }
      requirePct(freeShare, free, total, line);
      requirePct(dutiableShare, dutiable, total, line);
      requirePct(aveDutiable, duties, dutiable, line);
      requirePct(aveTotal, duties, total, line);

      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", year);
      row.put("period", period);
      row.put("period_label", subPeriod == null ? m.group(1) : m.group(1) + " (" + subPeriod + ")");
      row.put("year_basis",
          year < LAST_FISCAL_YEAR || year == LAST_FISCAL_YEAR && "jan_jun".equals(period)
              ? "fiscal" : "calendar");
      row.put("tariff_law", law);
      row.put("duty_free_value_usd", free * 1000L);
      row.put("duty_free_share_pct", freeShare);
      row.put("dutiable_value_usd", dutiable * 1000L);
      row.put("dutiable_share_pct", dutiableShare);
      row.put("total_value_usd", total * 1000L);
      row.put("duties_collected_usd", duties * 1000L);
      row.put("ave_rate_dutiable_pct", aveDutiable);
      row.put("ave_rate_total_pct", aveTotal);
      row.put("publication_date_label", publication);
      rows.add(row);
    }
    if (!ended || rows.isEmpty()) {
      throw new IOException("usitc_import_duty_history: Table 1 not found or not terminated");
    }
    return rows;
  }

  /** Maps the parenthesised sub-period of a year label to a stable code. */
  private static String period(String subPeriod) throws IOException {
    if (subPeriod == null) {
      return "full_year";
    }
    String s = subPeriod.replaceAll("[\\s.]", "").replace('–', '-');
    if ("Jan-June".equals(s)) {
      return "jan_jun";
    }
    if ("July-Dec".equals(s)) {
      return "jul_dec";
    }
    if ("Jan-June17".equals(s)) {
      return "jan_jun17";
    }
    if ("June18-Dec31".equals(s)) {
      return "jun18_dec31";
    }
    throw new IOException("usitc_import_duty_history: unknown sub-period: " + subPeriod);
  }

  private static long thousands(String s) {
    return Long.parseLong(s.replace(",", ""));
  }

  private static void requirePct(double published, long part, long whole, String line)
      throws IOException {
    double computed = 100.0 * part / whole;
    if (Math.abs(computed - published) > PCT_TOLERANCE) {
      throw new IOException("usitc_import_duty_history: published " + published
          + "% but values give " + computed + "%: " + line);
    }
  }
}
