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
package org.apache.calcite.adapter.govdata.fec;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;
import org.apache.calcite.adapter.file.etl.VariableResolver;
import org.apache.calcite.adapter.govdata.GovDataException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code fec.inaugural_donations}: the donations and refunds itemized on FEC
 * Form 13, the report a presidential inaugural committee files.
 *
 * <p>The FEC publishes no bulk file and no schedule endpoint for Form 13, so the provider lists
 * the Form 13 filings from the openFEC {@code /filings/} endpoint and reads each report's filing
 * file. An amendment restates the whole report, so one file is read for each report (committee,
 * report type, coverage start): the newest one that has a machine-readable file. A report filed on
 * paper only has none and contributes no rows; where a paper amendment is newer than the file
 * read, {@code later_amendment_not_itemized} is true.
 *
 * <p>Two file layouts occur, named by the {@code HDR} record: the electronic filing format
 * (version 6 to 8) and the FEC's transcription of a paper filing (version P3), which has no
 * transaction ids, entity codes, aggregates or memo flags.
 */
public class InauguralDonationsProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(InauguralDonationsProvider.class);

  static final String TABLE = "inaugural_donations";

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Charset ENCODING = Charset.forName("windows-1252");
  private static final String FIELD_SEPARATOR = "\u001c";
  private static final Pattern FILING_DATE = Pattern.compile("\\d{8}");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    if (!TABLE.equals(config.getName())) {
      throw new GovDataException("InauguralDonationsProvider does not serve table '"
          + config.getName() + "'");
    }
    HttpSourceConfig source = config.getSource();
    Map<String, String> headers = new LinkedHashMap<String, String>();
    for (Map.Entry<String, String> e : source.getHeaders().entrySet()) {
      headers.put(e.getKey(), VariableResolver.substitute(e.getValue(), variables));
    }
    List<JsonNode> listed = listFilings(source, headers);
    List<Report> reports = reportsToRead(listed);
    if (reports.isEmpty()) {
      throw new GovDataException(TABLE + ": the FEC lists no Form 13 filing with a file to read ("
          + listed.size() + " filings listed)");
    }

    // docquery.fec.gov serves public files and is not given the API key.
    Map<String, String> fileHeaders = new LinkedHashMap<String, String>();
    fileHeaders.put("User-Agent", headers.get("User-Agent"));
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (Report report : reports) {
      String content =
          new String(download(report.fileUrl, fileHeaders, source.getRateLimit()), ENCODING);
      List<Map<String, Object>> parsed = parse(content, report);
      LOGGER.info("{}: filing {} ({} {} {}) has {} itemized donations and refunds", TABLE,
          report.fileNumber, report.committeeId, report.reportType, report.coverageStartDate,
          parsed.size());
      rows.addAll(parsed);
    }
    return rows.iterator();
  }

  private static List<JsonNode> listFilings(HttpSourceConfig source, Map<String, String> headers)
      throws IOException {
    List<JsonNode> out = new ArrayList<JsonNode>();
    int page = 1;
    int pages;
    long count;
    do {
      StringBuilder url = new StringBuilder(source.getUrl()).append("?page=").append(page);
      for (Map.Entry<String, String> e : source.getParameters().entrySet()) {
        url.append('&').append(e.getKey()).append('=').append(encode(e.getValue()));
      }
      JsonNode root =
          MAPPER.readTree(download(url.toString(), headers, source.getRateLimit()));
      JsonNode pagination = root.path("pagination");
      JsonNode results = root.path("results");
      if (!pagination.path("pages").isInt() || !results.isArray()) {
        throw new GovDataException(TABLE + ": not a filings listing: " + url);
      }
      pages = pagination.path("pages").asInt();
      count = pagination.path("count").asLong();
      for (JsonNode filing : results) {
        out.add(filing);
      }
      page++;
    } while (page <= pages);
    if (out.size() != count) {
      throw new GovDataException(TABLE + ": the filings listing returned " + out.size()
          + " of " + count + " filings");
    }
    return out;
  }

  private static String encode(String value) {
    try {
      return URLEncoder.encode(value, "UTF-8");
    } catch (UnsupportedEncodingException e) {
      throw new GovDataException("UTF-8 is not supported", e);
    }
  }

  private static byte[] download(String url, Map<String, String> headers,
      HttpSourceConfig.RateLimitConfig rateLimit) throws IOException {
    SharedHttpClient.Response conn = RetryableHttp.openWithRetry(url, headers, rateLimit, true);
    try (InputStream in = conn.getInputStream()) {
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      byte[] buffer = new byte[65536];
      for (int n = in.read(buffer); n >= 0; n = in.read(buffer)) {
        bytes.write(buffer, 0, n);
      }
      return bytes.toByteArray();
    } finally {
      conn.disconnect();
    }
  }

  /** One report to read: the filing chosen for it and what the listing says about it. */
  static final class Report {
    final String committeeId;
    final String committeeName;
    final long fileNumber;
    final String fileUrl;
    final String reportType;
    final String coverageStartDate;
    final String coverageEndDate;
    final String filingDate;
    final int inaugurationYear;
    final boolean laterAmendmentNotItemized;

    Report(JsonNode filing, int inaugurationYear, boolean laterAmendmentNotItemized) {
      this.committeeId = required(filing, "committee_id");
      this.committeeName = required(filing, "committee_name").trim();
      this.fileNumber = filing.path("file_number").asLong();
      this.fileUrl = required(filing, "fec_url");
      this.reportType = required(filing, "report_type");
      this.coverageStartDate = day(required(filing, "coverage_start_date"));
      this.coverageEndDate = day(required(filing, "coverage_end_date"));
      this.filingDate = day(required(filing, "receipt_date"));
      this.inaugurationYear = inaugurationYear;
      this.laterAmendmentNotItemized = laterAmendmentNotItemized;
    }
  }

  private static String required(JsonNode filing, String field) {
    JsonNode value = filing.path(field);
    if (value.isNull() || value.isMissingNode() || value.asText().isEmpty()) {
      throw new GovDataException(TABLE + ": filing " + filing.path("file_number").asText()
          + " of " + filing.path("committee_id").asText() + " has no " + field);
    }
    return value.asText();
  }

  private static String day(String timestamp) {
    return timestamp.substring(0, 10);
  }

  private static boolean hasFile(JsonNode filing) {
    return !filing.path("fec_url").isNull() && !filing.path("fec_url").asText("").isEmpty();
  }

  /** The newest filing with a file for each report, in file number order. */
  static List<Report> reportsToRead(Collection<JsonNode> listed) {
    Map<String, JsonNode> chosen = new LinkedHashMap<String, JsonNode>();
    Map<String, String> newestReceipt = new HashMap<String, String>();
    // The year the committee's first reporting period opens, from which its inauguration follows.
    Map<String, Integer> firstYear = new HashMap<String, Integer>();
    for (JsonNode filing : listed) {
      String coverageStart = filing.path("coverage_start_date").asText("");
      String receipt = filing.path("receipt_date").asText("");
      String key = filing.path("committee_id").asText() + '|'
          + filing.path("report_type").asText() + '|' + coverageStart;
      String newest = newestReceipt.get(key);
      if (newest == null || receipt.compareTo(newest) > 0) {
        newestReceipt.put(key, receipt);
      }
      if (!hasFile(filing)) {
        continue;
      }
      JsonNode current = chosen.get(key);
      if (current == null
          || filing.path("file_number").asLong() > current.path("file_number").asLong()) {
        chosen.put(key, filing);
      }
      String committee = required(filing, "committee_id");
      int year = Integer.parseInt(required(filing, "coverage_start_date").substring(0, 4));
      Integer first = firstYear.get(committee);
      if (first == null || year < first.intValue()) {
        firstYear.put(committee, year);
      }
    }
    List<Report> out = new ArrayList<Report>();
    for (Map.Entry<String, JsonNode> e : chosen.entrySet()) {
      JsonNode filing = e.getValue();
      int first = firstYear.get(filing.path("committee_id").asText());
      // Inaugurations are in the years that leave 1 when divided by 4 (2009, 2013, ... 2025).
      int inaugurationYear = first + Math.floorMod(1 - first, 4);
      out.add(
          new Report(filing, inaugurationYear,
              newestReceipt.get(e.getKey())
                  .compareTo(filing.path("receipt_date").asText()) > 0));
    }
    Collections.sort(out, (a, b) -> Long.compare(a.fileNumber, b.fileNumber));
    return out;
  }

  /** The donation ({@code F132}) and refund ({@code F133}) records of one filing file. */
  static List<Map<String, Object>> parse(String content, Report report) {
    String[] lines = content.split("\r?\n");
    String[] header = lines[0].split(FIELD_SEPARATOR, -1);
    if (header.length < 3 || !"HDR".equals(header[0])) {
      throw new GovDataException(TABLE + ": " + report.fileUrl + " has no HDR record");
    }
    boolean paper = header[1].startsWith("P3");
    if (!paper && !("FEC".equals(header[1]) && header[2].matches("[678]\\..*"))) {
      throw new GovDataException(TABLE + ": " + report.fileUrl
          + " is in an unknown format: " + header[1] + ' ' + header[2]);
    }
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    boolean coverRecord = false;
    boolean inText = false;
    for (int i = 1; i < lines.length; i++) {
      String line = lines[i];
      if (inText) {
        inText = !line.startsWith("[ENDTEXT]");
        continue;
      }
      if (line.startsWith("[BEGINTEXT]")) {
        inText = true;
        continue;
      }
      if (line.trim().isEmpty()) {
        continue;
      }
      String[] f = line.split(FIELD_SEPARATOR, -1);
      String form = f[0];
      if ("F13N".equals(form) || "F13A".equals(form) || "F13T".equals(form)) {
        coverRecord = true;
      } else if ("F132".equals(form) || "F133".equals(form)) {
        boolean refund = "F133".equals(form);
        Map<String, Object> row = paper ? paperRow(f, refund, report)
            : electronicRow(f, refund, report);
        row.put("line_number", i + 1);
        out.add(row);
      } else if (!"TEXT".equals(form)) {
        throw new GovDataException(TABLE + ": " + report.fileUrl + " line " + (i + 1)
            + " has the unknown record type " + form);
      }
    }
    if (!coverRecord) {
      throw new GovDataException(TABLE + ": " + report.fileUrl + " has no Form 13 cover record");
    }
    return out;
  }

  private static Map<String, Object> electronicRow(String[] f, boolean refund, Report report) {
    requireFields(f, 19, report);
    Map<String, Object> row = base(refund, report);
    String code = text(f, 5);
    String organization = text(f, 6);
    row.put("transaction_id", text(f, 2));
    row.put("entity_type_code", code);
    row.put("donor_name",
        organization != null ? organization : personName(f, 7, 8, 9, 11));
    row.put("donor_type", donorType(code, organization, report));
    row.put("city", text(f, 14));
    row.put("state", text(f, 15));
    row.put("zip_code", text(f, 16));
    row.put("transaction_date", date(text(f, 17), report));
    row.put("amount", signed(amount(text(f, 18), report), refund));
    // A refund record carries no aggregate: its memo code follows the amount directly.
    row.put("aggregate_amount", refund ? null : amount(text(f, 19), report));
    row.put("is_memo", "X".equalsIgnoreCase(text(f, refund ? 19 : 20)));
    row.put("memo_text", text(f, refund ? 20 : 21));
    return row;
  }

  private static Map<String, Object> paperRow(String[] f, boolean refund, Report report) {
    requireFields(f, 15, report);
    Map<String, Object> row = base(refund, report);
    String organization = text(f, 2);
    row.put("transaction_id", null);
    row.put("entity_type_code", null);
    row.put("donor_name",
        organization != null ? organization : personName(f, 3, 4, 5, 7));
    row.put("donor_type",
        organization == null ? "individual"
            : isUnitemizedTotal(organization) ? "unitemized_total" : "organization");
    row.put("city", text(f, 10));
    row.put("state", text(f, 11));
    row.put("zip_code", text(f, 12));
    row.put("transaction_date", date(text(f, 13), report));
    row.put("amount", signed(amount(text(f, 14), report), refund));
    row.put("aggregate_amount", null);
    row.put("is_memo", Boolean.FALSE);
    row.put("memo_text", null);
    return row;
  }

  private static Map<String, Object> base(boolean refund, Report report) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("inauguration_year", report.inaugurationYear);
    row.put("committee_id", report.committeeId);
    row.put("committee_name", report.committeeName);
    row.put("file_number", report.fileNumber);
    row.put("report_type", report.reportType);
    row.put("coverage_start_date", report.coverageStartDate);
    row.put("coverage_end_date", report.coverageEndDate);
    row.put("filing_date", report.filingDate);
    row.put("later_amendment_not_itemized", report.laterAmendmentNotItemized);
    row.put("transaction_type", refund ? "refund" : "donation");
    return row;
  }

  private static void requireFields(String[] f, int count, Report report) {
    if (f.length < count) {
      throw new GovDataException(TABLE + ": " + report.fileUrl + " has a " + f[0]
          + " record of " + f.length + " fields; expected at least " + count);
    }
  }

  /** The trimmed field, without the quotes the paper transcription puts around some values. */
  private static String text(String[] f, int index) {
    if (index >= f.length) {
      return null;
    }
    String value = f[index].trim();
    if (value.length() > 1 && value.startsWith("\"") && value.endsWith("\"")) {
      value = value.substring(1, value.length() - 1).replace("\"\"", "\"").trim();
    }
    return value.isEmpty() ? null : value;
  }

  private static String personName(String[] f, int last, int first, int middle, int suffix) {
    StringBuilder given = new StringBuilder();
    for (String part : new String[] {text(f, first), text(f, middle), text(f, suffix)}) {
      if (part != null) {
        given.append(given.length() == 0 ? "" : " ").append(part);
      }
    }
    String family = text(f, last);
    if (family == null) {
      return given.length() == 0 ? null : given.toString();
    }
    return given.length() == 0 ? family : family + ", " + given;
  }

  private static String donorType(String code, String organization, Report report) {
    if (organization != null && isUnitemizedTotal(organization)) {
      return "unitemized_total";
    }
    if ("IND".equals(code) || "CAN".equals(code)) {
      return "individual";
    }
    if ("ORG".equals(code)) {
      return "organization";
    }
    if ("PAC".equals(code) || "COM".equals(code) || "CCM".equals(code)) {
      return "committee";
    }
    if ("PTY".equals(code)) {
      return "party";
    }
    throw new GovDataException(TABLE + ": " + report.fileUrl + " has the unknown entity type "
        + code);
  }

  /** Some committees report their unitemized donations as one record under this name. */
  private static boolean isUnitemizedTotal(String name) {
    return name.toUpperCase(Locale.ROOT).startsWith("UNITEMIZED");
  }

  private static String date(String value, Report report) {
    if (value == null) {
      return null;
    }
    if (!FILING_DATE.matcher(value).matches()) {
      throw new GovDataException(TABLE + ": " + report.fileUrl + " has the date " + value);
    }
    return value.substring(0, 4) + '-' + value.substring(4, 6) + '-' + value.substring(6);
  }

  private static Double amount(String value, Report report) {
    if (value == null) {
      return null;
    }
    try {
      return Double.valueOf(value);
    } catch (NumberFormatException e) {
      throw new GovDataException(TABLE + ": " + report.fileUrl + " has the amount " + value, e);
    }
  }

  /** A refund takes money back, so it is stored with the opposite sign to the one filed. */
  private static Double signed(Double filed, boolean refund) {
    if (filed == null || !refund) {
      return filed;
    }
    return -filed;
  }
}
