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

import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.CsvRecordReader;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Parses the NCES Private School Universe Survey (PSS) public-use file — one row per private
 * school per biennial survey.
 *
 * <p>The framework fetches the PSS data-files landing page ({@code nces.ed.gov/surveys/pss/pssdata.asp});
 * this transformer selects the anchor ending {@code pss{YY-1}{YY}_pu_csv.zip} for the survey
 * year (the school year ending in {@code year}, e.g. 2022 is {@code pss2122_pu_csv.zip}),
 * downloads it, and reads the one {@code .csv} inside. A year with no link on the page, or a ZIP
 * with no CSV, throws: the dimension is configured to administered survey years only, so a miss
 * is a real change at the source.
 *
 * <p>Verified live (2026-12-17) against pss1314 through pss2324: identical column names across
 * every vintage except the year-suffixed ones (ULOCALE, LATITUDE, LONGITUDE, LOGR, HIGR), which
 * are matched by prefix. The 2015-16 file has lower-case headers, so header matching ignores
 * case. Files are read as ISO-8859-1.
 */
public class PrivateSchoolsTransformer implements ResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(PrivateSchoolsTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String NCES_BASE = "https://nces.ed.gov/surveys/pss/";

  @Override public String transform(String response, RequestContext context) {
    String yearStr = context.getDimensionValues().get("year");
    int year = Integer.parseInt(yearStr);
    String zipName = String.format(Locale.ROOT, "pss%02d%02d_pu_csv.zip",
        (year - 1) % 100, year % 100);
    try {
      String zipUrl = findZipUrl(response, zipName);
      if (zipUrl == null) {
        throw new IOException("no " + zipName + " link on " + context.getUrl());
      }
      byte[] csv = extractCsv(downloadBytes(zipUrl));
      if (csv == null) {
        throw new IOException("no .csv entry in " + zipUrl);
      }
      return parseCsv(csv, year);
    } catch (IOException e) {
      throw new RuntimeException("Private Schools: failed for year=" + yearStr + ": "
          + e.getMessage(), e);
    }
  }

  private String findZipUrl(String landingHtml, String zipName) {
    Document doc = Jsoup.parse(landingHtml);
    Elements links = doc.select("a[href$=" + zipName + "]");
    if (links.isEmpty()) {
      return null;
    }
    String href = links.first().attr("href");
    if (href.startsWith("http")) {
      return href;
    }
    return URI.create(NCES_BASE).resolve(href).toString();
  }

  private byte[] extractCsv(byte[] zipBytes) throws IOException {
    try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
      ZipEntry entry;
      while ((entry = zis.getNextEntry()) != null) {
        if (!entry.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
          continue;
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int len;
        while ((len = zis.read(buf)) > 0) {
          baos.write(buf, 0, len);
        }
        return baos.toByteArray();
      }
    }
    return null;
  }

  private String parseCsv(byte[] csvBytes, int year) throws IOException {
    ArrayNode out = MAPPER.createArrayNode();
    try (BufferedReader reader = new BufferedReader(new InputStreamReader(
        new ByteArrayInputStream(csvBytes), StandardCharsets.ISO_8859_1))) {
      String headerLine = CsvRecordReader.readRecord(reader);
      if (headerLine == null) {
        throw new IOException("empty CSV");
      }
      // The 2017-18 file opens with a UTF-8 byte-order mark, which reads as three ISO-8859-1
      // characters glued to the first header.
      if (headerLine.startsWith("\u00EF\u00BB\u00BF")) {
        headerLine = headerLine.substring(3);
      }
      List<String> headers = CsvRecordReader.splitFields(headerLine, ',');
      String line;
      while ((line = CsvRecordReader.readRecord(reader)) != null) {
        if (line.trim().isEmpty()) {
          continue;
        }
        List<String> v = CsvRecordReader.splitFields(line, ',');
        out.add(mapRow(headers, v, year));
      }
    }
    LOGGER.debug("Private Schools: parsed {} rows for year={}", out.size(), year);
    return out.toString();
  }

  private ObjectNode mapRow(List<String> h, List<String> v, int year) {
    ObjectNode row = MAPPER.createObjectNode();
    row.put("year", year);
    putStr(row, "pin", col(h, v, "PPIN", false));
    putDouble(row, "school_weight", col(h, v, "PFNLWT", false));
    putStr(row, "school_name", col(h, v, "PINST", false));
    putStr(row, "address", col(h, v, "PADDRS", false));
    putStr(row, "city", col(h, v, "PCITY", false));
    putStr(row, "state", col(h, v, "PSTABB", false));
    putStr(row, "zip_code", col(h, v, "PZIP", false));
    String stateFips = col(h, v, "PSTANSI", false);
    String cnty = col(h, v, "PCNTY", false);
    // Some vintages (2015-16) carry unpadded FIPS parts ("1" for Alabama), so pad to 2 + 3.
    putStr(row, "county_fips", stateFips != null && cnty != null
        ? zeroPad(stateFips, 2) + zeroPad(cnty, 3) : null);
    putStr(row, "county_name", col(h, v, "PCNTNM", false));
    putInt(row, "locale_code", col(h, v, "ULOCALE", true));
    putDouble(row, "latitude", col(h, v, "LATITUDE", true));
    String lon = col(h, v, "LONGITUDE", true);
    if (lon == null) {
      row.putNull("longitude");
    } else {
      row.put("longitude", Double.parseDouble(lon));  // negative (western hemisphere) is real
    }
    putInt(row, "lowest_grade_code", col(h, v, "LOGR", true));
    putInt(row, "highest_grade_code", col(h, v, "HIGR", true));
    putInt(row, "typology_code", col(h, v, "TYPOLOGY", false));
    putInt(row, "religious_affiliation_code", col(h, v, "RELIG", false));
    putInt(row, "religious_orientation_code", col(h, v, "ORIENT", false));
    putStr(row, "diocese", col(h, v, "DIOCESE", false));
    putInt(row, "level_code", col(h, v, "LEVEL", false));
    putLong(row, "enrollment", col(h, v, "NUMSTUDS", false));
    putInt(row, "size_code", col(h, v, "SIZE", false));
    putDouble(row, "teachers_fte", col(h, v, "NUMTEACH", false));
    putInt(row, "community_type_code", col(h, v, "UCOMMTYP", false));
    putLong(row, "male_students", col(h, v, "MALES", false));
    putLong(row, "kindergarten_students", col(h, v, "S_KG", false));
    putDouble(row, "pct_american_indian", col(h, v, "P_INDIAN", false));
    putDouble(row, "pct_asian", col(h, v, "P_ASIAN", false));
    putDouble(row, "pct_pacific_islander", col(h, v, "P_PACIFIC", false));
    putDouble(row, "pct_hispanic", col(h, v, "P_HISP", false));
    putDouble(row, "pct_white", col(h, v, "P_WHITE", false));
    putDouble(row, "pct_black", col(h, v, "P_BLACK", false));
    putDouble(row, "pct_two_or_more_races", col(h, v, "P_TR", false));
    putDouble(row, "student_teacher_ratio", col(h, v, "STTCH_RT", false));
    return row;
  }

  /** Returns the trimmed cell, or null when empty; a missing column is a source change. */
  private String col(List<String> headers, List<String> values, String name, boolean prefix) {
    for (int i = 0; i < headers.size(); i++) {
      String hd = headers.get(i).trim();
      boolean hit = prefix ? hd.regionMatches(true, 0, name, 0, name.length())
          : hd.equalsIgnoreCase(name);
      if (hit) {
        if (i >= values.size()) {
          return null;
        }
        String s = values.get(i).trim();
        return s.isEmpty() ? null : s;
      }
    }
    throw new IllegalStateException("PSS file has no column " + name + (prefix ? "*" : ""));
  }

  private static String zeroPad(String s, int width) {
    StringBuilder sb = new StringBuilder();
    for (int i = s.length(); i < width; i++) {
      sb.append('0');
    }
    return sb.append(s).toString();
  }

  private static void putStr(ObjectNode row, String k, String s) {
    if (s == null) {
      row.putNull(k);
    } else {
      row.put(k, s);
    }
  }

  /** PSS codes negative values (-1, -2, -9, ...) as missing/not applicable; those become null. */
  private static void putLong(ObjectNode row, String k, String s) {
    if (s == null || Long.parseLong(s) < 0) {
      row.putNull(k);
    } else {
      row.put(k, Long.parseLong(s));
    }
  }

  private static void putInt(ObjectNode row, String k, String s) {
    if (s == null || Integer.parseInt(s) < 0) {
      row.putNull(k);
    } else {
      row.put(k, Integer.parseInt(s));
    }
  }

  private static void putDouble(ObjectNode row, String k, String s) {
    if (s == null || Double.parseDouble(s) < 0) {
      row.putNull(k);
    } else {
      row.put(k, Double.parseDouble(s));
    }
  }

  private byte[] downloadBytes(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "Mozilla/5.0 GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    try (InputStream is = CompleteBody.of(conn);
         ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
      byte[] buf = new byte[65536];
      int len;
      while ((len = is.read(buf)) > 0) {
        baos.write(buf, 0, len);
      }
      return baos.toByteArray();
    }
  }
}
