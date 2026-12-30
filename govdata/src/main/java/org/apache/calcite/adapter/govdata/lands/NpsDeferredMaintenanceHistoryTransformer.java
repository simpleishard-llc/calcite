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
package org.apache.calcite.adapter.govdata.lands;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Builds {@code nps_deferred_maintenance_history} rows: the service-wide National Park Service
 * deferred maintenance and repairs (DM&amp;R) estimate by fiscal year.
 *
 * <p>NPS overwrites its own pages each year, so the only published multi-year series is Table 2
 * of the Congressional Research Service report R48136 ("National Park Service Deferred
 * Maintenance: Overview and Issues"). This transformer downloads that PDF (the table's source
 * URL), extracts the text with PDFBox and parses the fiscal-year rows of Table 2: nominal and
 * inflation-adjusted amounts in billions of dollars. A missing table, an unparseable row, or a
 * gap in the fiscal years throws, so a layout change fails loudly instead of emitting a partial
 * series.
 */
public class NpsDeferredMaintenanceHistoryTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final BigDecimal BILLION = new BigDecimal("1000000000");

  private static final Pattern TABLE_HEADING = Pattern.compile(
      "Table 2\\. NPS Deferred Maintenance Estimates, FY(\\d{4})-FY(\\d{4})\\s*\n"
      + "\\(\\$ in billions; nominal and inflation-adjusted (\\d{4}) dollars\\)");
  private static final Pattern ROW = Pattern.compile(
      "(?m)^FY(\\d{4}) (\\d+\\.\\d{3}) (\\d+\\.\\d{3})\\s*$");

  /** Years whose estimating method differs from the prior year's, with the CRS-reported change. */
  private static final String[][] METHOD_CHANGES = {
      {"2021", "35% blanket markup added to DM for non-transportation assets (compliance, design,"
          + " construction and project management)"},
      {"2022", "DM calculated from visual condition assessments instead of open work-order costs;"
          + " rolled out gradually through FY2024"},
      {"2023", "asset portfolio re-based to the Federal Real Property Profile (about 72,000 assets"
          + " instead of 75,000) and FHWA road model update (paved roads +36%)"},
  };

  @Override public String transform(String response, RequestContext context) {
    String url = context.getUrl();
    try {
      byte[] pdf = NpsDeferredMaintenanceTransformer.download(url);
      String text;
      try (PDDocument doc = PDDocument.load(new ByteArrayInputStream(pdf))) {
        text = new PDFTextStripper().getText(doc).replace("\r", "");
      }
      return MAPPER.writeValueAsString(parseTable(text, url));
    } catch (IOException e) {
      throw new IllegalStateException("nps_deferred_maintenance_history: failed reading " + url, e);
    }
  }

  /** Parses the CRS report text into one row per fiscal year. Package-visible for tests. */
  static ArrayNode parseTable(String text, String url) {
    // The heading appears in the table of contents too; the data table is the occurrence that is
    // followed by fiscal-year rows.
    Matcher heading = TABLE_HEADING.matcher(text);
    ArrayNode rows = MAPPER.createArrayNode();
    while (heading.find()) {
      int first = Integer.parseInt(heading.group(1));
      int last = Integer.parseInt(heading.group(2));
      int realYear = Integer.parseInt(heading.group(3));
      Matcher row = ROW.matcher(text);
      row.region(heading.end(), text.length());
      int expected = first;
      ArrayNode found = MAPPER.createArrayNode();
      while (expected <= last && row.find()) {
        int fy = Integer.parseInt(row.group(1));
        if (fy != expected) {
          throw new IllegalStateException("nps_deferred_maintenance_history: expected FY" + expected
              + " but found FY" + fy + " in " + url);
        }
        ObjectNode r = MAPPER.createObjectNode();
        r.put("fiscal_year", fy);
        r.put("dmr_nominal_usd", billions(row.group(2)));
        r.put("dmr_real_usd", billions(row.group(3)));
        r.put("real_dollar_year", realYear);
        String note = methodNote(fy);
        r.put("method_changed", note != null);
        if (note != null) {
          r.put("method_change_note", note);
        } else {
          r.putNull("method_change_note");
        }
        r.put("source_url", url);
        found.add(r);
        expected++;
      }
      if (expected == last + 1) {
        rows = found;
        break;
      }
    }
    if (rows.size() == 0) {
      throw new IllegalStateException("nps_deferred_maintenance_history: Table 2 with fiscal-year"
          + " rows not found in " + url);
    }
    return rows;
  }

  private static long billions(String value) {
    return new BigDecimal(value).multiply(BILLION).longValueExact();
  }

  private static String methodNote(int fiscalYear) {
    for (String[] change : METHOD_CHANGES) {
      if (Integer.parseInt(change[0]) == fiscalYear) {
        return change[1];
      }
    }
    return null;
  }
}
