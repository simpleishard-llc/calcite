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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;
import org.apache.calcite.adapter.govdata.HeadedPageSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Medicaid state directed payment (SDP) preprints approved by CMS, read from the listing at
 * medicaid.gov (which answers HTTP 403 to non-browser clients, so pages are fetched through a
 * headed browser session). One row per approved preprint.
 *
 * <p>The listing carries no numeric amount field; the dollar cap is written into the description
 * ("... separate payment term amount up to $8,183,729"). {@code stated_amount_usd} is the sum of
 * the dollar figures stated per description paragraph when each paragraph states exactly one (or
 * a "total amount of" figure); {@code amount_basis} says when it could not be read:
 * {@code stated}, {@code not_stated} (no dollar figure, e.g. a fee schedule or percentage) or
 * {@code ambiguous} (several figures in one paragraph, or a malformed figure). A run fails if the
 * listing's own total does not match the rows read or an identifier prefix is not a known state.
 */
public class MedicaidSdpPreprintsTransformer implements StreamingResponseTransformer {

  static final String LISTING_URL =
      "/medicaid/managed-care/guidance/state-directed-payments/approved-state-directed-payment-preprints";
  static final int PAGE_SIZE = 100;
  static final int MAX_PASSES = 4;

  private static final Pattern ITEM_SPLIT = Pattern.compile("usa-accordion-wrapper");
  private static final Pattern DISPLAYING = Pattern.compile(
      "Displaying\\s*<strong>\\s*(\\d+)\\s*-\\s*(\\d+)\\s*</strong>\\s*of\\s*<strong>\\s*(\\d+)\\s*</strong>");
  private static final Pattern IDENTIFIER = Pattern.compile(
      "SDP Identifier:\\s*(.*?)\\s*</button>", Pattern.DOTALL);
  private static final Pattern NODE = Pattern.compile("aria-controls=\"node-(\\d+)\"");
  private static final Pattern STATE = Pattern.compile(
      "margin-top-1em\">\\s*(.*?)\\s*</div>", Pattern.DOTALL);
  private static final Pattern DESCRIPTION = Pattern.compile(
      "margin-bottom-3\">(.*?)</div>\\s*</div>", Pattern.DOTALL);
  private static final Pattern PACKAGE_LINK = Pattern.compile(
      "<a href=\"([^\"]+)\"");
  private static final Pattern DATE = Pattern.compile("([A-Z][a-z]+)\\s+(\\d{1,2}),\\s*(\\d{4})");
  private static final Pattern FIGURE = Pattern.compile(
      "\\$\\s?(\\d[\\d,]*(?:\\.\\d+)?)(?:\\s*(million|billion))?", Pattern.CASE_INSENSITIVE);
  private static final Pattern TOTAL_FIGURE = Pattern.compile(
      "total (?:amount )?of\\s*\\$", Pattern.CASE_INSENSITIVE);
  private static final Pattern GROUPED = Pattern.compile(
      "^(\\d{1,3}(,\\d{3})+|\\d+)(\\.\\d+)?$");
  private static final Pattern CHIPS = Pattern.compile("<span class=\"usa-chip\">(.*?)</span>",
      Pattern.DOTALL);

  private static final Set<String> STATES = new HashSet<String>();

  static {
    String[] s = {"AL", "AK", "AZ", "AR", "CA", "CO", "CT", "DE", "DC", "FL", "GA", "HI", "ID",
        "IL", "IN", "IA", "KS", "KY", "LA", "ME", "MD", "MA", "MI", "MN", "MS", "MO", "MT", "NE",
        "NV", "NH", "NJ", "NM", "NY", "NC", "ND", "OH", "OK", "OR", "PA", "PR", "RI", "SC", "SD",
        "TN", "TX", "UT", "VT", "VA", "WA", "WV", "WI", "WY"};
    for (String a : s) {
      STATES.add(a);
    }
  }

