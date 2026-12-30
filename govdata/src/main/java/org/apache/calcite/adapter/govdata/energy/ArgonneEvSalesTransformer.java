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
package org.apache.calcite.adapter.govdata.energy;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;
import org.apache.calcite.adapter.govdata.HeadedPageSession;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Monthly US light-duty vehicle sales by powertrain (battery electric, plug-in hybrid, hybrid,
 * total) from Argonne National Laboratory's "Light Duty Electric Drive Vehicles Monthly Sales
 * Updates". Argonne publishes the history as a table inside a monthly PDF whose file name and
 * folder change every month, and anl.gov refuses non-browser clients, so the transformer reads
 * the entry page and the PDF through a headed browser session.
 */
public class ArgonneEvSalesTransformer implements StreamingResponseTransformer {

  private static final String TABLE = "ev_sales_monthly";

  static final String PAGE_URL =
      "https://www.anl.gov/esia/light-duty-electric-drive-vehicles-monthly-sales-updates";

  private static final String SITE = "https://www.anl.gov";

  private static final Pattern PDF_LINK = Pattern.compile(
      "href=\"\\s*(/sites/www/files/[^\"\\s]*Total(?:%20|\\+| )Sales[^\"\\s]*\\.pdf)\\s*\"",
      Pattern.CASE_INSENSITIVE);

  private static final Pattern ROW = Pattern.compile(
      "^([A-Z][a-z]{2})-(\\d{2})\\s+([\\d,]+)\\s+([\\d,]+)\\s+([\\d,]+)\\s+([\\d,]+)\\b.*$");

  private static final String[] MONTHS = {
      "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

  private static final String TABLE_END = "PEV Sales by Size";

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        TABLE + " is a StreamingResponseTransformer; call fetchAndTransform");
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context) {
    HeadedPageSession session = HeadedPageSession.get(context);
    try {
      String html = session.fetchText(PAGE_URL);
      if (html == null) {
        throw new IllegalStateException(TABLE + ": " + PAGE_URL + " answered 404");
      }
      String pdfUrl = pdfLink(html);
      String text;
      InputStream in = session.openStream(pdfUrl);
      if (in == null) {
        throw new IllegalStateException(TABLE + ": " + pdfUrl + " answered 404");
      }
      try {
        PDDocument doc = PDDocument.load(in);
        try {
          PDFTextStripper stripper = new PDFTextStripper();
          stripper.setSortByPosition(true);
          text = stripper.getText(doc);
        } finally {
          doc.close();
        }
      } finally {
        in.close();
      }
      return parse(text, pdfUrl).iterator();
    } catch (IOException e) {
      throw new RuntimeException(TABLE + ": cannot read " + PAGE_URL, e);
    }
  }

  /** The absolute URL of the monthly sales-table PDF linked from the entry page. */
  static String pdfLink(String html) {
    Matcher m = PDF_LINK.matcher(html);
    String found = null;
    while (m.find()) {
      String url = SITE + m.group(1);
      if (found != null && !found.equals(url)) {
        throw new IllegalStateException(TABLE + ": " + PAGE_URL + " links two sales-table PDFs: "
            + found + " and " + url);
      }
      found = url;
    }
    if (found == null) {
      throw new IllegalStateException(TABLE + ": " + PAGE_URL
          + " has no 'Total Sales' PDF link; the page layout changed");
    }
    return found;
  }

  /** Rows of the monthly table in the PDF text, one per month, oldest first. */
  static List<Map<String, Object>> parse(String text, String source) {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    int previous = -1;
    boolean inTable = false;
    for (String raw : text.split("\\r?\\n")) {
      String line = raw.trim();
      if (line.startsWith("LDV Total Sales of PEV and HEV by Month")) {
        inTable = true;
        continue;
      }
      if (line.startsWith(TABLE_END)) {
        break;
      }
      if (!inTable) {
        continue;
      }
      Matcher m = ROW.matcher(line);
      if (!m.matches()) {
        continue;
      }
      int month = monthNumber(m.group(1), line);
      int year = 2000 + Integer.parseInt(m.group(2));
      long bev = number(m.group(3));
      long phev = number(m.group(4));
      long hev = number(m.group(5));
      long total = number(m.group(6));
      int index = year * 12 + month - 1;
      if (previous >= 0 && index != previous + 1) {
        throw new IllegalStateException(TABLE + ": " + source + " row '" + line
            + "' does not follow the previous month");
      }
      previous = index;
      long pev = bev + phev;
      if (total <= 0 || pev + hev > total) {
        throw new IllegalStateException(TABLE + ": " + source + " row '" + line
            + "' has powertrain sales exceeding total light-duty sales");
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("report_year", year);
      row.put("report_month", month);
      row.put("period", String.format(Locale.ROOT, "%04d-%02d", year, month));
      row.put("bev_sales", bev);
      row.put("phev_sales", phev);
      row.put("pev_sales", pev);
      row.put("hev_sales", hev);
      row.put("total_ldv_sales", total);
      row.put("bev_share_pct", share(bev, total));
      row.put("phev_share_pct", share(phev, total));
      row.put("pev_share_pct", share(pev, total));
      row.put("hev_share_pct", share(hev, total));
      rows.add(row);
    }
    if (rows.isEmpty()) {
      throw new IllegalStateException(TABLE + ": no monthly rows found in " + source
          + "; the PDF layout changed");
    }
    return rows;
  }

  private static int monthNumber(String abbreviation, String line) {
    for (int i = 0; i < MONTHS.length; i++) {
      if (MONTHS[i].equals(abbreviation)) {
        return i + 1;
      }
    }
    throw new IllegalStateException(TABLE + ": unknown month '" + abbreviation + "' in '" + line + "'");
  }

  private static long number(String digits) {
    return Long.parseLong(digits.replace(",", ""));
  }

  private static double share(long part, long total) {
    return Math.round(part * 1.0e6 / total) / 1.0e4;
  }
}
