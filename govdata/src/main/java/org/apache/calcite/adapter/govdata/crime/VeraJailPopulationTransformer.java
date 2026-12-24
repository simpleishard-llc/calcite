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

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Transforms the Vera Institute Incarceration Trends county file
 * ({@code incarceration_trends_county.csv}) into jail rows.
 *
 * <p>The source is one CSV with a row per county and year (about 164 columns, jail and prison
 * measures). This transformer keeps the jail columns and emits a row only when the county-year
 * has at least one jail measure. Jail measures in the source are averages over the year and so
 * can be fractional.
 */
public class VeraJailPopulationTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Text columns copied as-is: output name = source name. */
  private static final String[] TEXT_COLUMNS = {
      "county_fips", "county_name", "state_abbr", "urbanicity"
  };

  /** Numeric jail measures copied as doubles: output name = source name. */
  static final String[] MEASURE_COLUMNS = {
      "total_jail_pop", "male_jail_pop", "female_jail_pop", "black_jail_pop", "latinx_jail_pop",
      "white_jail_pop", "native_jail_pop", "aapi_jail_pop", "other_race_jail_pop",
      "total_pretrial_custody", "total_sentenced_custody", "total_jail_admits",
      "total_jail_discharges", "jail_rated_capacity", "total_jail_pop_rate", "total_pop_15to64"
  };

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      throw new IllegalStateException("Vera incarceration trends: empty response for "
          + context.getUrl());
    }
    List<List<String>> records = parseCsv(response);
    if (records.isEmpty()) {
      throw new IllegalStateException("Vera incarceration trends: no CSV records in "
          + context.getUrl());
    }
    Map<String, Integer> index = new HashMap<>();
    List<String> header = records.get(0);
    for (int i = 0; i < header.size(); i++) {
      index.put(header.get(i), i);
    }
    List<String> needed = new ArrayList<>();
    needed.add("year");
    needed.add("is_regional_jail");
    for (String c : TEXT_COLUMNS) {
      needed.add(c);
    }
    for (String c : MEASURE_COLUMNS) {
      needed.add(c);
    }
    for (String c : needed) {
      if (!index.containsKey(c)) {
        throw new IllegalStateException("Vera incarceration trends: column '" + c
            + "' missing from header of " + context.getUrl());
      }
    }

    ArrayNode out = MAPPER.createArrayNode();
    for (int r = 1; r < records.size(); r++) {
      List<String> rec = records.get(r);
      boolean hasJail = false;
      for (String c : MEASURE_COLUMNS) {
        if (c.equals("total_pop_15to64")) {
          continue;
        }
        if (!cell(rec, index, c).isEmpty()) {
          hasJail = true;
          break;
        }
      }
      if (!hasJail) {
        continue;
      }
      ObjectNode row = MAPPER.createObjectNode();
      row.put("year", Integer.parseInt(cell(rec, index, "year")));
      for (String c : TEXT_COLUMNS) {
        String v = cell(rec, index, c);
        if (v.isEmpty()) {
          row.putNull(c);
        } else {
          row.put(c, v);
        }
      }
      String regional = cell(rec, index, "is_regional_jail");
      if (regional.isEmpty()) {
        row.putNull("is_regional_jail");
      } else {
        row.put("is_regional_jail", "TRUE".equalsIgnoreCase(regional));
      }
      for (String c : MEASURE_COLUMNS) {
        String v = cell(rec, index, c);
        if (v.isEmpty()) {
          row.putNull(c);
        } else {
          row.put(c, Double.parseDouble(v));
        }
      }
      out.add(row);
    }
    return out.toString();
  }

  private static String cell(List<String> rec, Map<String, Integer> index, String col) {
    int i = index.get(col);
    return i < rec.size() ? rec.get(i).trim() : "";
  }

  /** Minimal RFC 4180 parser: quoted fields, doubled quotes, CRLF or LF row ends. */
  static List<List<String>> parseCsv(String text) {
    List<List<String>> rows = new ArrayList<>();
    List<String> row = new ArrayList<>();
    StringBuilder field = new StringBuilder();
    boolean quoted = false;
    int n = text.length();
    for (int i = 0; i < n; i++) {
      char ch = text.charAt(i);
      if (quoted) {
        if (ch == '"') {
          if (i + 1 < n && text.charAt(i + 1) == '"') {
            field.append('"');
            i++;
          } else {
            quoted = false;
          }
        } else {
          field.append(ch);
        }
      } else if (ch == '"') {
        quoted = true;
      } else if (ch == ',') {
        row.add(field.toString());
        field.setLength(0);
      } else if (ch == '\n' || ch == '\r') {
        if (ch == '\r' && i + 1 < n && text.charAt(i + 1) == '\n') {
          i++;
        }
        row.add(field.toString());
        field.setLength(0);
        rows.add(row);
        row = new ArrayList<>();
      } else {
        field.append(ch);
      }
    }
    if (field.length() > 0 || !row.isEmpty()) {
      row.add(field.toString());
      rows.add(row);
    }
    return rows;
  }
}
