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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CBP Nationwide Encounters, by area of responsibility. The CBP page lists one CSV per monthly
 * release, each covering a rolling window of four fiscal years
 * ({@code nationwide-encounters-fy24-fy27-nov-aor.csv}), and the file name changes every month.
 * The configured source URL is that page; this class collects every {@code ...-aor.csv} link on it
 * and reads them newest first, taking each fiscal year from the newest file that contains it, so
 * the table spans the oldest published fiscal year to the latest published month.
 *
 * <p>One output row per source row: month, component (Office of Field Operations or U.S. Border
 * Patrol), land border region, area of responsibility, demographic, citizenship, legal authority
 * and encounter type.
 */
public class CbpEncountersTransformer implements ResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(CbpEncountersTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String HOST = "https://www.cbp.gov";
  private static final Pattern AOR_LINK =
      Pattern.compile("href=\"(/sites/default/files/[^\"]*nationwide-encounters-fy(\\d{2})-fy(\\d{2})"
          + "[^\"/]*-aor\\.csv)\"");
  private static final List<String> HEADER = Arrays.asList("Fiscal Year", "Month Grouping",
      "Month (abbv)", "Component", "Land Border Region", "Area of Responsibility", "AOR (Abbv)",
      "Demographic", "Citizenship", "Title of Authority", "Encounter Type", "Encounter Count");
  private static final List<String> MONTHS = Arrays.asList("JAN", "FEB", "MAR", "APR", "MAY",
      "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC");
  private static final Pattern FISCAL_YEAR = Pattern.compile("^(\\d{4})(?: \\(FYTD\\))?$");

  @Override public String transform(String response, RequestContext context) {
    try {
      List<String> links = aorLinks(response);
      ArrayNode out = MAPPER.createArrayNode();
      Set<Integer> loaded = new HashSet<Integer>();
      for (String link : links) {
        LOGGER.info("CBP encounters file: {}", link);
        Set<Integer> fromThisFile = new HashSet<Integer>();
        readFile(link, loaded, fromThisFile, out);
        loaded.addAll(fromThisFile);
      }
      if (out.size() == 0) {
        throw new IllegalStateException("no encounter rows parsed from " + links);
      }
      return out.toString();
    } catch (Exception e) {
      throw new RuntimeException("CBP encounters: failed to read files via " + context.getUrl(), e);
    }
  }

  /** The distinct AOR file links on the page, newest release first. */
  private static List<String> aorLinks(String html) throws IOException {
    final List<String> links = new ArrayList<String>();
    Matcher m = AOR_LINK.matcher(html);
    while (m.find()) {
      if (!links.contains(m.group(1))) {
        links.add(m.group(1));
      }
    }
    if (links.isEmpty()) {
      throw new IOException("no nationwide-encounters ...-aor.csv links on the CBP page");
    }
    // A later end fiscal year is a later release; within the same end year the /YYYY-MM/ folder
    // orders them.
    Collections.sort(links, new Comparator<String>() {
      @Override public int compare(String a, String b) {
        int byEnd = Integer.compare(endYear(b), endYear(a));
        return byEnd != 0 ? byEnd : b.compareTo(a);
      }
    });
    return links;
  }

  private static int endYear(String link) {
    Matcher m = AOR_LINK.matcher("href=\"" + link + "\"");
    if (!m.find()) {
      throw new IllegalStateException("not an AOR link: " + link);
    }
    return Integer.parseInt(m.group(3));
  }

  /**
   * Appends the rows of one file whose fiscal year no newer file supplied, and records which
   * fiscal years this file supplied.
   */
  private static void readFile(String link, Set<Integer> alreadyLoaded, Set<Integer> supplied,
      ArrayNode out) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(HOST + link).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(180000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + HOST + link);
    }
    InputStream in = conn.getInputStream();
    try {
      BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
      String headerLine = reader.readLine();
      if (headerLine != null && headerLine.startsWith("﻿")) {
        headerLine = headerLine.substring(1);
      }
      List<String> header = headerLine == null ? null : splitCsv(headerLine);
      if (!HEADER.equals(header)) {
        throw new IOException(link + ": unexpected header " + header);
      }
      String line;
      while ((line = reader.readLine()) != null) {
        if (line.trim().isEmpty()) {
          continue;
        }
        List<String> f = splitCsv(line);
        if (f.size() != HEADER.size()) {
          throw new IOException(link + ": " + f.size() + " fields in row: " + line);
        }
        Matcher fy = FISCAL_YEAR.matcher(f.get(0).trim());
        if (!fy.matches()) {
          throw new IOException(link + ": unrecognised fiscal year '" + f.get(0) + "'");
        }
        int year = Integer.parseInt(fy.group(1));
        supplied.add(year);
        if (alreadyLoaded.contains(year)) {
          continue;
        }
        int month = MONTHS.indexOf(f.get(2).trim().toUpperCase()) + 1;
        if (month == 0) {
          throw new IOException(link + ": unrecognised month '" + f.get(2) + "'");
        }
        ObjectNode node = MAPPER.createObjectNode();
        node.put("fiscal_year", year);
        node.put("month", month);
        node.put("month_abbr", f.get(2).trim().toUpperCase());
        node.put("component", f.get(3).trim());
        node.put("land_border_region", f.get(4).trim());
        node.put("area_of_responsibility", f.get(5).trim());
        node.put("aor_abbr", f.get(6).trim());
        node.put("demographic", f.get(7).trim());
        node.put("citizenship", f.get(8).trim());
        node.put("title_of_authority", f.get(9).trim());
        node.put("encounter_type", f.get(10).trim());
        node.put("encounter_count", Long.parseLong(f.get(11).trim()));
        out.add(node);
      }
    } finally {
      in.close();
    }
  }

  /** Splits one RFC 4180 line; fields never contain line breaks in these files. */
  static List<String> splitCsv(String line) {
    List<String> fields = new ArrayList<String>();
    StringBuilder cur = new StringBuilder();
    boolean quoted = false;
    for (int i = 0; i < line.length(); i++) {
      char c = line.charAt(i);
      if (quoted) {
        if (c == '"') {
          if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
            cur.append('"');
            i++;
          } else {
            quoted = false;
          }
        } else {
          cur.append(c);
        }
      } else if (c == '"') {
        quoted = true;
      } else if (c == ',') {
        fields.add(cur.toString());
        cur.setLength(0);
      } else {
        cur.append(c);
      }
    }
    if (quoted) {
      throw new IllegalStateException("unterminated quote in CSV line: " + line);
    }
    fields.add(cur.toString());
    return fields;
  }
}
