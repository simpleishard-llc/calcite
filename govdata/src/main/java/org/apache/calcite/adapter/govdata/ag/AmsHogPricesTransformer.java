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
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Transformer for the USDA AMS Market News data mart report 2511, the National Daily Direct
 * Prior Day Slaughtered Swine report (LM_HG201), loaded as {@code ag.ams_hog_prices}.
 *
 * <p>A request with {@code allSections=true} returns an array of section objects, each
 * {@code {"reportSection": name, "results": [...]}}. Only the {@code Barrows/Gilts} section
 * is kept: it carries one row per (report date, purchase type) with head count, base price,
 * net price and carcass quality. The other sections are either totals of it (Summary), a
 * subset of it (Barrows/Gilts Negotiated) or a different grain (carcass measurements, the
 * 14-day schedule).
 *
 * <p>The data mart writes numbers as strings with thousands separators ({@code "5,711"}) and
 * dates as {@code MM/dd/yyyy}; both are normalised here. A window with no reports answers
 * with the JSON string {@code "No Results Found. "}, which is the service's own empty
 * signal and yields no rows; any other non-array body is an error.
 */
public class AmsHogPricesTransformer implements ResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(AmsHogPricesTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final DateTimeFormatter AMS_DATE = DateTimeFormatter.ofPattern("MM/dd/yyyy");
  private static final String SECTION = "Barrows/Gilts";
  private static final String NO_RESULTS = "No Results Found.";

  /** Source field to output column, for the numeric fields. */
  private static final String[][] NUMERIC = {
      {"head_count", "head_count"},
      {"base_price", "base_price"},
      {"avg_net_price", "avg_net_price"},
      {"lowest_net_price", "lowest_net_price"},
      {"highest_net_price", "highest_net_price"},
      {"avg_live_weight", "avg_live_weight"},
      {"avg_carcass_weight", "avg_carcass_weight"},
      {"avg_sort_loss", "avg_sort_loss"},
      {"avg_backfat", "avg_backfat"},
      {"avg_loin_depth", "avg_loin_depth"},
      {"loineye_area", "loineye_area"},
      {"avg_lean_percent", "avg_lean_percent"},
  };

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      throw new IllegalStateException("AMS hog prices: empty response for " + context.getUrl());
    }
    JsonNode root;
    try {
      root = MAPPER.readTree(response);
    } catch (java.io.IOException e) {
      throw new IllegalStateException("AMS hog prices: response is not JSON for "
          + context.getUrl() + ": " + abbreviate(response), e);
    }
    if (root.isTextual() && root.asText().trim().startsWith(NO_RESULTS)) {
      LOGGER.info("AMS hog prices: no reports in window {}", context.getDimensionValues());
      return "[]";
    }
    if (!root.isArray()) {
      throw new IllegalStateException("AMS hog prices: unexpected response for "
          + context.getUrl() + ": " + abbreviate(response));
    }

    String year = context.getDimensionValues().get("effective_year");
    if (year == null) {
      throw new IllegalStateException("AMS hog prices: effective_year missing from request");
    }

    ArrayNode out = MAPPER.createArrayNode();
    boolean sectionSeen = false;
    for (JsonNode section : root) {
      if (!SECTION.equals(section.path("reportSection").asText())) {
        continue;
      }
      sectionSeen = true;
      for (JsonNode record : section.path("results")) {
        out.add(transformRecord(record, year));
      }
    }
    if (!sectionSeen) {
      throw new IllegalStateException("AMS hog prices: section '" + SECTION
          + "' missing from response for " + context.getUrl());
    }
    LOGGER.debug("AMS hog prices: {} rows for {}", out.size(), context.getDimensionValues());
    return out.toString();
  }

  private static ObjectNode transformRecord(JsonNode record, String year) {
    ObjectNode row = MAPPER.createObjectNode();
    row.put("year", Integer.parseInt(year));
    row.put("report_date", isoDate(record.path("report_date")));
    row.put("slaughter_date", isoDate(record.path("for_date_begin")));
    row.put("purchase_type", text(record.path("purchase_type")));
    for (String[] f : NUMERIC) {
      JsonNode v = record.path(f[0]);
      String s = text(v);
      if (s == null) {
        row.putNull(f[1]);
      } else {
        row.put(f[1], Double.parseDouble(s.replace(",", "")));
      }
    }
    return row;
  }

  private static String isoDate(JsonNode node) {
    String s = text(node);
    return s == null ? null : LocalDate.parse(s, AMS_DATE).toString();
  }

  private static String text(JsonNode node) {
    if (node == null || node.isMissingNode() || node.isNull()) {
      return null;
    }
    String s = node.asText().trim();
    return s.isEmpty() ? null : s;
  }

  private static String abbreviate(String s) {
    return s.length() > 200 ? s.substring(0, 200) + "..." : s;
  }
}
