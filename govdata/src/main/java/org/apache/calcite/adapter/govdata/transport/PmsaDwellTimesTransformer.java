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
package org.apache.calcite.adapter.govdata.transport;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns the Pacific Merchant Shipping Association's monthly "San Pedro Bay Ports Container Dwell
 * Times" press posts (the Squarespace {@code ?format=json} feed of the Dwell Times category) into
 * one row per (month, mode). The figures exist only in the posts' prose, so each post is read for
 * the first "N.NN days" figure that follows a truck cue and the first that follows a rail cue.
 *
 * <p>Report month: a post is published in the month after the month it reports (verified on every
 * post from Aug 2023 to Nov 2026), so the report month is the month before {@code publishOn}. When
 * the title names a month it must agree with that, otherwise the transform fails rather than
 * labelling a figure with the wrong month.
 *
 * <p>Scope: posts reporting a month before {@link #FIRST_REPORT_MONTH} are not read; the earlier
 * posts use irregular wording that does not state a comparable per-mode average. Within scope every
 * post must yield at least one figure, else the transform fails. A mode a post states only
 * qualitatively (May 2025 truck: "just under 3 days") has no row for that month.
 */
public class PmsaDwellTimesTransformer implements ResponseTransformer {

  /** First month the feed's wording is parseable (the Aug 2023 post, published Sep 2023). */
  static final LocalDate FIRST_REPORT_MONTH = LocalDate.of(2023, 8, 1);

  static final String PORT_GROUP = "San Pedro Bay (Los Angeles + Long Beach)";

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final Pattern STYLE = Pattern.compile("<style.*?</style>",
      Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
  private static final Pattern TAG = Pattern.compile("<[^>]+>");
  private static final Pattern SPACES = Pattern.compile("\\s+");
  /** Tag removal can leave "7. 19" for "7.19" where the source split a number across elements. */
  private static final Pattern SPLIT_DECIMAL = Pattern.compile("(\\d)\\.\\s+(\\d)");
  private static final Pattern TRUCK_CUE = Pattern.compile(
      "truck|local delivery|containers destined for local", Pattern.CASE_INSENSITIVE);
  private static final Pattern RAIL_CUE = Pattern.compile("rail", Pattern.CASE_INSENSITIVE);
  private static final Pattern DAYS = Pattern.compile("(\\d+\\.\\d\\d)[ -]days?",
      Pattern.CASE_INSENSITIVE);
  /** How far past a cue its figure may sit. */
  private static final int CUE_REACH = 220;
  private static final Pattern TITLE_MONTH = Pattern.compile(
      "\\b(January|February|March|April|May|June|July|August|September|October|November|December)\\b");

  @Override
  public String transform(String response, RequestContext context) {
    try {
      JsonNode items = MAPPER.readTree(response).path("items");
      if (!items.isArray()) {
        throw new IllegalStateException("PMSA dwell feed: no 'items' array in response");
      }
      ArrayNode out = MAPPER.createArrayNode();
      for (JsonNode item : items) {
        addRows(item, out);
      }
      return MAPPER.writeValueAsString(out);
    } catch (RuntimeException e) {
      throw e;
    } catch (Exception e) {
      throw new RuntimeException("PMSA dwell feed: failed to parse", e);
    }
  }

  private static void addRows(JsonNode item, ArrayNode out) {
    String title = unescape(item.path("title").asText(""));
    if (!item.path("publishOn").canConvertToLong()) {
      throw new IllegalStateException("PMSA dwell post '" + title + "' has no publishOn");
    }
    LocalDate published = Instant.ofEpochMilli(item.path("publishOn").asLong())
        .atZone(ZoneOffset.UTC).toLocalDate();
    LocalDate month = published.withDayOfMonth(1).minusMonths(1);
    if (month.isBefore(FIRST_REPORT_MONTH)) {
      return;
    }
    Matcher tm = TITLE_MONTH.matcher(title);
    if (tm.find()) {
      String expected = month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
      if (!expected.equals(tm.group(1))) {
        throw new IllegalStateException("PMSA dwell post '" + title + "' published "
            + published + " names " + tm.group(1) + " but its report month is " + expected);
      }
    }
    String text = bodyText(item.path("body").asText(""));
    String truck = figure(text, TRUCK_CUE, RAIL_CUE);
    String rail = figure(text, RAIL_CUE, TRUCK_CUE);
    if (truck == null && rail == null) {
      throw new IllegalStateException("PMSA dwell post '" + title + "' (" + month
          + "): no truck or rail dwell figure found");
    }
    String url = item.path("fullUrl").asText(null);
    if (truck != null) {
      out.add(row(month, "truck", truck, url));
    }
    if (rail != null) {
      out.add(row(month, "rail", rail, url));
    }
  }

  /**
   * The first "N.NN days" that follows a cue of this mode and comes before the next cue of the
   * other mode, so a sentence comparing against the other mode's figure is not misread.
   */
  static String figure(String text, Pattern mine, Pattern other) {
    Matcher cue = mine.matcher(text);
    while (cue.find()) {
      Matcher next = other.matcher(text);
      int limit = next.find(cue.end()) ? next.start() : text.length();
      Matcher days = DAYS.matcher(text);
      days.region(cue.end(), Math.min(limit, cue.end() + CUE_REACH));
      if (days.find()) {
        return days.group(1);
      }
    }
    return null;
  }

  static String bodyText(String html) {
    String t = STYLE.matcher(html).replaceAll(" ");
    t = TAG.matcher(t).replaceAll("");
    t = SPACES.matcher(unescape(t)).replaceAll(" ");
    return SPLIT_DECIMAL.matcher(t).replaceAll("$1.$2");
  }

  private static String unescape(String s) {
    return s.replace("&amp;", "&").replace("&nbsp;", " ").replace("&#39;", "'")
        .replace("&quot;", "\"").replace("&rsquo;", "\u2019").replace("&lsquo;", "\u2018");
  }

  private static ObjectNode row(LocalDate month, String mode, String days, String url) {
    ObjectNode row = MAPPER.createObjectNode();
    row.put("report_date", month.toString());
    row.put("port_group", PORT_GROUP);
    row.put("mode", mode);
    row.put("dwell_days", Double.parseDouble(days));
    if (url == null) {
      row.putNull("source_url");
    } else {
      row.put("source_url", "https://www.pmsaship.com" + url);
    }
    row.put("type", "port_container_dwell");
    return row;
  }
}
