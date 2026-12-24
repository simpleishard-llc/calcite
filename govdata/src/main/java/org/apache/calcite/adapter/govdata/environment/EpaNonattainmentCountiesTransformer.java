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
package org.apache.calcite.adapter.govdata.environment;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses EPA Green Book's county-level {@code nayro.dbf} export into
 * {@code epa_nonattainment_counties} rows: one row per county, NAAQS pollutant standard and
 * nonattainment/maintenance area.
 *
 * <p>The framework decodes the response as text, which corrupts a binary dBASE file, so the
 * response is ignored and the DBF is downloaded again from the table's own URL (the same
 * bypass {@code EiaBulkXlsxTransformer} uses for XLSX). The file is a plain dBASE III table, so
 * it is read directly with no extra dependency. Columns are located by name from the DBF
 * header, not by position.
 */
public class EpaNonattainmentCountiesTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Charset DBF_CHARSET = StandardCharsets.ISO_8859_1;
  private static final int FIELD_DESCRIPTOR_BYTES = 32;
  private static final int HEADER_TERMINATOR = 0x0D;
  private static final int FIRST_YEAR = 1992;
  private static final int LAST_YEAR = 2100;

  @Override public String transform(String response, RequestContext context) {
    String url = context.getUrl();
    try {
      return toJson(parse(download(url)));
    } catch (IOException e) {
      throw new IllegalStateException("epa_nonattainment_counties: cannot read " + url, e);
    }
  }

  /** Converts parsed DBF records into the table's JSON rows. */
  static String toJson(List<java.util.Map<String, String>> records) throws IOException {
    ArrayNode out = MAPPER.createArrayNode();
    for (java.util.Map<String, String> r : records) {
      ObjectNode row = out.addObject();
      String stateFips = required(r, "FIPS_STATE");
      String countyFips = required(r, "FIPS_CNTY");
      row.put("county_fips", stateFips + countyFips);
      row.put("state_fips", stateFips);
      row.put("state_abbr", required(r, "ST_ABBR"));
      row.put("state_name", required(r, "STATE"));
      row.put("county_name", required(r, "COUNTYNAME"));
      row.put("pollutant_standard", required(r, "POLLUTANT"));
      row.put("area_name", required(r, "AREA_NAME"));
      row.put("classification", blankToNull(r.get("CLASS")));
      row.put("currently_nonattainment", "Yes".equals(r.get("NONATTAIN")));
      row.put("standard_revoked", "Revoked".equals(r.get("REVOKED_NA")));
      String part = required(r, "PART");
      if (!"W".equals(part) && !"P".equals(part)) {
        throw new IllegalStateException("epa_nonattainment_counties: unexpected PART '" + part
            + "' for " + r.get("COUNTYNAME") + " " + r.get("POLLUTANT"));
      }
      row.put("whole_county", "W".equals(part));
      String population = blankToNull(r.get("POPULATION"));
      if (population == null) {
        row.putNull("population");
      } else {
        row.put("population", Long.parseLong(population));
      }
      row.put("effective_date", isoDateOrNull(r.get("EFFEC_REDE")));
      int first = 0;
      int last = 0;
      for (int y = FIRST_YEAR; y <= LAST_YEAR; y++) {
        String v = r.get("YR" + y);
        if (v != null && !v.isEmpty()) {
          if (first == 0) {
            first = y;
          }
          last = y;
        }
      }
      if (first == 0) {
        row.putNull("first_nonattainment_year");
        row.putNull("last_nonattainment_year");
      } else {
        row.put("first_nonattainment_year", first);
        row.put("last_nonattainment_year", last);
      }
      row.put("source_export_date", isoDateOrNull(r.get("EXPORTDT")));
    }
    return MAPPER.writeValueAsString(out);
  }

  /** Reads every non-deleted record of a dBASE III file as field-name to trimmed text. */
  static List<java.util.Map<String, String>> parse(byte[] dbf) throws IOException {
    if (dbf.length < FIELD_DESCRIPTOR_BYTES) {
      throw new IOException("DBF too short: " + dbf.length + " bytes");
    }
    long count = u32(dbf, 4);
    int headerLen = u16(dbf, 8);
    int recordLen = u16(dbf, 10);
    List<String> names = new ArrayList<>();
    List<Integer> lengths = new ArrayList<>();
    int p = FIELD_DESCRIPTOR_BYTES;
    while (p < dbf.length && (dbf[p] & 0xFF) != HEADER_TERMINATOR) {
      int end = p;
      while (end < p + 11 && dbf[end] != 0) {
        end++;
      }
      names.add(new String(dbf, p, end - p, DBF_CHARSET));
      lengths.add(dbf[p + 16] & 0xFF);
      p += FIELD_DESCRIPTOR_BYTES;
    }
    if (headerLen + count * recordLen > dbf.length) {
      throw new IOException("DBF truncated: header says " + count + " records of " + recordLen
          + " bytes but file has " + dbf.length + " bytes");
    }
    List<java.util.Map<String, String>> out = new ArrayList<>();
    for (long i = 0; i < count; i++) {
      int o = (int) (headerLen + i * recordLen);
      if (dbf[o] == '*') {
        continue;
      }
      o++;
      java.util.Map<String, String> rec = new java.util.LinkedHashMap<>();
      for (int f = 0; f < names.size(); f++) {
        int len = lengths.get(f);
        rec.put(names.get(f), new String(dbf, o, len, DBF_CHARSET).trim());
        o += len;
      }
      out.add(rec);
    }
    if (out.isEmpty()) {
      throw new IOException("DBF has no records");
    }
    return out;
  }

  private static String required(java.util.Map<String, String> r, String field) {
    String v = r.get(field);
    if (v == null || v.isEmpty()) {
      throw new IllegalStateException("epa_nonattainment_counties: missing " + field + " in "
          + r.get("COUNTYNAME") + " " + r.get("POLLUTANT"));
    }
    return v;
  }

  private static String blankToNull(String v) {
    return v == null || v.isEmpty() ? null : v;
  }

  /** {@code yyyyMMdd} to {@code yyyy-MM-dd}; null for a blank date. */
  private static String isoDateOrNull(String v) {
    if (v == null || v.isEmpty()) {
      return null;
    }
    if (v.length() != 8) {
      throw new IllegalStateException("epa_nonattainment_counties: bad date '" + v + "'");
    }
    return v.substring(0, 4) + "-" + v.substring(4, 6) + "-" + v.substring(6);
  }

  private static int u16(byte[] b, int o) {
    return (b[o] & 0xFF) | ((b[o + 1] & 0xFF) << 8);
  }

  private static long u32(byte[] b, int o) {
    return (b[o] & 0xFFL) | ((b[o + 1] & 0xFFL) << 8) | ((b[o + 2] & 0xFFL) << 16)
        | ((b[o + 3] & 0xFFL) << 24);
  }

  private static byte[] download(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "Mozilla/5.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    try (InputStream is = conn.getInputStream()) {
      byte[] buf = new byte[65536];
      int len;
      while ((len = is.read(buf)) > 0) {
        baos.write(buf, 0, len);
      }
    }
    return baos.toByteArray();
  }
}
