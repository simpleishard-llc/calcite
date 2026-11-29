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
package org.apache.calcite.adapter.govdata.edu;
// storage-provider-guard:ignore-file - audited: all filesystem operations here target genuinely-local paths (temp / local cache / spill / local config), not object-store URIs.

import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Streaming transformer for NCES IPEDS Finance survey bulk CSV responses.
 *
 * <p>Downloads the per-form-type ZIP ({@code F{yy1}{yy2}_{form_type}.zip}) from NCES,
 * locates the CSV entry, and streams rows lazily one at a time. Memory usage is
 * O(one CSV row), regardless of ZIP size.
 *
 * <p>Column names are NCES-coded (e.g. F1B01); each canonical schema column is one NCES
 * variable or a sum of variables, defined per form_type (F1A/F2/F3) from the NCES data
 * dictionary of that form. A column the form does not report is null. Imputation flags
 * (X-prefixed) are not read. Injected columns: {@code year}, {@code form_type},
 * {@code is_provisional}.
 */
public class IpedsFinancialsResponseTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(IpedsFinancialsResponseTransformer.class);

  static final int CONNECT_TIMEOUT_MS = 30_000;
  static final int READ_TIMEOUT_MS = 600_000;

  private static final int PROVISIONAL_YEAR_THRESHOLD = 2023;

  /** Total-expenses column that identifies the F3 layout published through FY2012-13. */
  private static final String F3_LEGACY_MARKER = "F3E07";

  private static final List<Column> F1A_COLUMNS = columns(
      "rev_tuition_fees_gross", "F1B01+F1E08",
      "rev_tuition_fees_net", "F1B01",
      "rev_appropriations_fed", "F1B10",
      "rev_appropriations_state", "F1B11",
      "rev_grants_contracts_federal", "F1B02+F1B13",
      "rev_grants_contracts_state", "F1B03+F1B14",
      "rev_fed_approps_grants", "F1B10+F1B02+F1B13",
      "rev_state_local_approps_grants", "F1B11+F1B12+F1B03+F1B04A+F1B14+F1B15",
      "rev_gifts_grants_contracts", "F1B04B+F1B16",
      "rev_investment_return", "F1B17",
      "rev_auxiliary_enterprises_net", "F1B05",
      "rev_operating", "F1B09",
      "rev_nonoperating", "F1B19",
      "rev_total_current", "F1B25",
      "sch_pell_grant", "F1E01",
      "sch_grants_institutional", "F1E05+F1E06",
      "sch_total_student_aid", "F1E07",
      "sch_allowances_tuition_fees", "F1E08",
      "exp_instruc_total", "F1C011",
      "exp_research_total", "F1C021",
      "exp_pub_serv_total", "F1C031",
      "exp_acad_supp_total", "F1C051",
      "exp_student_serv_total", "F1C061",
      "exp_inst_supp_total", "F1C071",
      "exp_aux_ent_total", "F1C111",
      "exp_net_grant_aid_total", "F1C101",
      "exp_total_current", "F1C191",
      "exp_total_salaries", "F1C192",
      "endowment_beg", "F1H01",
      "endowment_end", "F1H02",
      "assets", "F1A06",
      "liabilities", "F1A13",
      "net_position_end", "F1D06",
      "longterm_debt", "F1A10");

  private static final List<Column> F2_COLUMNS = columns(
      "rev_tuition_fees_gross", "F2D01+F2C08",
      "rev_tuition_fees_net", "F2D01",
      "rev_appropriations_fed", "F2D02",
      "rev_appropriations_state", "F2D03",
      "rev_grants_contracts_federal", "F2D05",
      "rev_grants_contracts_state", "F2D06",
      "rev_fed_approps_grants", "F2D02+F2D05",
      "rev_state_local_approps_grants", "F2D03+F2D04+F2D06+F2D07",
      "rev_gifts_grants_contracts", "F2D08",
      "rev_investment_return", "F2D10",
      "rev_auxiliary_enterprises_net", "F2D12",
      "rev_total_current", "F2D16",
      "sch_pell_grant", "F2C01",
      "sch_grants_institutional", "F2C05+F2C06",
      "sch_total_student_aid", "F2C07",
      "sch_allowances_tuition_fees", "F2C08",
      "exp_instruc_total", "F2E011",
      "exp_research_total", "F2E021",
      "exp_pub_serv_total", "F2E031",
      "exp_acad_supp_total", "F2E041",
      "exp_student_serv_total", "F2E051",
      "exp_inst_supp_total", "F2E061",
      "exp_aux_ent_total", "F2E071",
      "exp_net_grant_aid_total", "F2E081",
      "exp_total_current", "F2E131",
      "exp_total_salaries", "F2E132",
      "endowment_beg", "F2H01",
      "endowment_end", "F2H02",
      "assets", "F2A02",
      "liabilities", "F2A03",
      "net_position_end", "F2A06");

  private static final List<Column> F3_COLUMNS = columns(
      "rev_tuition_fees_gross", "F3D01+F3C06",
      "rev_tuition_fees_net", "F3D01",
      "rev_fed_approps_grants", "F3D02",
      "rev_state_local_approps_grants", "F3D03",
      "rev_gifts_grants_contracts", "F3D04",
      "rev_investment_return", "F3D05",
      "rev_auxiliary_enterprises_net", "F3D07",
      "rev_total_current", "F3D09",
      "sch_pell_grant", "F3C01",
      "sch_grants_institutional", "F3C04",
      "sch_total_student_aid", "F3C05",
      "sch_allowances_tuition_fees", "F3C06",
      "assets", "F3A01",
      "liabilities", "F3A02",
      "net_position_end", "F3A03",
      "rev_appropriations_fed", "F3D02A",
      "rev_appropriations_state", "F3D03A",
      "rev_grants_contracts_federal", "F3D02B",
      "rev_grants_contracts_state", "F3D03B",
      "exp_instruc_total", "F3E011",
      "exp_research_total", "F3E02A1",
      "exp_pub_serv_total", "F3E02B1",
      "exp_acad_supp_total", "F3E03A1",
      "exp_student_serv_total", "F3E03B1",
      "exp_inst_supp_total", "F3E03C1",
      "exp_aux_ent_total", "F3E041",
      "exp_net_grant_aid_total", "F3E051",
      "exp_total_current", "F3E071",
      "exp_total_salaries", "F3E072");

  /**
   * F3 through FY2012-13: research, public service, academic support, student services,
   * institutional support, salaries and the federal/state appropriation-versus-grant split are
   * not reported separately, so those columns are null.
   */
  private static final List<Column> F3_LEGACY_COLUMNS = columns(
      "rev_tuition_fees_gross", "F3D01+F3C06",
      "rev_tuition_fees_net", "F3D01",
      "rev_fed_approps_grants", "F3D02",
      "rev_state_local_approps_grants", "F3D03",
      "rev_gifts_grants_contracts", "F3D04",
      "rev_investment_return", "F3D05",
      "rev_auxiliary_enterprises_net", "F3D07",
      "rev_total_current", "F3D09",
      "sch_pell_grant", "F3C01",
      "sch_grants_institutional", "F3C04",
      "sch_total_student_aid", "F3C05",
      "sch_allowances_tuition_fees", "F3C06",
      "assets", "F3A01",
      "liabilities", "F3A02",
      "net_position_end", "F3A03",
      "exp_instruc_total", "F3E01",
      "exp_aux_ent_total", "F3E04",
      "exp_net_grant_aid_total", "F3E05",
      "exp_total_current", "F3E07");

  private static List<Column> columns(String... namesAndCodes) {
    List<Column> result = new ArrayList<Column>();
    for (int i = 0; i < namesAndCodes.length; i += 2) {
      result.add(new Column(namesAndCodes[i], namesAndCodes[i + 1].split("\\+")));
    }
    return Collections.unmodifiableList(result);
  }

  /** A canonical schema column and the NCES variables whose sum is its value. */
  static final class Column {
    final String name;
    private final String[] codes;

    Column(String name, String[] codes) {
      this.name = name;
      this.codes = codes;
    }

    private int[] positions(List<String> header) {
      int[] positions = new int[codes.length];
      for (int i = 0; i < codes.length; i++) {
        positions[i] = header.indexOf(codes[i]);
        if (positions[i] < 0) {
          throw new IllegalStateException("IPEDS Finance file has no column " + codes[i]
              + " (needed for " + name + ")");
        }
      }
      return positions;
    }
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    String formType = context.getDimensionValues().get("form_type");
    // Emit the vintage (effective) year so the injected `year` column matches the effective_year
    // partition path (valueSource). effective_year = year - dataLag, injected before transform;
    // fall back to the raw dimension year when no lag is configured.
    String yearStr = context.getDimensionValues().get("effective_year");
    if (yearStr == null || yearStr.isEmpty()) {
      yearStr = context.getDimensionValues().get("year");
    }
    int isProvisional = isProvisional(yearStr) ? 1 : 0;

    File tempZip = downloadToTemp(context.getUrl());
    ZipEntry entry = findCsvEntry(new ZipFile(tempZip), formType);
    if (entry == null) {
      tempZip.delete();
      LOGGER.warn("IpedsFinancials: no CSV in ZIP for form_type={}, year={}", formType, yearStr);
      return Collections.emptyIterator();
    }

    ZipFile zf = new ZipFile(tempZip);
    BufferedReader reader = new BufferedReader(
        new InputStreamReader(zf.getInputStream(zf.getEntry(entry.getName())),
            StandardCharsets.UTF_8));
    return new LazyFinancialsIterator(reader, zf, tempZip,
        formType, yearStr, isProvisional);
  }

  private ZipEntry findCsvEntry(ZipFile zf, String formType) throws IOException {
    String formLower = formType == null ? "" : formType.toLowerCase();
    ZipEntry preferred = null;
    ZipEntry fallback = null;
    Enumeration<? extends ZipEntry> entries = zf.entries();
    while (entries.hasMoreElements()) {
      ZipEntry e = entries.nextElement();
      String name = e.getName().toLowerCase();
      if (name.endsWith(".csv") && name.contains(formLower)) {
        if (name.contains("_rv")) {
          preferred = e;
        } else if (fallback == null) {
          fallback = e;
        }
      }
    }
    zf.close();
    return preferred != null ? preferred : fallback;
  }

  static List<Column> columnsFor(String formType, List<String> header) {
    if ("F1A".equalsIgnoreCase(formType)) {
      return F1A_COLUMNS;
    } else if ("F2".equalsIgnoreCase(formType)) {
      return F2_COLUMNS;
    } else if ("F3".equalsIgnoreCase(formType)) {
      return header.contains(F3_LEGACY_MARKER) ? F3_LEGACY_COLUMNS : F3_COLUMNS;
    }
    throw new IllegalArgumentException("Unknown IPEDS Finance form_type: " + formType);
  }

  /**
   * Binds each column to its positions in {@code header} (upper-case NCES variable names),
   * failing when the file lacks a variable the form requires.
   */
  static Map<Column, int[]> bind(String formType, List<String> header) {
    Map<Column, int[]> bound = new LinkedHashMap<Column, int[]>();
    for (Column column : columnsFor(formType, header)) {
      bound.put(column, column.positions(header));
    }
    return bound;
  }

  /** Sum of the column's variables; null when any of them is not reported. */
  static Double value(int[] positions, String[] values) {
    double sum = 0;
    for (int position : positions) {
      if (position >= values.length) {
        return null;
      }
      String raw = values[position].trim();
      if (raw.isEmpty()) {
        return null;
      }
      try {
        sum += Double.parseDouble(raw);
      // fallback-guard: allow NCES marks a not-reported cell with a non-numeric token; the column is nullable and null is its value
      } catch (NumberFormatException e) {
        return null;
      }
    }
    return sum;
  }

  private static boolean isProvisional(String yearStr) {
    try {
      return Integer.parseInt(yearStr) >= PROVISIONAL_YEAR_THRESHOLD;
    // fallback-guard: allow narrow guard on a framework-supplied dimension value for a low-stakes provisional-flag computation; consistent with this codebase's dimension-value-guard pattern
    } catch (NumberFormatException e) {
      return false;
    }
  }

  static File downloadToTemp(String url) throws IOException {
    File tmp = org.apache.calcite.adapter.file.StagingDirectory.newTempFile("nces-zip-", ".zip");
    tmp.deleteOnExit();
    HttpURLConnection conn =
        (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
    conn.setReadTimeout(READ_TIMEOUT_MS);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    int status = conn.getResponseCode();
    if (status != 200) {
      tmp.delete();
      throw new IOException("HTTP " + status + " from " + url);
    }
    try (InputStream in = CompleteBody.of(conn);
         FileOutputStream out = new FileOutputStream(tmp)) {
      byte[] buf = new byte[65536];
      int len;
      while ((len = in.read(buf)) > 0) {
        out.write(buf, 0, len);
      }
    } finally {
      conn.disconnect();
    }
    return tmp;
  }

  static String[] parseCsvLine(String line) {
    return CsvRecordReader.splitFields(line, ',').toArray(new String[0]);
  }

  private static final class LazyFinancialsIterator implements Iterator<Map<String, Object>> {
    private final BufferedReader reader;
    private final ZipFile zipFile;
    private final File tempZip;
    private final String formType;
    private final String yearStr;
    private final int isProvisional;
    private Map<Column, int[]> columns;
    private int unitidPosition;
    private Map<String, Object> next;
    private boolean closed;

    LazyFinancialsIterator(BufferedReader reader, ZipFile zipFile, File tempZip,
        String formType, String yearStr, int isProvisional)
        throws IOException {
      this.reader = reader;
      this.zipFile = zipFile;
      this.tempZip = tempZip;
      this.formType = formType;
      this.yearStr = yearStr;
      this.isProvisional = isProvisional;

      String headerLine = CsvRecordReader.readRecord(reader);
      if (headerLine == null) {
        close();
      } else {
        if (!headerLine.isEmpty() && headerLine.charAt(0) == '﻿') {
          headerLine = headerLine.substring(1);
        }
        String[] raw = parseCsvLine(headerLine);
        for (int i = 0; i < raw.length; i++) {
          raw[i] = raw[i].trim().toUpperCase();
        }
        List<String> header = Arrays.asList(raw);
        this.unitidPosition = header.indexOf("UNITID");
        if (unitidPosition < 0) {
          throw new IllegalStateException("IPEDS Finance file has no UNITID column");
        }
        this.columns = bind(formType, header);
        advance();
      }
    }

    private void advance() {
      if (closed) {
        next = null;
        return;
      }
      try {
        String line = CsvRecordReader.readRecord(reader);
        if (line == null) {
          close();
          next = null;
          return;
        }
        String[] values = parseCsvLine(line);
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("form_type", formType);
        row.put("is_provisional", isProvisional);
        if (yearStr != null) {
          try { row.put("year", Integer.parseInt(yearStr)); } catch (NumberFormatException e) { /**/ }
        }
        Integer unitid = null;
        if (unitidPosition < values.length) {
          try {
            unitid = Integer.parseInt(values[unitidPosition].trim());
          // fallback-guard: allow a record without a numeric UNITID is not an institution row and is skipped below
          } catch (NumberFormatException e) {
            unitid = null;
          }
        }
        row.put("unitid", unitid);
        for (Map.Entry<Column, int[]> column : columns.entrySet()) {
          row.put(column.getKey().name, value(column.getValue(), values));
        }
        if (row.get("unitid") != null) {
          next = row;
        } else {
          advance();
        }
      } catch (IOException e) {
        close();
        next = null;
      }
    }

    private void close() {
      if (!closed) {
        closed = true;
        try { reader.close(); } catch (IOException ignored) { /**/ }
        try { zipFile.close(); } catch (IOException ignored) { /**/ }
        tempZip.delete();
      }
    }

    @Override public boolean hasNext() { return next != null; }

    @Override public Map<String, Object> next() {
      if (next == null) throw new NoSuchElementException();
      Map<String, Object> result = next;
      advance();
      return result;
    }
  }
}
