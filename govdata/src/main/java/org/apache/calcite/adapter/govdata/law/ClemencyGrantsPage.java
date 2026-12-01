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
package org.apache.calcite.adapter.govdata.law;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser for the Office of the Pardon Attorney's per-president clemency pages
 * ({@code justice.gov/pardon/pardons-granted-president-...}, {@code commutations-granted-...},
 * {@code clemency-grants-president-donald-j-trump-2025-present}).
 *
 * <p>Each page is a run of date headings (h2 or h3, "April 26, 2022" or "May 28, 2025 - 16 Pardons
 * and 6 Commutations") followed by a table with one row per grantee (NAME, DISTRICT, SENTENCED,
 * OFFENSE and, on most pages, PUBLIC DISCLOSURE). Columns are found by header label, because the
 * pages omit DISTRICT or PUBLIC DISCLOSURE in places. A table headed DESCRIPTION is a group grant
 * ("Commutation granted to 1,499 individuals") and yields one row with a recipient count.
 */
final class ClemencyGrantsPage {

  private static final Pattern DATE =
      Pattern.compile("([A-Z][a-z]+)\\s+(\\d{1,2}),\\s*(\\d{4})");
  private static final Pattern GROUP_COUNT =
      Pattern.compile("granted to ([\\d,]+) individuals", Pattern.CASE_INSENSITIVE);

  private ClemencyGrantsPage() {
  }

  /** One grant: a grantee row, or a group grant. */
  static final class Grant {
    final String grantDate;
    final String clemencyType;
    final String recipientName;
    final Integer recipientCount;
    final String groupDescription;
    final String district;
    final String sentence;
    final String offense;
    final String warrantUrl;
    final boolean amended;

    Grant(String grantDate, String clemencyType, String recipientName, Integer recipientCount,
        String groupDescription, String district, String sentence, String offense,
        String warrantUrl, boolean amended) {
      this.grantDate = grantDate;
      this.clemencyType = clemencyType;
      this.recipientName = recipientName;
      this.recipientCount = recipientCount;
      this.groupDescription = groupDescription;
      this.district = district;
      this.sentence = sentence;
      this.offense = offense;
      this.warrantUrl = warrantUrl;
      this.amended = amended;
    }

    Map<String, Object> toRow(String president, String sourceUrl) {
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("grant_date", grantDate);
      row.put("president", president);
      row.put("clemency_type", clemencyType);
      row.put("recipient_name", recipientName);
      row.put("recipient_count", recipientCount);
      row.put("group_description", groupDescription);
      row.put("district", district);
      row.put("sentence", sentence);
      row.put("offense", offense);
      row.put("warrant_url", warrantUrl);
      row.put("amended", amended);
      row.put("source_url", sourceUrl);
      return row;
    }
  }

  /**
   * Parses one page.
   *
   * @param html      page HTML
   * @param pageType  "pardon" or "commutation" when the whole page is one type, null when the page
   *                  mixes both (the 2025-present page); a mixed page's heading names the type
   *                  only on a day with a single type
   * @param baseUrl   page URL, to resolve relative warrant links
   */
  static List<Grant> parse(String html, String pageType, String baseUrl) {
    Document doc = Jsoup.parse(html, baseUrl);
    Element body = doc.selectFirst("div.field_body");
    if (body == null) {
      throw new IllegalArgumentException("No div.field_body in " + baseUrl);
    }
    List<Grant> grants = new ArrayList<Grant>();
    String date = null;
    String headingType = null;
    boolean amended = false;
    String sectionWarrant = null;
    for (Element el : body.children()) {
      String tag = el.tagName();
      if ("h2".equals(tag) || "h3".equals(tag)) {
        String text = el.text().replace(' ', ' ').replace('–', '-').trim();
        Matcher m = DATE.matcher(text);
        if (!m.find()) {
          throw new IllegalArgumentException("Heading without a date: " + text);
        }
        date = isoDate(m);
        String rest = text.substring(m.end());
        boolean pardons = rest.toLowerCase(Locale.ROOT).contains("pardon");
        boolean commutations = rest.toLowerCase(Locale.ROOT).contains("commutation");
        headingType = pardons && !commutations ? "pardon"
            : commutations && !pardons ? "commutation" : null;
        amended = rest.toLowerCase(Locale.ROOT).contains("amended");
        sectionWarrant = null;
      } else if ("p".equals(tag) && date != null) {
        Element a = el.selectFirst("a[href]");
        if (a != null && a.text().toLowerCase(Locale.ROOT).contains("warrant")) {
          sectionWarrant = a.absUrl("href");
        }
      } else if ("table".equals(tag) && date != null) {
        String type = pageType != null ? pageType : headingType;
        parseTable(el, date, type, amended, sectionWarrant, grants);
      }
    }
    return grants;
  }

