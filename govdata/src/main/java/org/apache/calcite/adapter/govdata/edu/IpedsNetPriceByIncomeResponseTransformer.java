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

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Unpivots the family-income-band columns of the NCES IPEDS Student Financial Aid and Net Price
 * bulk CSV ({@code sfa{yy1}{yy2}.csv}) into one row per institution, academic year and band.
 *
 * <p>NCES publishes two column families that never both apply to one institution:
 * {@code NPIS4*}/{@code GIS4*} for public academic-year reporters (students paying the in-state
 * or in-district tuition rate) and {@code NPT4*}/{@code GRN4*} for private institutions and
 * program reporters. {@code net_price_basis} records which family a row came from. Only the
 * survey year's columns (suffix {@code 2}) are read; earlier years come from their own files.
 */
public class IpedsNetPriceByIncomeResponseTransformer extends IpedsBulkCsvTransformer {

  static final String PUBLIC_IN_STATE = "public_in_state";
  static final String PRIVATE_OR_PROGRAM = "private_or_program_reporter";

  private static final String[] BAND_LABELS = {
      "0-30000", "30001-48000", "48001-75000", "75001-110000", "110001+"};
  private static final int[] BAND_MIN = {0, 30001, 48001, 75001, 110001};
  private static final Integer[] BAND_MAX = {30000, 48000, 75000, 110000, null};

  /** Output measure columns, aligned with the source column stems below. */
  private static final String[] MEASURES = {
      "avg_net_price", "title_iv_students_n", "grant_recipients_n", "grant_aid_total",
      "grant_aid_avg"};
  private static final String[] BASES = {PUBLIC_IN_STATE, PRIVATE_OR_PROGRAM};
  /** Source stems per basis; the source column is stem + band number (1-5) + "2". */
  private static final String[][] STEMS = {
      {"NPIS4", "GIS4N", "GIS4G", "GIS4T", "GIS4A"},
      {"NPT4", "GRN4N", "GRN4G", "GRN4T", "GRN4A"}};

  private static final Map<String, String> COLUMN_MAP;

  static {
    Map<String, String> m = new HashMap<String, String>();
    m.put("UNITID", "unitid");
    for (String[] stems : STEMS) {
      for (String stem : stems) {
        for (int band = 1; band <= BAND_LABELS.length; band++) {
          String source = stem + band + "2";
          m.put(source, source);
        }
      }
    }
    COLUMN_MAP = Collections.unmodifiableMap(m);
  }

  @Override String csvBaseName(String effectiveYear) {
    int year = Integer.parseInt(effectiveYear);
    return String.format("sfa%02d%02d", (year - 1) % 100, year % 100);
  }

  @Override Map<String, String> columnMap() {
    return COLUMN_MAP;
  }

  @Override void derive(Map<String, Object> row) {
    // All columns are produced by expand().
  }

  @Override List<Map<String, Object>> expand(Map<String, Object> source) {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(BAND_LABELS.length);
    for (int band = 0; band < BAND_LABELS.length; band++) {
      Map<String, Object> out = null;
      for (int basis = 0; basis < BASES.length; basis++) {
        Object[] values = new Object[MEASURES.length];
        boolean reported = false;
        for (int m = 0; m < MEASURES.length; m++) {
          values[m] = source.get(STEMS[basis][m] + (band + 1) + "2");
          reported |= values[m] != null;
        }
        if (!reported) {
          continue;
        }
        if (out != null) {
          throw new IllegalStateException("IPEDS SFA unitid " + source.get("unitid") + " year "
              + source.get("year") + " reports income band " + BAND_LABELS[band]
              + " under both the public in-state and the private/program columns");
        }
        out = new LinkedHashMap<String, Object>();
        out.put("unitid", source.get("unitid"));
        out.put("year", source.get("year"));
        out.put("income_band", BAND_LABELS[band]);
        out.put("income_min_usd", BAND_MIN[band]);
        out.put("income_max_usd", BAND_MAX[band]);
        out.put("net_price_basis", BASES[basis]);
        for (int m = 0; m < MEASURES.length; m++) {
          out.put(MEASURES[m], values[m]);
        }
      }
      if (out != null) {
        rows.add(out);
      }
    }
    return rows;
  }
}
