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
package org.apache.calcite.adapter.govdata.fiscal;

import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * DataProvider for {@code earmark_projects_enacted}: GAO's "Tracking the Funds" dataset of every
 * Community Project Funding / Congressionally Directed Spending provision enacted for fiscal years
 * 2022-2024, one row per provision, read from the "Overall data" CSV inside GAO's zip. The zip's
 * by-requester CSV repeats a provision once per requester and is not read.
 */
public class GaoEarmarkProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(GaoEarmarkProvider.class);

  static final String ENTRY = "1. Overall data.csv";

  /** The first column is the unlabeled row index of GAO's export. */
  static final List<String> HEADER = Arrays.asList("", "OV_GAO_ID",
      "Fiscal Year of Appropriation", "Period of Availability",
      "Appropriations Subcommittee of Jurisdiction", "Agency", "Subunit", "Amount",
      "Project/Recipient", "Location", "Budget Account Name", "Budget Account Number",
      "Budget Function", "Requesting Member Info");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String url = config.getSource().getUrl();
    byte[] zip;
    try (InputStream in = FiscalHttp.openGetWithRetry(url).getInputStream()) {
      zip = FiscalHttp.readBytes(in);
    }
    List<Map<String, Object>> rows = parseZip(zip);
    LOGGER.info("earmark_projects_enacted: {} provisions from {}", rows.size(), url);
    return rows.iterator();
  }

  static List<Map<String, Object>> parseZip(byte[] zip) throws IOException {
    try (ZipInputStream zin = new ZipInputStream(new ByteArrayInputStream(zip))) {
      ZipEntry entry;
      while ((entry = zin.getNextEntry()) != null) {
        if (ENTRY.equals(entry.getName())) {
          return parseCsv(new BufferedReader(new StringReader(
              FiscalHttp.readAll(noClose(zin)))));
        }
      }
    }
    throw new IOException("earmark_projects_enacted: zip has no entry '" + ENTRY + "'");
  }

  private static InputStream noClose(final ZipInputStream zin) {
    return new java.io.FilterInputStream(zin) {
      @Override public void close() {
      }
    };
  }

  static List<Map<String, Object>> parseCsv(BufferedReader reader) throws IOException {
    String headerRecord = CsvRecordReader.readRecord(reader);
    if (headerRecord == null) {
      throw new IOException("earmark_projects_enacted: empty CSV");
    }
    if (headerRecord.startsWith("﻿")) {
      headerRecord = headerRecord.substring(1);
    }
    List<String> header = CsvRecordReader.splitFields(headerRecord, ',');
    if (!HEADER.equals(header)) {
      throw new IOException("earmark_projects_enacted: unexpected header " + header);
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Set<String> ids = new HashSet<String>();
    String record;
    while ((record = CsvRecordReader.readRecord(reader)) != null) {
      if (record.isEmpty()) {
        continue;
      }
      List<String> f = CsvRecordReader.splitFields(record, ',');
      if (f.size() != HEADER.size()) {
        throw new IOException("earmark_projects_enacted: " + f.size() + " fields in " + record);
      }
      String id = EarmarkSheets.clean(f.get(1));
      if (id == null || !ids.add(id)) {
        throw new IOException("earmark_projects_enacted: missing or repeated OV_GAO_ID " + id);
      }
      String location = EarmarkSheets.clean(f.get(9));
      String accountNumber = EarmarkSheets.clean(f.get(11));
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("type", "earmark_projects_enacted");
      row.put("gao_project_id", id);
      row.put("fiscal_year", Integer.valueOf(f.get(2).trim()));
      row.put("period_of_availability", EarmarkSheets.clean(f.get(3)));
      row.put("subcommittee", EarmarkSheets.clean(f.get(4)));
      row.put("agency", EarmarkSheets.clean(f.get(5)));
      row.put("subunit", EarmarkSheets.clean(f.get(6)));
      row.put("amount_usd",
          EarmarkSheets.amount(EarmarkSheets.clean(f.get(7)), "earmark_projects_enacted " + id));
      row.put("project_recipient", EarmarkSheets.clean(f.get(8)));
      row.put("location", location);
      row.put("state_abbr", EarmarkSheets.stateCode(location));
      row.put("budget_account_name", EarmarkSheets.clean(f.get(10)));
      // GAO prints the account code with hyphens on some rows and en dashes on others.
      row.put("budget_account_number",
          accountNumber == null ? null : accountNumber.replace('–', '-'));
      row.put("budget_function", EarmarkSheets.clean(f.get(12)));
      row.put("requesting_members", EarmarkSheets.clean(f.get(13)));
      rows.add(row);
    }
    if (rows.isEmpty()) {
      throw new IOException("earmark_projects_enacted: CSV had no data rows");
    }
    return rows;
  }
}
