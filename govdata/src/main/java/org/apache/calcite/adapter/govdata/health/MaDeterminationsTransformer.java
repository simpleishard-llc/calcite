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
// storage-provider-guard:ignore-file - the downloaded zip is a local temp artifact, deleted in the
// finally block, that never reaches storage.
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

/**
 * Turns one CMS Part C and D Reporting Requirements public use file (one contract year) into
 * {@code health.medicare_advantage_determinations} rows: one row per Medicare Advantage contract
 * and quarter from the Part C "Organization Determinations and Reconsiderations" tab-delimited
 * file inside the zip.
 *
 * <p>CMS changed that file's layout twice. 2013 reports only the three dispositions; 2014-2018
 * split each disposition into services and claims; 2019-2021 further split each by who asked
 * (enrollee/representative or contract provider on their behalf, versus non-contract provider),
 * and those two are summed here. CMS writes {@code X} where a contract's value failed data
 * validation; it is loaded as NULL, and any sum with an {@code X} part is NULL. A missing header
 * or any other non-numeric value fails the batch.
 */
public class MaDeterminationsTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(MaDeterminationsTransformer.class);

  private static final String OLD_BASE =
      "https://www.cms.gov/medicare/prescription-drug-coverage/prescriptiondrugcovcontra/downloads/";
  private static final String NEW_BASE = "https://www.cms.gov/files/zip/";

  /** Contract year to public use file; the names are irregular, so they cannot be templated. */
  static final Map<Integer, String> PUF_URLS;

  static {
    Map<Integer, String> m = new TreeMap<Integer, String>();
    m.put(2013, OLD_BASE + "2013-Part-C-and-D-Reporting-Requirements-PUFs-and-Technical-Specs.zip");
    m.put(2014, OLD_BASE + "2014-Parts-C-and-D-Reporting-Requirements-PUF-no-MTM.zip");
    for (int y = 2015; y <= 2017; y++) {
      m.put(y, OLD_BASE + y
          + "-Parts-C-and-D-Reporting-Requirements-PUF-not-incl-Part-D-MTM-data.zip");
    }
    for (int y = 2018; y <= 2021; y++) {
      m.put(y, NEW_BASE + y
          + "-parts-c-and-d-reporting-requirements-puf-not-incl-part-d-mtm-data.zip");
    }
    PUF_URLS = Collections.unmodifiableMap(m);
  }

  private static final String SUPPRESSED = "X";
  private static final String[] OUTCOMES = {"fully_favorable", "partially_favorable", "adverse"};
  private static final String[] OUTCOMES_2013 =
      {"FULLY_FAVORABLE", "PARTIALLY_FAVORABLE", "ADVERSE"};
  private static final String[] OUTCOMES_2019 = {"FULLFAV", "PARTFAV", "ADV"};

  private static final HttpClient CLIENT = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(30))
      .followRedirects(HttpClient.Redirect.NORMAL)
      .build();

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String yearText = context.getDimensionValues().get("year");
    if (yearText == null) {
      throw new IllegalStateException(
          "MA determinations: year dimension is required to pick the contract year file");
    }
    int year = Integer.parseInt(yearText.trim());
    String url = PUF_URLS.get(year);
    if (url == null) {
      throw new IllegalStateException(
          "MA determinations: no CMS public use file registered for contract year " + year);
    }
    Path zip = org.apache.calcite.adapter.file.StagingDirectory
        .newTempFile("ma-rr-puf-", ".zip").toPath();
    try {
      download(url, zip);
      List<Map<String, Object>> rows = readZip(zip, year);
      LOGGER.debug("MA determinations {}: {} contract-quarter rows", url, rows.size());
      return rows.iterator();
    } finally {
      Files.deleteIfExists(zip);
    }
  }

  /** Finds the determinations file, directly in the zip or inside the nested Part C zip. */
  static List<Map<String, Object>> readZip(Path zip, int year) throws IOException {
    try (ZipFile zf = new ZipFile(zip.toFile())) {
      for (Enumeration<? extends ZipEntry> e = zf.entries(); e.hasMoreElements();) {
        ZipEntry entry = e.nextElement();
        if (isDeterminations(entry.getName())) {
          try (InputStream in = zf.getInputStream(entry)) {
            return parse(in, year);
          }
        }
      }
      for (Enumeration<? extends ZipEntry> e = zf.entries(); e.hasMoreElements();) {
        ZipEntry entry = e.nextElement();
        String name = entry.getName().toUpperCase(Locale.ROOT);
        if (!name.endsWith(".ZIP") || !name.contains("PART_C")) {
          continue;
        }
        try (ZipInputStream zin = new ZipInputStream(zf.getInputStream(entry))) {
          for (ZipEntry inner = zin.getNextEntry(); inner != null; inner = zin.getNextEntry()) {
            if (isDeterminations(inner.getName())) {
              return parse(zin, year);
            }
          }
        }
      }
    }
    throw new IOException("MA determinations: no Part C determinations file in the " + year
        + " public use file");
  }

  static boolean isDeterminations(String entryName) {
    String n = entryName.toUpperCase(Locale.ROOT);
    return n.endsWith(".TXT")
        && (n.contains("DET_RECON") || n.contains("ORGANIZATION DETERMINATIONS AND RECON"));
  }

  private static void download(String url, Path target) throws IOException {
    HttpRequest request = HttpRequest.newBuilder()
        .uri(URI.create(url))
        .timeout(Duration.ofMinutes(10))
        .GET()
        .build();
    HttpResponse<InputStream> response;
    try {
      response = CLIENT.send(request, HttpResponse.BodyHandlers.ofInputStream());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("Interrupted fetching MA determinations file: " + url, e);
    }
    try (InputStream body = response.body()) {
      if (response.statusCode() != 200) {
        throw new IOException("MA determinations download HTTP " + response.statusCode()
            + ": " + url);
      }
      Files.copy(body, target, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  /** Reads the tab-delimited file; does not close the stream (it may be a nested zip entry). */
  static List<Map<String, Object>> parse(InputStream in, int year) throws IOException {
    BufferedReader reader = new BufferedReader(
        new InputStreamReader(in, StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)));
    String headerLine = reader.readLine();
    if (headerLine == null) {
      throw new IOException("MA determinations: empty file for " + year);
    }
    Map<String, Integer> header = new HashMap<String, Integer>();
    String[] names = headerLine.replace("﻿", "").split("\t");
    for (int i = 0; i < names.length; i++) {
      header.put(names[i].trim().toUpperCase(Locale.ROOT), i);
    }
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    for (String line = reader.readLine(); line != null; line = reader.readLine()) {
      if (line.trim().isEmpty()) {
        continue;
      }
      out.add(row(new Record(header, line.split("\t", -1), year), year));
    }
    if (out.isEmpty()) {
      throw new IOException("MA determinations: no data rows for " + year);
    }
    return out;
  }

  private static Map<String, Object> row(Record rec, int year) {
    String fileYear = rec.text("YEAR");
    if (!String.valueOf(year).equals(fileYear)) {
      throw new IllegalStateException("MA determinations: file for " + year
          + " holds a row for year " + fileYear);
    }
    String quarter = rec.text("QUARTER");
    if (!quarter.matches("Q[1-4]")) {
      throw new IllegalStateException("MA determinations: unexpected quarter '" + quarter + "'");
    }
    Map<String, Object> r = new LinkedHashMap<String, Object>();
    r.put("contract_id", rec.text("CONTRACT_ID"));
    r.put("contract_name", rec.text("CONTRACT_NAME"));
    r.put("contract_year", year);
    r.put("report_quarter", Integer.parseInt(quarter.substring(1)));
    putSection(r, rec, year, "determinations", "DET", "DET_ISSUED", "DET_ISSUED_TIME");
    putSection(r, rec, year, "reconsiderations", year == 2013 ? "RECON" : "REC",
        "TOTAL_REC_MADE", "TOTAL_REC_MADE_TIME");
    return r;
  }

  /** Writes the columns of one section (organization determinations or reconsiderations). */
  private static void putSection(Map<String, Object> r, Record rec, int year, String section,
      String prefix, String totalColumn, String timelyColumn) {
    Long[] all = new Long[3];
    Long[] service = new Long[3];
    Long[] claim = new Long[3];
    for (int i = 0; i < OUTCOMES.length; i++) {
      if (year == 2013) {
        all[i] = rec.count(prefix + "_" + OUTCOMES_2013[i]);
        continue;
      }
      if (year <= 2018) {
        service[i] = rec.count(prefix + "_" + OUTCOMES_2013[i] + "_SERV");
        claim[i] = rec.count(prefix + "_" + OUTCOMES_2013[i] + "_CLAIM");
      } else {
        service[i] = sum(rec.count(prefix + "_REP_SERV_" + OUTCOMES_2019[i]),
            rec.count(prefix + "_NCP_SERV_" + OUTCOMES_2019[i]));
        claim[i] = sum(rec.count(prefix + "_REP_CLAIM_" + OUTCOMES_2019[i]),
            rec.count(prefix + "_NCP_CLAIM_" + OUTCOMES_2019[i]));
      }
      all[i] = sum(service[i], claim[i]);
    }
    r.put(section + "_total", year == 2013 ? null : rec.count(totalColumn));
    for (int i = 0; i < OUTCOMES.length; i++) {
      r.put(section + "_" + OUTCOMES[i], all[i]);
    }
    for (int i = 0; i < OUTCOMES.length; i++) {
      r.put("service_" + section + "_" + OUTCOMES[i], service[i]);
    }
    for (int i = 0; i < OUTCOMES.length; i++) {
      r.put("claim_" + section + "_" + OUTCOMES[i], claim[i]);
    }
    r.put(section + "_withdrawn", year == 2013 ? null : rec.count(prefix + "_WITHDRAWN"));
    r.put(section + "_dismissed", year <= 2015 ? null : rec.count(prefix + "_DISMISSED"));
    r.put(section + "_timely",
        year >= 2014 && year <= 2018 ? rec.count(timelyColumn) : null);
  }

  private static Long sum(Long a, Long b) {
    return a == null || b == null ? null : a + b;
  }

  /** One data line addressed by header name. */
  private static final class Record {
    private final Map<String, Integer> header;
    private final String[] fields;
    private final int year;

    Record(Map<String, Integer> header, String[] fields, int year) {
      this.header = header;
      this.fields = fields;
      this.year = year;
    }

    String text(String column) {
      Integer i = header.get(column);
      if (i == null) {
        throw new IllegalStateException("MA determinations " + year + ": header column " + column
            + " not found; columns seen: " + header.keySet());
      }
      if (i >= fields.length || fields[i].trim().isEmpty()) {
        throw new IllegalStateException("MA determinations " + year + ": empty " + column
            + " in a row for " + fields[0]);
      }
      return fields[i].trim();
    }

    Long count(String column) {
      String v = text(column);
      return SUPPRESSED.equals(v) ? null : Long.valueOf(v);
    }
  }
}
