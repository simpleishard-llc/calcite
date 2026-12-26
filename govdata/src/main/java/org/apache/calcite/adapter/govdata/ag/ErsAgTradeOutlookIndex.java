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

import org.apache.calcite.adapter.file.etl.CompleteBody;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The quarterly "Outlook for U.S. Agricultural Trade" reports (ERS series AES), read from the ERS
 * publications API; the PDF link comes from each report's own publication page, because the media
 * number in the link cannot be derived from the report number.
 *
 * <p>Only reports numbered {@link #FIRST_REPORT} and later are read: from AES-112 (May 2020)
 * every report carries Tables 1 and 3-6 as text. Report numbers with a suffix (AES-124-01) are
 * separate research summaries, not Outlook reports, and are not listed here.
 */
final class ErsAgTradeOutlookIndex {

  static final String API = "https://www.ers.usda.gov/api/publications/v1.0?series=AES&size=20&page=";
  static final String HOST = "https://www.ers.usda.gov";

  /** First report whose tables are read. */
  static final int FIRST_REPORT = 112;

  private static final Pattern REPORT = Pattern.compile("AES-(\\d+)");
  private static final Pattern PDF = Pattern.compile("href=\"(/media/[0-9]+/[^\"?]*\\.pdf)(?:\\?[^\"]*)?\"");
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private ErsAgTradeOutlookIndex() {
  }

  /** One listed Outlook report. */
  static final class Report {
    final String id;
    final String reportNumber;

    Report(String id, String reportNumber) {
      this.id = id;
      this.reportNumber = reportNumber;
    }
  }

  /** Release date (ISO) to report, newest first, for the reports this table covers. */
  static Map<String, Report> fetch() throws IOException {
    Map<String, Report> out = new LinkedHashMap<String, Report>();
    int total = -1;
    int seen = 0;
    for (int page = 0; total < 0 || seen < total; page++) {
      JsonNode root = MAPPER.readTree(read(API + page));
      total = root.path("pager").path("total_items").asInt(-1);
      JsonNode rows = root.path("rows");
      if (total < 0 || !rows.isArray() || rows.size() == 0) {
        throw new IOException("ERS AES: unexpected publications API response on page " + page);
      }
      for (JsonNode row : rows) {
        seen++;
        String number = row.path("reportNumber").asText("");
        Matcher m = REPORT.matcher(number);
        if (!m.matches()) {
          continue;
        }
        if (Integer.parseInt(m.group(1)) < FIRST_REPORT) {
          continue;
        }
        String date = row.path("releaseDate").asText("");
        String id = row.path("id").asText("");
        if (date.isEmpty() || id.isEmpty()) {
          throw new IOException("ERS AES: report " + number + " has no id or release date");
        }
        if (out.put(date, new Report(id, number)) != null) {
          throw new IOException("ERS AES: two reports listed for release date " + date);
        }
      }
    }
    if (out.isEmpty()) {
      throw new IOException("ERS AES: no Outlook reports listed by " + API);
    }
    return out;
  }

  /** Absolute URL of the report's PDF. */
  static String pdfUrl(Report report) throws IOException {
    return pdfUrl(report, read(HOST + "/publications/" + report.id));
  }

  /** The PDF link of {@code report} on its publication page; the link carries a version query. */
  static String pdfUrl(Report report, String html) throws IOException {
    Matcher m = PDF.matcher(html);
    String wanted = report.reportNumber.toLowerCase(java.util.Locale.ROOT) + ".pdf";
    while (m.find()) {
      if (m.group(1).toLowerCase(java.util.Locale.ROOT).endsWith("/" + wanted)) {
        return HOST + m.group(1);
      }
    }
    throw new IOException("ERS AES: no PDF link for " + report.reportNumber + " on "
        + HOST + "/publications/" + report.id);
  }

  private static String read(String url) throws IOException {
    ByteArrayOutputStream buf = new ByteArrayOutputStream();
    try (InputStream in = CompleteBody.of(ErsFarmIncomeReleaseIndex.open(url))) {
      byte[] chunk = new byte[8192];
      int n;
      while ((n = in.read(chunk)) != -1) {
        buf.write(chunk, 0, n);
      }
    }
    return new String(buf.toByteArray(), StandardCharsets.UTF_8);
  }
}
