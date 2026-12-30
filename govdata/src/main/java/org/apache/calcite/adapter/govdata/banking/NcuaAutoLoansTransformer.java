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
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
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
 * Streaming transformer for the vehicle-loan accounts of NCUA's quarterly 5300 Call Report
 * zip — one row per credit union per quarter, joining {@code FS220A.txt} (new and used
 * vehicle loan balances) and {@code FS220I.txt} (vehicle loans by delinquency bucket, and
 * charge-offs and recoveries) on {@code JOIN_NUMBER}. The zip path, download and parsing are
 * shared with {@link NcuaFinancialsTransformer}. Accounts a quarter's form does not carry are
 * null: the delinquency, charge-off and recovery accounts start with the 2013 forms.
 */
public class NcuaAutoLoansTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(NcuaAutoLoansTransformer.class);

  private static final String FS220A = "fs220a.txt";
  private static final String FS220I = "fs220i.txt";

  /** Output column, account code; dollar amounts, with C1 = new vehicle and C2 = used. */
  private static final String[][] AMOUNTS = {
      {"new_vehicle_loans", "ACCT_385"},
      {"new_vehicle_delinquent_30_59", "ACCT_020C1"},
      {"new_vehicle_delinquent_60_179", "ACCT_021C1"},
      {"new_vehicle_delinquent_180_359", "ACCT_022C1"},
      {"new_vehicle_delinquent_360_plus", "ACCT_023C1"},
      {"new_vehicle_delinquent_total", "ACCT_041C1"},
      {"new_vehicle_charge_offs_ytd", "ACCT_550C1"},
      {"new_vehicle_recoveries_ytd", "ACCT_551C1"},
      {"used_vehicle_loans", "ACCT_370"},
      {"used_vehicle_delinquent_30_59", "ACCT_020C2"},
      {"used_vehicle_delinquent_60_179", "ACCT_021C2"},
      {"used_vehicle_delinquent_180_359", "ACCT_022C2"},
      {"used_vehicle_delinquent_360_plus", "ACCT_023C2"},
      {"used_vehicle_delinquent_total", "ACCT_041C2"},
      {"used_vehicle_charge_offs_ytd", "ACCT_550C2"},
      {"used_vehicle_recoveries_ytd", "ACCT_551C2"},
  };

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    final int year = Integer.parseInt(context.getDimensionValues().get("year"));
    final int quarter = Integer.parseInt(context.getDimensionValues().get("quarter"));
    final String url = context.getUrl() + "/" + NcuaFinancialsTransformer.zipPath(year, quarter);

    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(300000);
    conn.setInstanceFollowRedirects(true);
    NetworkOutageWait.connect(conn);
    int code = conn.getResponseCode();
    if (code == 404
        && NcuaFinancialsTransformer.awaitingPublication(year, quarter,
            LocalDate.now(ZoneOffset.UTC))) {
      LOGGER.info("NCUA auto loans: {}-Q{} not published yet ({})", year, quarter, url);
      return Collections.<Map<String, Object>>emptyIterator();
    }
    if (code < 200 || code >= 300) {
      throw new IOException("NCUA call report download HTTP " + code + ": " + url);
    }
    try (InputStream body = CompleteBody.of(conn)) {
      List<Map<String, Object>> rows = parseZip(body, year, quarter);
      LOGGER.info("NCUA auto loans: {} credit unions for {}-Q{}", rows.size(), year, quarter);
      return rows.iterator();
    }
  }

  /** Reads FS220A and FS220I and joins them, one row per {@code FS220A.txt} record. */
  static List<Map<String, Object>> parseZip(InputStream body, int year, int quarter)
      throws IOException {
    Map<String, Map<String, Map<String, String>>> members =
        new HashMap<String, Map<String, Map<String, String>>>();
    ZipInputStream zip = new ZipInputStream(body);
    ZipEntry entry;
    while (members.size() < 2 && (entry = zip.getNextEntry()) != null) {
      String name = entry.getName();
      String base = name.substring(name.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
      if (FS220A.equals(base) || FS220I.equals(base)) {
        // Not closed: closing the reader would close the whole zip stream.
        members.put(base,
            NcuaFinancialsTransformer.readMember(new BufferedReader(
                new InputStreamReader(zip, StandardCharsets.ISO_8859_1)), name));
      }
    }
    String label = year + "-Q" + quarter;
    for (String required : new String[] {FS220A, FS220I}) {
      if (!members.containsKey(required)) {
        throw new IOException("NCUA zip for " + label + " has no member " + required);
      }
    }

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (Map.Entry<String, Map<String, String>> record : members.get(FS220A).entrySet()) {
      Map<String, String> accounts = new HashMap<String, String>(record.getValue());
      Map<String, String> delinquency = members.get(FS220I).get(record.getKey());
      if (delinquency == null) {
        throw new IOException("NCUA " + label + ": JOIN_NUMBER " + record.getKey() + " is in "
            + FS220A + " but not in " + FS220I);
      }
      accounts.putAll(delinquency);
      NcuaFinancialsTransformer.checkCycleDate(accounts.get("CYCLE_DATE"), year, quarter);
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", year);
      row.put("quarter", quarter);
      row.put("cycle", String.format(Locale.ROOT, "%d-%02d", year, quarter * 3));
      row.put("cu_number", NcuaFinancialsTransformer.wholeNumber(accounts.get("CU_NUMBER")));
      row.put("join_number", NcuaFinancialsTransformer.wholeNumber(accounts.get("JOIN_NUMBER")));
      for (String[] account : AMOUNTS) {
        row.put(account[0], NcuaFinancialsTransformer.amount(accounts.get(account[1])));
      }
      rows.add(row);
    }
    if (rows.isEmpty()) {
      throw new IOException("NCUA zip for " + label + " has no records in " + FS220A);
    }
    return rows;
  }
}
