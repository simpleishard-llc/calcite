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

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Maps a USGS NWIS {@code dv} (daily values) RDB response into {@code streamflow} rows —
 * one row per (site, date) with discharge and gage height.
 *
 * <p>A statewide {@code dv} pull concatenates one RDB block <b>per site</b>, each with its
 * own header whose value columns are named {@code <tsid>_<param>_<stat>} (the {@code tsid}
 * varies by site, so column names differ block to block). For parameter {@code 00060}
 * (discharge, cfs) and {@code 00065} (gage height, ft) only the daily-mean statistic
 * ({@code 00003}) is read; other statistics (maximum, minimum, tidally filtered and tidal
 * high/low values) are not daily means and leave the column null.
 *
 * <p>A site can publish several daily-mean series for one parameter (headwater and tailwater,
 * inside and outside a lock chamber), each on its own datum. One series is read per site block:
 * the first in header order that has a numeric value, so a site's values never mix series.
 * When no series has a numeric value the first is read, which keeps its qualifiers. The
 * {@code year} partition comes from the {@code effective_year} dimension, so it is not emitted.
 */
public class UsgsStreamflowRdbTransformer implements ResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(UsgsStreamflowRdbTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final Pattern DAILY_MEAN_COL = Pattern.compile("^\\d+_(\\d{5})_00003$");

  private static final String P_DISCHARGE = "00060";
  private static final String P_GAGE = "00065";
  private static final Pattern NUMBER = Pattern.compile("^-?(\\d+(\\.\\d*)?|\\.\\d+)$");

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      return "[]";
    }
    try {
      ArrayNode out = MAPPER.createArrayNode();
      String[] header = null;
      List<String[]> rows = new ArrayList<String[]>();

      try (BufferedReader reader = new BufferedReader(new StringReader(response))) {
        String line;
        while ((line = reader.readLine()) != null) {
          if (line.isEmpty() || line.charAt(0) == '#') {
            continue;
          }
          String[] f = UsgsRdbSupport.splitTabs(line);
          if (f.length > 0 && "agency_cd".equals(f[0].trim())) {
            // New per-site header block: emit the previous site's rows.
            emitSite(header, rows, out);
            header = f;
            rows.clear();
            continue;
          }
          if (header != null && !UsgsRdbSupport.isCommentOrTypesRow(line)) {
            rows.add(f);
          }
        }
      }
      emitSite(header, rows, out);
      LOGGER.debug("streamflow: transformed {} daily observations", out.size());
      return MAPPER.writeValueAsString(out);
    } catch (IOException e) {
      throw new RuntimeException("streamflow transform failed: " + e.getMessage(), e);
    }
  }

  private static void emitSite(String[] header, List<String[]> rows, ArrayNode out) {
    if (header == null) {
      return;
    }
    int siteIdx = indexOf(header, "site_no");
    int dateIdx = indexOf(header, "datetime");
    if (siteIdx < 0 || dateIdx < 0) {
      return;
    }
    int dischargeIdx = meanColumn(header, rows, P_DISCHARGE);
    int gageIdx = meanColumn(header, rows, P_GAGE);
    int dischargeCdIdx =
        dischargeIdx < 0 ? -1 : indexOf(header, header[dischargeIdx].trim() + "_cd");
    int gageCdIdx = gageIdx < 0 ? -1 : indexOf(header, header[gageIdx].trim() + "_cd");
    for (String[] f : rows) {
      String site = at(f, siteIdx);
      String date = at(f, dateIdx);
      if (site == null || site.trim().isEmpty() || date == null || date.trim().isEmpty()) {
        continue;
      }
      ObjectNode row = MAPPER.createObjectNode();
      UsgsRdbSupport.putText(row, "site_no", site);
      UsgsRdbSupport.putText(row, "obs_date", date);
      UsgsRdbSupport.putDouble(row, "discharge_cfs", at(f, dischargeIdx));
      UsgsRdbSupport.putText(row, "discharge_qual", at(f, dischargeCdIdx));
      UsgsRdbSupport.putDouble(row, "gage_height_ft", at(f, gageIdx));
      UsgsRdbSupport.putText(row, "gage_height_qual", at(f, gageCdIdx));
      out.add(row);
    }
  }

  /**
   * Returns the column of the daily-mean series read for {@code param}: the first in header
   * order with a numeric value, else the first listed, else -1.
   */
  private static int meanColumn(String[] header, List<String[]> rows, String param) {
    int first = -1;
    for (int i = 0; i < header.length; i++) {
      Matcher m = DAILY_MEAN_COL.matcher(header[i].trim());
      if (!m.matches() || !param.equals(m.group(1))) {
        continue;
      }
      if (hasNumericValue(rows, i)) {
        return i;
      }
      if (first < 0) {
        first = i;
      }
    }
    return first;
  }

  private static boolean hasNumericValue(List<String[]> rows, int column) {
    for (String[] f : rows) {
      String v = UsgsRdbSupport.trimOrNull(at(f, column));
      if (v != null && NUMBER.matcher(v).matches()) {
        return true;
      }
    }
    return false;
  }

  private static int indexOf(String[] header, String name) {
    for (int i = 0; i < header.length; i++) {
      if (name.equals(header[i].trim())) {
        return i;
      }
    }
    return -1;
  }

  private static String at(String[] fields, int i) {
    return i >= 0 && i < fields.length ? fields[i] : null;
  }
}