  private static void parseTable(Element table, String date, String type, boolean amended,
      String sectionWarrant, List<Grant> out) {
    // Most tables have a thead; the Trump 2017-2021 commutations page puts the th row in tbody.
    Element headerRow = table.selectFirst("tr:has(th)");
    if (headerRow == null) {
      // A footnote table ("* This clemency grant supersedes ...") has no header row.
      if (table.text().replace('\u00a0', ' ').trim().startsWith("*")) {
        return;
      }
      throw new IllegalArgumentException("Clemency table without a header row on " + date);
    }
    Elements headers = headerRow.select("> th");
    int name = -1;
    int district = -1;
    int sentenced = -1;
    int offense = -1;
    int disclosure = -1;
    int description = -1;
    for (int i = 0; i < headers.size(); i++) {
      String h = headers.get(i).text().replace(' ', ' ').trim().toUpperCase(Locale.ROOT);
      if (h.startsWith("NAME")) {
        name = i;
      } else if (h.startsWith("DISTRICT")) {
        district = i;
      } else if (h.startsWith("SENTENCED")) {
        sentenced = i;
      } else if (h.startsWith("OFFENSE")) {
        offense = i;
      } else if (h.startsWith("PUBLIC DISCLOSURE")) {
        disclosure = i;
      } else if (h.startsWith("DESCRIPTION")) {
        description = i;
      } else {
        throw new IllegalArgumentException("Unrecognised clemency table column: " + h);
      }
    }
    for (Element tr : table.select("tr")) {
      Elements cells = tr.select("> td");
      if (cells.isEmpty()) {
        continue;
      }
      if (cells.size() != headers.size()) {
        throw new IllegalArgumentException("Row has " + cells.size() + " cells, header has "
            + headers.size() + " on " + date);
      }
      String warrant = null;
      if (disclosure >= 0) {
        Element a = cells.get(disclosure).selectFirst("a[href]");
        if (a != null) {
          warrant = a.absUrl("href");
        }
      }
      if (name >= 0 && cells.get(name).selectFirst("a[href]") != null) {
        // The 2025-present page links the warrant from the name.
        warrant = cells.get(name).selectFirst("a[href]").absUrl("href");
      }
      if (warrant == null) {
        warrant = sectionWarrant;
      }
      if (description >= 0) {
        String text = clean(cells.get(description));
        Matcher m = GROUP_COUNT.matcher(text);
        if (!m.find()) {
          throw new IllegalArgumentException("Group grant without a count on " + date + ": "
              + text);
        }
        String groupType = text.toLowerCase(Locale.ROOT).startsWith("commutation") ? "commutation"
            : text.toLowerCase(Locale.ROOT).startsWith("pardon") ? "pardon" : type;
        out.add(new Grant(date, groupType, null,
            Integer.valueOf(m.group(1).replace(",", "")), text, null, null, null, warrant,
            amended));
      } else {
        out.add(new Grant(date, type, clean(cells.get(name)), Integer.valueOf(1), null,
            district < 0 ? null : clean(cells.get(district)),
            sentenced < 0 ? null : clean(cells.get(sentenced)),
            offense < 0 ? null : clean(cells.get(offense)), warrant, amended));
      }
    }
  }

  private static String clean(Element cell) {
    String t = cell.text().replace(' ', ' ').replaceAll("\\s+", " ").trim();
    return t.isEmpty() ? null : t;
  }

  private static String isoDate(Matcher m) {
    Month month = Month.valueOf(m.group(1).toUpperCase(Locale.ROOT));
    return LocalDate.of(Integer.parseInt(m.group(3)), month, Integer.parseInt(m.group(2)))
        .toString();
  }
}
