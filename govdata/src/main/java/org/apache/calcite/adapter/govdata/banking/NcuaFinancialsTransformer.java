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
package org.apache.calcite.adapter.govdata.banking;

import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Streaming transformer for NCUA's quarterly "5300 Call Report" bulk zip — one row per credit
 * union per calendar quarter, joining three members of the zip on {@code JOIN_NUMBER}:
 * {@code FOICU.txt} (name and location), {@code FS220.txt} and {@code FS220A.txt} (account
 * values, one column per 5300 account code).
 *
 * <p>{@code JOIN_NUMBER} is NCUA's internal identifier and stays with a credit union when its
 * charter number changes. In the first three quarters of 1996, {@code FOICU.txt} lists some
 * credit unions under the former charter number while the account members use the new one,
 * so the charter number cannot join them. {@code cu_number} comes from {@code FS220.txt}.
 *
 * <p>The source URL in the schema is the publication root; the file name under it changed
 * several times, so {@link #zipPath} derives it from the quarter. Member names vary in case
 * and, for some quarters, sit in a nested directory, so members are matched by base name.
 *
 * <p>An account column that a quarter's file does not carry (net worth before the 2000 form,
 * for example) is null for that quarter. The columns present on every form (total assets,
 * members, loans, shares) are required, so a renamed account fails the run.
 */
