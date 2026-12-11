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

import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.ModelOperand;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.govdata.HeadedPageSession;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.Charset;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Maps FDIC BankFind Suite {@code /banks/failures} records into {@code failures} rows and adds
 * the closings that FDIC's Failed Bank List carries but the API does not yet publish. PK is
 * ({@code fail_date}, {@code institution_name}, {@code city}, {@code state_abbr}); windowed by
 * {@code FAILYR}. {@code cert} is nullable — some very old records carry no CERT.
 *
 * <p>The API also returns open-bank assistance transactions, in which the institution did not
 * close; {@code transaction_type} separates them from failures. The Failed Bank List holds
 * failures only.
 *
 * <p>A failure is matched between the two sources on ({@code cert}, {@code fail_date}); the API
 * row wins. A list-only row has no {@code id} and no financial figures.
 */
public class FdicFailuresTransformer extends AbstractFdicTransformer {

  static final String FAILED_BANK_LIST_URL =
      "https://www.fdic.gov/bank-failures/download-data.csv";

  /** The Failed Bank List starts on 2000-10-01. */
  private static final int LIST_FIRST_YEAR = 2000;

  private static final List<String> BROWSER_SETTINGS =
      Arrays.asList("browserNodeCommand", "browserScript", "browserEntryPageUrl",
          "browserRequestDelayMs", "browserChromeExecutable");

  private static final String NO_ACQUIRER = "No Acquirer";

  /** The value the API puts in a BID* field when there is no acquiring institution. */
  private static final String API_NO_ACQUIRER = "0";

  private static final List<String> LIST_HEADER =
      Arrays.asList("Bank Name", "City", "State", "Cert", "Acquiring Institution",
          "Closing Date", "Fund");

  private static final DateTimeFormatter LIST_DATE_FORMAT =
      new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d-MMM-yy")
          .toFormatter(Locale.US);

  private String failedBankList;

  @Override protected void mapRow(JsonNode rec, ObjectNode row) {
    putInt(row, "id", rec, "ID");
    putLong(row, "cert", rec, "CERT");
    putText(row, "institution_name", rec, "NAME");
    putText(row, "city", rec, "CITY");
    putText(row, "state_abbr", rec, "PSTALP");
    putFdicDate(row, "fail_date", rec, "FAILDATE");
    putText(row, "resolution_type", rec, "RESTYPE1");
    putLong(row, "deposits_at_failure_thousands", rec, "QBFDEP");
    putLong(row, "assets_at_failure_thousands", rec, "QBFASSET");
    putAcquirer(row, "acquirer_name", rec, "BIDNAME");
    putAcquirer(row, "acquirer_city", rec, "BIDCITY");
    putAcquirer(row, "acquirer_state_abbr", rec, "BIDSTATE");
    putDouble(row, "cost_thousands", rec, "COST");
    putText(row, "transaction_type", rec, "RESTYPE");
  }

  private static void putAcquirer(ObjectNode row, String col, JsonNode rec, String field) {
    if (API_NO_ACQUIRER.equals(text(rec, field))) {
      row.putNull(col);
    } else {
      putText(row, col, rec, field);
    }
  }

  @Override protected void appendRows(ArrayNode rows, RequestContext context) {
    String offset = context.getParameters().get("offset");
    if (offset != null && !"0".equals(offset)) {
      return;
    }
    String year = context.getDimensionValues().get("year");
    if (year == null) {
      throw new IllegalStateException("FDIC failures fetch has no 'year' dimension");
    }
    int failYear = Integer.parseInt(year);
    if (failYear < LIST_FIRST_YEAR) {
      return;
    }
    if (failedBankList == null) {
      failedBankList = fetchFailedBankList();
    }
    appendListRows(rows, failedBankList, failYear);
  }

  /** Appends the list's failures of {@code year} that {@code rows} does not already hold. */
  static void appendListRows(ArrayNode rows, String csv, int year) {
    Set<String> published = new HashSet<String>();
    for (JsonNode row : rows) {
      published.add(row.path("cert").asText() + '|' + row.path("fail_date").asText());
    }
    for (String[] fields : parseList(csv)) {
      LocalDate closed = LocalDate.parse(fields[5], LIST_DATE_FORMAT);
      long cert = Long.parseLong(fields[3]);
      if (closed.getYear() != year || published.contains(cert + "|" + closed)) {
        continue;
      }
      ObjectNode row = MAPPER.createObjectNode();
      row.putNull("id");
      row.put("cert", cert);
      row.put("institution_name", fields[0]);
      row.put("city", fields[1]);
      row.put("state_abbr", fields[2]);
      row.put("fail_date", closed.toString());
      row.putNull("resolution_type");
      row.putNull("deposits_at_failure_thousands");
      row.putNull("assets_at_failure_thousands");
      if (NO_ACQUIRER.equals(fields[4])) {
        row.putNull("acquirer_name");
      } else {
        row.put("acquirer_name", fields[4]);
      }
      row.putNull("acquirer_city");
      row.putNull("acquirer_state_abbr");
      row.putNull("cost_thousands");
      row.put("transaction_type", "FAILURE");
      rows.add(row);
    }
  }

  /** Parses the list into trimmed records, rejecting a body whose header is not the list's. */
  private static List<String[]> parseList(String csv) {
    List<String[]> records = new ArrayList<String[]>();
    try (BufferedReader reader = new BufferedReader(new StringReader(csv))) {
      String line = CsvRecordReader.readRecord(reader);
      if (line == null || !LIST_HEADER.equals(Arrays.asList(trimmedFields(line)))) {
        throw new IllegalStateException("Unexpected FDIC Failed Bank List header: " + line);
      }
      while ((line = CsvRecordReader.readRecord(reader)) != null) {
        if (line.trim().isEmpty()) {
          continue;
        }
        String[] fields = trimmedFields(line);
        if (fields.length != LIST_HEADER.size()) {
          throw new IllegalStateException("Malformed FDIC Failed Bank List record: " + line);
        }
        records.add(fields);
      }
    } catch (IOException e) {
      throw new IllegalStateException("Cannot read the FDIC Failed Bank List", e);
    }
    return records;
  }

  /** The list pads its header cells with no-break spaces, which {@link String#trim} keeps. */
  private static String[] trimmedFields(String record) {
    List<String> fields = CsvRecordReader.splitFields(record, ',');
    String[] trimmed = new String[fields.size()];
    for (int i = 0; i < trimmed.length; i++) {
      trimmed[i] = fields.get(i).replace('\u00a0', ' ').trim();
    }
    return trimmed;
  }

  private static String fetchFailedBankList() {
    try {
      byte[] body = HeadedPageSession.get(browserSettings()).fetchBytes(FAILED_BANK_LIST_URL);
      if (body == null) {
        throw new IllegalStateException("HTTP 404 from " + FAILED_BANK_LIST_URL);
      }
      // The list is served as windows-1252, whatever its Content-Type declares.
      return new String(body, Charset.forName("windows-1252"));
    } catch (IOException e) {
      throw new IllegalStateException("Cannot fetch " + FAILED_BANK_LIST_URL, e);
    }
  }

  /** The schema's {@code failedBankListBrowser} block, with absent entries left out. */
  static Map<String, String> browserSettings() {
    Map<String, String> settings = new HashMap<String, String>();
    for (String name : BROWSER_SETTINGS) {
      String value = ModelOperand.getString("banking.failedBankListBrowser." + name);
      if (value != null) {
        settings.put(name, value);
      }
    }
    return settings;
  }
}