  @Override public String transform(String response, RequestContext context) {
    throw new UnsupportedOperationException(
        "medicaid_sdp_preprints is a StreamingResponseTransformer; call fetchAndTransform");
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context) {
    HeadedPageSession session = HeadedPageSession.get(context);
    // Without an explicit sort the listing's order of ties differs between page loads and a pass
    // shows some preprints twice and misses others (1,214 of 1,216 distinct after four passes);
    // with sort=title:asc one pass is complete. Passes are still merged by node id so a preprint
    // CMS approves mid-read is picked up on the next pass.
    Map<Long, Map<String, Object>> byNode = new LinkedHashMap<Long, Map<String, Object>>();
    int total = -1;
    try {
      for (int pass = 1; pass <= MAX_PASSES; pass++) {
        for (int page = 0;; page++) {
          String url = LISTING_URL + "?limit=" + PAGE_SIZE + "&sort=title:asc&page=" + page;
          String html = session.fetchText(url);
          if (html == null) {
            throw new IllegalStateException("medicaid_sdp_preprints: " + url + " answered 404");
          }
          Matcher d = DISPLAYING.matcher(html);
          if (!d.find()) {
            throw new IllegalStateException("medicaid_sdp_preprints: " + url
                + " has no 'Displaying x - y of N' counter; the listing layout changed");
          }
          int end = Integer.parseInt(d.group(2));
          total = Integer.parseInt(d.group(3));
          for (Map<String, Object> row : parsePage(html)) {
            byNode.put((Long) row.get("node_id"), row);
          }
          if (end >= total) {
            break;
          }
        }
        if (byNode.size() >= total) {
          break;
        }
      }
    } catch (IOException e) {
      throw new RuntimeException("medicaid_sdp_preprints: cannot read the CMS listing", e);
    }
    if (byNode.size() != total) {
      throw new IllegalStateException("medicaid_sdp_preprints: read " + byNode.size()
          + " distinct preprints in " + MAX_PASSES + " passes but the listing reports " + total);
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(byNode.values());
    return rows.iterator();
  }

  /** The preprints on one listing page. */
  static List<Map<String, Object>> parsePage(String html) {
    String[] parts = ITEM_SPLIT.split(html);
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    for (int i = 1; i < parts.length; i++) {
      if (!parts[i].contains("SDP Identifier:")) {
        continue;
      }
      out.add(parseItem(parts[i]));
    }
    return out;
  }

  static Map<String, Object> parseItem(String item) {
    String id = text(required(IDENTIFIER, item, "SDP identifier", item));
    long node = Long.parseLong(required(NODE, item, "node id", id));
    String prefix = id.replaceFirst("^[^A-Za-z]+", "");
    prefix = prefix.length() >= 2 ? prefix.substring(0, 2).toUpperCase(Locale.ROOT) : prefix;
    String stateText = text(required(STATE, item, "state", id));
    String stateName = "No state".equals(stateText) ? null : stateText;
    String stateAbbr;
    String stateBasis;
    if (stateName == null) {
      if (!STATES.contains(prefix)) {
        throw new IllegalStateException("medicaid_sdp_preprints: " + id
            + " lists no state and does not start with a state abbreviation");
      }
      stateAbbr = prefix;
      stateBasis = "identifier_prefix";
    } else {
      stateAbbr = HealthStateCodes.abbr(stateName);
      if (stateAbbr == null) {
        stateAbbr = "District of Columbia".equals(stateName) ? "DC"
            : "Puerto Rico".equals(stateName) ? "PR" : null;
      }
      if (stateAbbr == null) {
        throw new IllegalStateException("medicaid_sdp_preprints: " + id
            + " names an unknown state '" + stateName + "'");
      }
      // CMS's own state field wins; a preprint whose identifier prefix names another state is
      // flagged rather than dropped (IA_Fee_Oth_Renewal_20250701-20260630 lists Florida).
      stateBasis = stateAbbr.equals(prefix) ? "listing" : "listing_conflicts_identifier";
    }
    String descHtml = required(DESCRIPTION, item, "description", id);
    List<String> segments = new ArrayList<String>();
    for (String seg : descHtml.split("(?i)<br\\s*/?>|</p>")) {
      String t = text(seg);
      if (!t.isEmpty()) {
        segments.add(t);
      }
    }
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("node_id", node);
    row.put("sdp_identifier", id);
    row.put("state_abbr", stateAbbr);
    row.put("state_basis", stateBasis);
    row.put("state_name", stateName);
    row.put("description", String.join(" | ", segments));
    row.put("approval_date", labelDate(item, "Approval Date", id));
    row.put("effective_date", labelDate(item, "Effective Date", id));
    String period = labelBlock(item, "State Rating Period", id);
    Matcher dm = DATE.matcher(period);
    List<String> dates = new ArrayList<String>();
    while (dm.find()) {
      dates.add(isoDate(dm, id));
    }
    if (dates.isEmpty() && text(period).contains("No State Rating Period Date")) {
      // CMS prints this text when the state gave no rating period; both dates are then null.
      dates.add(null);
      dates.add(null);
    }
    if (dates.size() != 2) {
      throw new IllegalStateException("medicaid_sdp_preprints: " + id
          + " rating period '" + text(period) + "' does not hold two dates");
    }
    row.put("rating_period_start", dates.get(0));
    row.put("rating_period_end", dates.get(1));
    row.put("payment_types", chips(item, "Payment Type", id));
    row.put("review_type", chips(item, "Review Type", id));
    row.put("approval_period", chips(item, "Approval Period", id));
    row.put("provider_classes", chips(item, "Provider Class", id));
    String links = labelBlock(item, "Links", id);
    Matcher lm = PACKAGE_LINK.matcher(links);
    row.put("approval_package_url",
        lm.find() ? "https://www.medicaid.gov" + lm.group(1).trim() : null);
    amount(segments, row);
    row.put("type", "medicaid_sdp_preprints");
    return row;
  }

  /** Fills stated_amount_usd and amount_basis from the description paragraphs. */
  static void amount(List<String> segments, Map<String, Object> row) {
    BigDecimal sum = BigDecimal.ZERO;
    boolean any = false;
    boolean ambiguous = false;
    for (String seg : segments) {
      Matcher m = FIGURE.matcher(seg);
      List<BigDecimal> figures = new ArrayList<BigDecimal>();
      List<Integer> starts = new ArrayList<Integer>();
      while (m.find()) {
        String digits = m.group(1);
        if (!GROUPED.matcher(digits).matches()) {
          ambiguous = true;
          continue;
        }
        BigDecimal v = new BigDecimal(digits.replace(",", ""));
        String unit = m.group(2);
        if (unit != null) {
          v = v.multiply(unit.toLowerCase(Locale.ROOT).equals("billion")
              ? new BigDecimal("1000000000") : new BigDecimal("1000000"));
        }
        figures.add(v);
        starts.add(m.start());
      }
      if (figures.isEmpty()) {
        continue;
      }
      Matcher t = TOTAL_FIGURE.matcher(seg);
      if (figures.size() == 1) {
        sum = sum.add(figures.get(0));
        any = true;
      } else if (t.find() && starts.contains(t.end() - 1)) {
        sum = sum.add(figures.get(starts.indexOf(t.end() - 1)));
        any = true;
      } else {
        ambiguous = true;
      }
    }
    if (ambiguous) {
      row.put("stated_amount_usd", null);
      row.put("amount_basis", "ambiguous");
    } else if (!any) {
      row.put("stated_amount_usd", null);
      row.put("amount_basis", "not_stated");
    } else {
      row.put("stated_amount_usd", sum.setScale(0, java.math.RoundingMode.HALF_UP).longValueExact());
      row.put("amount_basis", "stated");
    }
  }

  private static String required(Pattern p, String s, String what, String id) {
    Matcher m = p.matcher(s);
    if (!m.find()) {
      throw new IllegalStateException("medicaid_sdp_preprints: no " + what + " in listing item "
          + (id.length() > 80 ? id.substring(0, 80) : id) + "; the listing layout changed");
    }
    return m.group(1);
  }

  /** The text after {@code <b>label:</b>} up to the closing div or the next label. */
  private static String labelBlock(String item, String label, String id) {
    String marker = "<b>" + label + ":</b>";
    int at = item.indexOf(marker);
    if (at < 0) {
      throw new IllegalStateException("medicaid_sdp_preprints: " + id + " has no '" + label
          + "' field; the listing layout changed");
    }
    int from = at + marker.length();
    int to = item.indexOf("</div>", from);
    if (label.equals("Links")) {
      int ul = item.indexOf("</ul>", from);
      to = ul < 0 ? to : ul;
    }
    return item.substring(from, to);
  }

  private static String labelDate(String item, String label, String id) {
    String block = labelBlock(item, label, id);
    Matcher m = DATE.matcher(block);
    if (!m.find()) {
      if (text(block).equals("No " + label)) {
        // CMS prints "No Approval Date" / "No Effective Date" when it holds none.
        return null;
      }
      throw new IllegalStateException("medicaid_sdp_preprints: " + id + " has no date in '"
          + label + "'");
    }
    return isoDate(m, id);
  }

  private static String isoDate(Matcher m, String id) {
    try {
      return LocalDate.parse(m.group(1) + " " + m.group(2) + ", " + m.group(3),
          DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH)).toString();
    } catch (DateTimeParseException e) {
      throw new IllegalStateException("medicaid_sdp_preprints: " + id + " has an unreadable date '"
          + m.group() + "'", e);
    }
  }

  private static String chips(String item, String label, String id) {
    Matcher m = CHIPS.matcher(labelBlock(item, label, id));
    StringBuilder b = new StringBuilder();
    while (m.find()) {
      if (b.length() > 0) {
        b.append("; ");
      }
      b.append(text(m.group(1)));
    }
    // CMS leaves a few fields empty on some preprints; the column is nullable.
    if (b.length() == 0) {
      return null;
    }
    return b.toString();
  }

  private static String text(String html) {
    return html.replaceAll("<[^>]+>", " ").replace("&nbsp;", " ").replace("&amp;", "&")
        .replace("&#39;", "'").replace("&rsquo;", "'").replace("&quot;", "\"")
        .replaceAll("\\s+", " ").trim();
  }
}