public class NcuaFinancialsTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(NcuaFinancialsTransformer.class);

  /** Days after a quarter ends within which a missing zip means "not published yet". */
  static final int PUBLICATION_WINDOW_DAYS = 150;

  private static final String FOICU = "foicu.txt";
  private static final String FS220 = "fs220.txt";
  private static final String FS220A = "fs220a.txt";

  /** Output column, account code; counts carried on every quarter's form. */
  private static final String[][] REQUIRED_COUNTS = {
      {"members", "ACCT_083"},
      {"loan_count", "ACCT_025A"},
  };

  /** Output column, account code; dollar amounts carried on every quarter's form. */
  private static final String[][] REQUIRED_AMOUNTS = {
      {"total_assets", "ACCT_010"},
      {"total_loans", "ACCT_025B"},
      {"total_shares_and_deposits", "ACCT_018"},
      {"total_shares", "ACCT_013"},
  };

  /** Output column, account code; counts absent from some quarters' forms. */
  private static final String[][] OPTIONAL_COUNTS = {
      {"full_time_employees", "ACCT_564A"},
      {"part_time_employees", "ACCT_564B"},
  };

  /** Output column, account code; dollar amounts absent from some quarters' forms. */
  private static final String[][] OPTIONAL_AMOUNTS = {
      {"net_worth", "ACCT_997"},
      {"delinquent_loans", "ACCT_041B"},
      {"charge_offs_ytd", "ACCT_550"},
      {"recoveries_ytd", "ACCT_551"},
      {"net_income_ytd", "ACCT_661A"},
      {"borrowings", "ACCT_860C"},
  };

  /** Net worth ratio, published in basis points. */
  private static final String NET_WORTH_RATIO_ACCOUNT = "ACCT_998";

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    final int year = Integer.parseInt(context.getDimensionValues().get("year"));
    final int quarter = Integer.parseInt(context.getDimensionValues().get("quarter"));
    final String url = context.getUrl() + "/" + zipPath(year, quarter);

    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(300000);
    conn.setInstanceFollowRedirects(true);
    NetworkOutageWait.connect(conn);
    int code = conn.getResponseCode();
    if (code == 404 && awaitingPublication(year, quarter, LocalDate.now(ZoneOffset.UTC))) {
      LOGGER.info("NCUA: {}-Q{} not published yet ({})", year, quarter, url);
      return Collections.<Map<String, Object>>emptyIterator();
    }
    if (code < 200 || code >= 300) {
      throw new IOException("NCUA call report download HTTP " + code + ": " + url);
    }
    try (InputStream body = CompleteBody.of(conn)) {
      List<Map<String, Object>> rows = parseZip(body, year, quarter);
      LOGGER.info("NCUA: {} credit unions for {}-Q{}", rows.size(), year, quarter);
      return rows.iterator();
    }
  }

  /** Path of one quarter's zip under {@code ncua.gov/files/publications}. */
  static String zipPath(int year, int quarter) {
    String month = String.format(Locale.ROOT, "%02d", quarter * 3);
    if (year >= 2016) {
      return "analysis/call-report-data-" + year + "-" + month + ".zip";
    }
    if (year == 2015 && quarter > 1) {
      return "analysis/Call-Report-Data-2015-" + month + ".zip";
    }
    if (year == 2013 && quarter == 2) {
      return "data-apps/5300Data0613Final.zip";
    }
    // The June and December 2010 files are published with a capitalised extension.
    String extension = year == 2010 && quarter % 2 == 0 ? ".Zip" : ".zip";
    return "data-apps/QCR" + year + month + extension;
  }

  static boolean awaitingPublication(int year, int quarter, LocalDate today) {
    LocalDate quarterEnd = LocalDate.of(year, quarter * 3, 1).plusMonths(1).minusDays(1);
    return today.isBefore(quarterEnd.plusDays(PUBLICATION_WINDOW_DAYS));
  }

  /** Reads the three members and joins them, one row per {@code FS220.txt} record. */
  static List<Map<String, Object>> parseZip(InputStream body, int year, int quarter)
      throws IOException {
    Map<String, Map<String, Map<String, String>>> members =
        new HashMap<String, Map<String, Map<String, String>>>();
    ZipInputStream zip = new ZipInputStream(body);
    ZipEntry entry;
    while (members.size() < 3 && (entry = zip.getNextEntry()) != null) {
      String name = entry.getName();
      String base = name.substring(name.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
      if (FOICU.equals(base) || FS220.equals(base) || FS220A.equals(base)) {
        // Not closed: closing the reader would close the whole zip stream.
        members.put(base,
            readMember(new BufferedReader(
                new InputStreamReader(zip, StandardCharsets.ISO_8859_1)), name));
      }
    }
    String label = year + "-Q" + quarter;
    for (String required : new String[] {FOICU, FS220, FS220A}) {
      if (!members.containsKey(required)) {
        throw new IOException("NCUA zip for " + label + " has no member " + required);
      }
    }

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (Map.Entry<String, Map<String, String>> record : members.get(FS220).entrySet()) {
      String joinNumber = record.getKey();
      Map<String, String> profile = members.get(FOICU).get(joinNumber);
      Map<String, String> schedule = members.get(FS220A).get(joinNumber);
      if (profile == null || schedule == null) {
        throw new IOException("NCUA " + label + ": JOIN_NUMBER " + joinNumber + " is in "
            + FS220 + " but not in " + (profile == null ? FOICU : FS220A));
      }
      Map<String, String> accounts = new HashMap<String, String>(record.getValue());
      accounts.putAll(schedule);
      rows.add(mapRow(profile, accounts, year, quarter));
    }
    if (rows.isEmpty()) {
      throw new IOException("NCUA zip for " + label + " has no records in " + FS220);
    }
    return rows;
  }

  /** Records of one member keyed by {@code JOIN_NUMBER}, each a map from upper-cased header. */
  private static Map<String, Map<String, String>> readMember(BufferedReader reader,
      String member) throws IOException {
    String headerLine = CsvRecordReader.readRecord(reader);
    if (headerLine == null) {
      throw new IOException("NCUA zip member is empty: " + member);
    }
    List<String> headers = new ArrayList<String>();
    for (String header : CsvRecordReader.splitFields(headerLine, ',')) {
      headers.add(header.trim().toUpperCase(Locale.ROOT));
    }
    Map<String, Map<String, String>> records = new LinkedHashMap<String, Map<String, String>>();
    String line;
    while ((line = CsvRecordReader.readRecord(reader)) != null) {
      if (line.trim().isEmpty()) {
        continue;
      }
      List<String> fields = CsvRecordReader.splitFields(line, ',');
      if (fields.size() != headers.size()) {
        throw new IOException("NCUA " + member + ": record has " + fields.size()
            + " fields, header has " + headers.size());
      }
      Map<String, String> values = new HashMap<String, String>();
      for (int i = 0; i < headers.size(); i++) {
        String value = fields.get(i).trim();
        if (!value.isEmpty()) {
          values.put(headers.get(i), value);
        }
      }
      String joinNumber = values.get("JOIN_NUMBER");
      if (joinNumber == null || !values.containsKey("CU_NUMBER")) {
        throw new IOException("NCUA " + member + ": record without JOIN_NUMBER or CU_NUMBER");
      }
      if (records.put(joinNumber, values) != null) {
        throw new IOException(
            "NCUA " + member + ": JOIN_NUMBER " + joinNumber + " appears twice");
      }
    }
    return records;
  }

  private static Map<String, Object> mapRow(Map<String, String> profile,
      Map<String, String> accounts, int year, int quarter) throws IOException {
    checkCycleDate(accounts.get("CYCLE_DATE"), year, quarter);
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("year", year);
    row.put("quarter", quarter);
    row.put("cycle", String.format(Locale.ROOT, "%d-%02d", year, quarter * 3));
    row.put("cu_number", wholeNumber(accounts.get("CU_NUMBER")));
    row.put("join_number", wholeNumber(accounts.get("JOIN_NUMBER")));
    row.put("cu_name", profile.get("CU_NAME"));
    row.put("city", profile.get("CITY"));
    row.put("state_abbr", profile.get("STATE"));
    row.put("zip", profile.get("ZIP_CODE"));
    row.put("charter_type_code", smallNumber(profile.get("CU_TYPE")));
    row.put("rssd_id", wholeNumber(profile.get("RSSD")));
    row.put("year_opened", smallNumber(profile.get("YEAR_OPENED")));
    row.put("peer_group", smallNumber(profile.get("PEER_GROUP")));
    for (String[] account : REQUIRED_COUNTS) {
      row.put(account[0], wholeNumber(required(accounts, account[1], year, quarter)));
    }
    for (String[] account : REQUIRED_AMOUNTS) {
      row.put(account[0], amount(required(accounts, account[1], year, quarter)));
    }
    for (String[] account : OPTIONAL_COUNTS) {
      row.put(account[0], wholeNumber(accounts.get(account[1])));
    }
    for (String[] account : OPTIONAL_AMOUNTS) {
      row.put(account[0], amount(accounts.get(account[1])));
    }
    String basisPoints = accounts.get(NET_WORTH_RATIO_ACCOUNT);
    row.put("net_worth_ratio_pct", basisPoints == null ? null
        : Double.valueOf(new BigDecimal(basisPoints).movePointLeft(2).doubleValue()));
    return row;
  }

  private static String required(Map<String, String> accounts, String account,
      int year, int quarter) throws IOException {
    String value = accounts.get(account);
    if (value == null) {
      throw new IOException("NCUA " + year + "-Q" + quarter + ": credit union "
          + accounts.get("CU_NUMBER") + " has no " + account);
    }
    return value;
  }

  /** Rejects a file whose own {@code CYCLE_DATE} (M/d/yy or M/d/yyyy) is another quarter. */
  private static void checkCycleDate(String cycleDate, int year, int quarter) throws IOException {
    String[] parts = cycleDate == null ? new String[0] : cycleDate.split(" ")[0].split("/");
    if (parts.length != 3
        || Integer.parseInt(parts[0]) != quarter * 3
        || Integer.parseInt(parts[2]) % 100 != year % 100) {
      throw new IOException("NCUA zip for " + year + "-Q" + quarter
          + " carries CYCLE_DATE '" + cycleDate + "'");
    }
  }

  /** Parses a dollar amount; some credit unions report cents. */
  private static Double amount(String raw) {
    return raw == null ? null : Double.valueOf(new BigDecimal(raw).doubleValue());
  }

  private static Integer smallNumber(String raw) {
    Long value = wholeNumber(raw);
    return value == null ? null : Integer.valueOf(Math.toIntExact(value));
  }

  /** Parses a count or code, which some quarters write with a {@code .00} suffix. */
  private static Long wholeNumber(String raw) {
    if (raw == null || raw.trim().isEmpty()) {
      return null;
    }
    return Long.valueOf(new BigDecimal(raw.trim()).longValueExact());
  }
}
