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
import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.housing.HmdaLoanLevelAggregateProvider.ResumableHttpStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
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
 * DataProvider for {@code ag.aphis_inspection_reports}: USDA APHIS Animal Care inspection
 * reports, read from the Data Liberation Project's compilation of the APHIS Public Search Tool
 * ({@code data/combined/inspections.csv} in
 * {@code github.com/data-liberation-project/aphis-inspection-reports}).
 *
 * <p>APHIS offers no bulk download, and its search tool serves at most 2,100 results for any one
 * search, so the third-party file is loaded instead: one request for the whole list.
 *
 * <p>The file accumulates what the project has captured. A report's fields are as APHIS
 * published them when it was captured, so a later change of licensee name or customer number is
 * not reflected, and a report APHIS has since withdrawn or reissued stays in the file. Where
 * APHIS renumbered a customer the file repeats the report once per customer number under one
 * {@code hash_id}; the row with the higher (later assigned) number is kept.
 *
 * <p>A load fails rather than publishing less than the source holds: the transfer must match
 * its {@code Content-Length}, every record must have the header's field count, and the file
 * must hold at least {@link #MIN_REPORTS} reports. The table's
 * {@code failOnPartitionShrink} setting compares it with what is already loaded.
 */
public class AphisInspectionReportsProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(AphisInspectionReportsProvider.class);

  private static final String LABEL = "APHIS inspections (Data Liberation Project)";
  private static final String USER_AGENT = "Apache-Calcite-GovData/1.0";
  private static final int TIMEOUT_MS = 60_000;
  private static final long BACKOFF_MS = 5_000L;
  /** The file held 122,225 distinct reports in December 2026 and only grows. */
  static final int MIN_REPORTS = 115_000;

  private static final Pattern REPORT_ID = Pattern.compile("[?&]ids=([^&]+)");
  /** The project's marker for reports already published when it began tracking. */
  private static final String SEED_DISCOVERY = "1970-01-01";
  /** What the file holds in place of a link for a report that has no PDF yet. */
  private static final String LINK_PLACEHOLDER = "placeholder";

  /** Output column to source column, for the text columns copied through. */
  private static final String[][] TEXT_COLUMNS = {
      {"cert_number", "web_certNumber"},
      {"cert_type", "web_certType"},
      {"customer_number", "web_customerNumber"},
      {"legal_name", "web_legalName"},
      {"site_name", "web_siteName"},
      {"city", "web_city"},
      {"state", "web_state"},
      {"zip", "web_zip"}};
  private static final String[][] COUNT_COLUMNS = {
      {"critical", "web_critical"},
      {"non_critical", "web_nonCritical"},
      {"direct", "web_direct"},
      {"teachable_moments", "web_teachableMoments"}};

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String url = config.getSource().getUrl();
    // A cache entry is trusted on existence alone, so it is named for this version of the file.
    String version = etag(url);
    try (InputStream in = rawCache.openStream(url + "#" + version,
        () -> ResumableHttpStream.open(LABEL, USER_AGENT, url, BACKOFF_MS));
         BufferedReader reader =
             new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8), 1 << 16)) {
      List<Map<String, Object>> rows = parse(reader);
      if (rows.size() < MIN_REPORTS) {
        throw new IOException(LABEL + ": " + url + " holds " + rows.size()
            + " reports, expected at least " + MIN_REPORTS);
      }
      LOGGER.info("{}: {} reports", LABEL, rows.size());
      return rows.iterator();
    }
  }

  private static String etag(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
    conn.setConnectTimeout(TIMEOUT_MS);
    conn.setReadTimeout(TIMEOUT_MS);
    conn.setRequestMethod("HEAD");
    conn.setRequestProperty("User-Agent", USER_AGENT);
    try {
      int status = conn.getResponseCode();
      String etag = conn.getHeaderField("ETag");
      if (status != HttpURLConnection.HTTP_OK || etag == null) {
        throw new IOException(LABEL + ": HTTP " + status + ", ETag " + etag + " from " + url);
      }
      return etag;
    } finally {
      conn.disconnect();
    }
  }

  /** Parses the CSV into one row per report. */
  static List<Map<String, Object>> parse(BufferedReader reader) throws IOException {
    String header = CsvRecordReader.readRecord(reader);
    if (header == null) {
      throw new IOException(LABEL + ": the file is empty");
    }
    List<String> names = CsvRecordReader.splitFields(header, ',');
    Map<String, Integer> columns = new HashMap<String, Integer>();
    for (int i = 0; i < names.size(); i++) {
      columns.put(names.get(i), i);
    }

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Map<String, Integer> positions = new HashMap<String, Integer>();
    long record = 1;
    String line;
    while ((line = CsvRecordReader.readRecord(reader)) != null) {
      record++;
      List<String> fields = CsvRecordReader.splitFields(line, ',');
      if (fields.size() != names.size()) {
        throw new IOException(LABEL + " record " + record + ": " + fields.size()
            + " fields, header has " + names.size());
      }
      Map<String, Object> row = row(fields, columns, record);
      String recordId = (String) row.get("record_id");
      if (recordId == null) {
        rows.add(row);
        continue;
      }
      Integer position = positions.get(recordId);
      if (position == null) {
        positions.put(recordId, rows.size());
        rows.add(row);
        continue;
      }
      Map<String, Object> held = rows.get(position);
      requireSameReport(held, row, record);
      if (customerNumber(row) > customerNumber(held)) {
        rows.set(position, row);
      }
    }
    return rows;
  }

  private static Map<String, Object> row(List<String> fields, Map<String, Integer> columns,
      long record) throws IOException {
    String date = value(fields, columns, "web_inspectionDate");
    if (date == null || date.length() != 10) {
      throw new IOException(LABEL + " record " + record + ": inspection date " + date);
    }
    String discovered = value(fields, columns, "discovered");
    if (discovered == null || discovered.length() < 10) {
      throw new IOException(LABEL + " record " + record + ": discovered " + discovered);
    }
    String firstSeen = discovered.substring(0, 10);

    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("year", Integer.valueOf(date.substring(0, 4)));
    row.put("record_id", value(fields, columns, "hash_id"));
    String link = value(fields, columns, "web_reportLink");
    if (LINK_PLACEHOLDER.equals(link)) {
      link = null;
    }
    String id = null;
    if (link != null) {
      Matcher m = REPORT_ID.matcher(link);
      if (!m.find()) {
        throw new IOException(LABEL + " record " + record + ": report link without ids=: " + link);
      }
      id = m.group(1);
    }
    row.put("inspection_id", id);
    row.put("inspection_date", date);
    for (String[] column : TEXT_COLUMNS) {
      row.put(column[0], value(fields, columns, column[1]));
    }
    row.put("report_url", link);
    for (String[] column : COUNT_COLUMNS) {
      String count = value(fields, columns, column[1]);
      if (count == null) {
        throw new IOException(LABEL + " record " + record + ": no " + column[1]);
      }
      row.put(column[0], Integer.valueOf(count));
    }
    row.put("first_seen_date", SEED_DISCOVERY.equals(firstSeen) ? null : firstSeen);
    return row;
  }

  /** Rows sharing a {@code hash_id} are one report only if the inspection itself agrees. */
  private static void requireSameReport(Map<String, Object> held, Map<String, Object> row,
      long record) throws IOException {
    boolean same = held.get("inspection_date").equals(row.get("inspection_date"));
    for (String[] column : COUNT_COLUMNS) {
      same &= held.get(column[0]).equals(row.get(column[0]));
    }
    if (!same) {
      throw new IOException(LABEL + " record " + record + ": hash_id " + row.get("record_id")
          + " repeats with a different inspection date or item counts");
    }
  }

  private static long customerNumber(Map<String, Object> row) {
    String number = (String) row.get("customer_number");
    return number == null ? -1L : Long.parseLong(number);
  }

  private static String value(List<String> fields, Map<String, Integer> columns, String name)
      throws IOException {
    Integer index = columns.get(name);
    if (index == null) {
      throw new IOException(LABEL + ": the file has no column " + name);
    }
    String s = fields.get(index).trim();
    return s.isEmpty() ? null : s;
  }
}
