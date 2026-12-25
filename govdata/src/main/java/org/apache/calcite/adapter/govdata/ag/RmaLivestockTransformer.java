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
package org.apache.calcite.adapter.govdata.ag;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Streaming transformer for the USDA RMA livestock and dairy participation Summary of
 * Business files: Livestock Risk Protection (LRP), Livestock Gross Margin (LGM) and Dairy
 * Revenue Protection (DRP).
 *
 * <p>Each plan publishes one pipe-delimited, header-less zip per commodity year under
 * {@code Summary_of_Business/livestock_and_dairy_participation/}, with a different record
 * layout per plan (LRP 31 fields, LGM 57, DRP 31). All three are mapped onto one column set;
 * columns a plan does not carry are null. The plan is read from the file name in the URL
 * ({@code lrp_YYYY}, {@code lgm_YYYY}, {@code drp_YYYY}); the DRP file on the server is
 * {@code drp_YYYY_0002.zip}, so the version suffix is added here.
 *
 * <p>DRP began with crop year 2019 and RMA publishes no earlier DRP file. A DRP request before
 * that year is therefore an expected absence and yields no rows; any other non-2xx response
 * fails the load.
 */
public class RmaLivestockTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(RmaLivestockTransformer.class);

  private static final Pattern PLAN_FILE = Pattern.compile("/(lrp|lgm|drp)_(\\d{4})\\.zip$");
  private static final int DRP_FIRST_YEAR = 2019;
  private static final String DRP_FILE_VERSION = "_0002";
  private static final int LGM_MARKETING_FIRST = 15;
  private static final int LGM_MARKETING_COUNT = 11;
  /** RMA commodity code for dairy cattle; LGM marketings for it are hundredweight of milk. */
  private static final String LGM_DAIRY_COMMODITY = "0847";

  private static final int LRP_FIELDS = 31;
  private static final int LGM_FIELDS = 57;
  private static final int DRP_FIELDS = 31;

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    final String requestUrl = context.getUrl();
    Matcher m = PLAN_FILE.matcher(requestUrl);
    if (!m.find()) {
      throw new IOException("RMA livestock URL is not lrp_/lgm_/drp_{year}.zip: " + requestUrl);
    }
    final String plan = m.group(1);
    final int year = Integer.parseInt(m.group(2));
    if ("drp".equals(plan) && year < DRP_FIRST_YEAR) {
      LOGGER.info("RMA livestock: no DRP file before {} (requested {})", DRP_FIRST_YEAR, year);
      return Collections.<Map<String, Object>>emptyList().iterator();
    }
    final String url = "drp".equals(plan)
        ? requestUrl.substring(0, requestUrl.length() - ".zip".length()) + DRP_FILE_VERSION + ".zip"
        : requestUrl;
    final BufferedReader reader = new BufferedReader(new InputStreamReader(
        RmaSummaryOfBusinessTransformer.openFirstZipEntry(url), StandardCharsets.UTF_8));
    return new Iterator<Map<String, Object>>() {
      private final ArrayDeque<Map<String, Object>> pending = new ArrayDeque<Map<String, Object>>();
      private boolean closed;

      private void fill() {
        try {
          String line;
          while (pending.isEmpty() && (line = reader.readLine()) != null) {
            if (!line.isEmpty()) {
              pending.add(parseRow(plan, line, url));
            }
          }
        } catch (IOException e) {
          throw new RuntimeException("Failed streaming RMA livestock file: " + url, e);
        }
        if (pending.isEmpty() && !closed) {
          closed = true;
          try {
            reader.close();
          } catch (IOException ignored) {
            // best-effort
          }
        }
      }

      @Override public boolean hasNext() {
        fill();
        return !pending.isEmpty();
      }

      @Override public Map<String, Object> next() {
        fill();
        if (pending.isEmpty()) {
          throw new NoSuchElementException();
        }
        return pending.poll();
      }
    };
  }

  static Map<String, Object> parseRow(String plan, String line, String url) {
    String[] p = line.split("\\|", -1);
    int expected = "lrp".equals(plan) ? LRP_FIELDS : "lgm".equals(plan) ? LGM_FIELDS : DRP_FIELDS;
    if (p.length != expected) {
      throw new RuntimeException("RMA " + plan + " row has " + p.length + " fields, expected "
          + expected + " in " + url + " - layout mismatch: " + line);
    }
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("plan", plan.toUpperCase(java.util.Locale.ROOT));
    row.put("reinsurance_year", intOf(p[0], "reinsurance_year", url));
    row.put("year", intOf(p[1], "year", url));
    String state = str(p[2]);
    String county = str(p[4]);
    row.put("state_fips", state);
    row.put("state_abbr", str(p[3]));
    row.put("county_code", county);
    row.put("county_fips", state == null || county == null ? null : state + county);
    row.put("county_name", str(p[5]));
    row.put("commodity_code", str(p[6]));
    row.put("commodity_name", str(p[7]));
    row.put("insurance_plan_code", str(p[8]));
    row.put("insurance_plan_name", str(p[9]));

    // DRP carries two extra coverage-type fields after the plan name; shift the rest.
    int o = 10;
    if ("drp".equals(plan)) {
      row.put("coverage_type_code", str(p[10]));
      row.put("coverage_type_desc", str(p[11]));
      o = 12;
    }
    row.put("type_code", str(p[o]));
    row.put("type_name", str(p[o + 1]));
    row.put("practice_code", str(p[o + 2]));
    row.put("practice_name", str(p[o + 3]));
    row.put("sales_effective_date", date(p[o + 4]));
    int f = o + 5;

    if ("lrp".equals(plan)) {
      row.put("endorsement_length_weeks", intOf(p[f], "endorsement_length_weeks", url));
      row.put("coverage_price", dbl(p[f + 1], "coverage_price", url));
      row.put("expected_end_value", dbl(p[f + 2], "expected_end_value", url));
      row.put("coverage_level", dbl(p[f + 3], "coverage_level", url));
      row.put("rate", dbl(p[f + 4], "rate", url));
      row.put("cost_per_cwt", dbl(p[f + 5], "cost_per_cwt", url));
      row.put("end_date", date(p[f + 6]));
      row.put("endorsements_earning_premium", lng(p[f + 7], "endorsements_earning_premium", url));
      row.put("endorsements_indemnified", lng(p[f + 8], "endorsements_indemnified", url));
      row.put("insured_quantity", dbl(p[f + 9], "insured_quantity", url));
      row.put("quantity_unit", "head");
      row.put("total_hundredweight", dbl(p[f + 10], "total_hundredweight", url));
      money(row, p, f + 11, "subsidy_amount", "total_premium_amount", "producer_premium_amount",
          url);
      row.put("liability_amount", dbl(p[f + 14], "liability_amount", url));
      row.put("indemnity_amount", dbl(p[f + 15], "indemnity_amount", url));
    } else if ("drp".equals(plan)) {
      row.put("coverage_level", dbl(p[f], "coverage_level", url));
      row.put("protection_factor", dbl(p[f + 1], "protection_factor", url));
      row.put("class_price_weighting_factor", dbl(p[f + 2], "class_price_weighting_factor", url));
      row.put("component_price_weighting_factor",
          dbl(p[f + 3], "component_price_weighting_factor", url));
      row.put("declared_butterfat_test", dbl(p[f + 4], "declared_butterfat_test", url));
      row.put("declared_protein_test", dbl(p[f + 5], "declared_protein_test", url));
      row.put("endorsements_earning_premium", lng(p[f + 6], "endorsements_earning_premium", url));
      row.put("endorsements_indemnified", lng(p[f + 7], "endorsements_indemnified", url));
      row.put("insured_quantity", dbl(p[f + 8], "insured_quantity", url));
      row.put("quantity_unit", "cwt");
      money(row, p, f + 9, "subsidy_amount", "total_premium_amount", "producer_premium_amount",
          url);
      row.put("liability_amount", dbl(p[f + 12], "liability_amount", url));
      row.put("indemnity_amount", dbl(p[f + 13], "indemnity_amount", url));
    } else {
      // LGM: 11 monthly target marketings, then corn and soybean-meal equivalents (months
      // 2-11, not carried), then endorsement counts, deductible, three cattle weights (not
      // carried), liability, total premium, subsidy, producer premium, indemnity.
      double marketings = 0;
      for (int i = 0; i < LGM_MARKETING_COUNT; i++) {
        marketings += dbl(p[LGM_MARKETING_FIRST + i], "target_marketings", url);
      }
      row.put("insured_quantity", marketings);
      row.put("quantity_unit", LGM_DAIRY_COMMODITY.equals(row.get("commodity_code")) ? "cwt"
          : "head");
      row.put("endorsements_earning_premium", lng(p[46], "endorsements_earning_premium", url));
      row.put("endorsements_indemnified", lng(p[47], "endorsements_indemnified", url));
      row.put("deductible_per_head", dbl(p[48], "deductible_per_head", url));
      row.put("liability_amount", dbl(p[52], "liability_amount", url));
      row.put("total_premium_amount", dbl(p[53], "total_premium_amount", url));
      row.put("subsidy_amount", dbl(p[54], "subsidy_amount", url));
      row.put("producer_premium_amount", dbl(p[55], "producer_premium_amount", url));
      row.put("indemnity_amount", dbl(p[56], "indemnity_amount", url));
    }
    return row;
  }

  /** LRP and DRP order: subsidy, total premium, producer premium. */
  private static void money(Map<String, Object> row, String[] p, int i, String subsidy,
      String total, String producer, String url) {
    row.put(subsidy, dbl(p[i], subsidy, url));
    row.put(total, dbl(p[i + 1], total, url));
    row.put(producer, dbl(p[i + 2], producer, url));
  }

  private static String str(String raw) {
    String t = raw.trim();
    return t.isEmpty() ? null : t;
  }

  /** Dates arrive as yyyy-MM-dd (LRP, LGM) or yyyy-MM-dd HH:mm:ss.SSS (DRP); blank is null. */
  private static String date(String raw) {
    String t = raw.trim();
    return t.isEmpty() ? null : t.substring(0, 10);
  }

  private static Integer intOf(String raw, String field, String url) {
    return Integer.valueOf((int) lngRequired(raw, field, url));
  }

  private static Long lng(String raw, String field, String url) {
    return Long.valueOf(lngRequired(raw, field, url));
  }

  private static long lngRequired(String raw, String field, String url) {
    try {
      return Long.parseLong(raw.trim());
    } catch (NumberFormatException e) {
      throw new RuntimeException("RMA field '" + field + "' not an integer: '" + raw + "' in "
          + url, e);
    }
  }

  private static Double dbl(String raw, String field, String url) {
    try {
      return Double.valueOf(raw.trim());
    } catch (NumberFormatException e) {
      throw new RuntimeException("RMA field '" + field + "' not a number: '" + raw + "' in "
          + url, e);
    }
  }
}
