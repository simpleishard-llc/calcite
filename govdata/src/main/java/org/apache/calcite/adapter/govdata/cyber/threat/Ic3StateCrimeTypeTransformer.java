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
package org.apache.calcite.adapter.govdata.cyber.threat;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * IC3 complaints and losses by state and crime type for one data year, from the report's state
 * pages ({@code <year>State/?s=<id>}). One fetch unit covers every state and territory the
 * year's index page lists, so a year is written whole.
 */
public class Ic3StateCrimeTypeTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final long PAUSE_MILLIS = 1000L;
  private static final int MIN_AREAS = 50;

  private static final Map<String, String> MEASURES = measures();
  private static final Map<String, String> STATE_CODES = stateCodes();

  @Override public String transform(String response, RequestContext context) {
    int year = Ic3Reports.dataYear(context);
    String base = Ic3Reports.REPORTS_BASE + year + "State/";
    try {
      Map<String, String> areas = areas(fetch(base));
      ArrayNode rows = MAPPER.createArrayNode();
      for (Map.Entry<String, String> area : areas.entrySet()) {
        Thread.sleep(PAUSE_MILLIS);
        String url = base + "?s=" + area.getKey();
        parsePage(fetch(url), year, area.getValue(), url, rows);
      }
      return MAPPER.writeValueAsString(rows);
    } catch (IOException e) {
      throw new IllegalStateException("IC3 state tables: failed to read " + base, e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("IC3 state tables: interrupted reading " + base, e);
    }
  }

  private static String fetch(String url) throws IOException {
    return new String(Ic3Reports.download(url), StandardCharsets.UTF_8);
  }

  /** The state selector of the index page: page id to area name. */
  static Map<String, String> areas(String html) {
    Map<String, String> areas = new LinkedHashMap<String, String>();
    for (Element option : Jsoup.parse(html).select("select[name=s] option")) {
      areas.put(option.attr("value"), option.text().trim());
    }
    if (areas.size() < MIN_AREAS) {
      throw new IllegalStateException("State selector lists only " + areas.size() + " areas");
    }
    return areas;
  }

  /** Appends one row per crime type or descriptor of a state page. */
  static void parsePage(String html, int year, String area, String url, ArrayNode rows) {
    Document page = Jsoup.parse(html);
    String title = page.title().trim();
    if (!title.equals(year + " " + area + " IC3 Annual Report")) {
      throw new IllegalStateException("Expected " + year + " " + area + " at " + url
          + " but the page is titled '" + title + "'");
    }
    String code = STATE_CODES.get(area);
    if (code == null) {
      throw new IllegalStateException("Unknown IC3 area '" + area + "' at " + url);
    }
    Map<String, ObjectNode> byType = new LinkedHashMap<String, ObjectNode>();
    int tables = 0;
    for (Element table : page.select("table.crimetype")) {
      String caption = table.select("caption").text().trim();
      String measure = MEASURES.get(caption);
      if (measure == null) {
        throw new IllegalStateException("Unknown table '" + caption + "' at " + url);
      }
      tables++;
      boolean descriptor = false;
      for (Element tr : table.select("tbody tr")) {
        Elements cells = tr.select("td");
        if (cells.size() == 1) {
          descriptor |= cells.get(0).text().startsWith("Descriptors");
          continue;
        }
        if (cells.size() % 2 != 0) {
          throw new IllegalStateException("Unpaired cells in '" + caption + "' at " + url);
        }
        for (int i = 0; i < cells.size(); i += 2) {
          String name = clean(cells.get(i).text());
          if (name.isEmpty()) {
            continue; // spacer cell
          }
          String key = descriptor + "|" + name;
          ObjectNode row = byType.get(key);
          if (row == null) {
            row = rows.addObject();
            row.put("state_name", area);
            row.put("state_abbr", code);
            row.put("crime_type", Ic3Reports.crimeType(name));
            row.put("crime_type_published", name);
            row.put("is_descriptor", descriptor);
            for (String column : MEASURES.values()) {
              row.putNull(column);
            }
            row.put("source_url", url);
            byType.put(key, row);
          }
          row.put(measure, amount(clean(cells.get(i + 1).text()), url));
        }
      }
    }
    if (tables != MEASURES.size() || byType.isEmpty()) {
      throw new IllegalStateException("Expected " + MEASURES.size() + " crime type tables, found "
          + tables + " with " + byType.size() + " types at " + url);
    }
  }

  private static String clean(String text) {
    return text.replace(' ', ' ').trim();
  }

  private static long amount(String text, String url) {
    String digits = text.replace("$", "").replace(",", "");
    if (!digits.matches("\\d+")) {
      throw new IllegalStateException("Unreadable figure '" + text + "' at " + url);
    }
    return Long.parseLong(digits);
  }

  private static Map<String, String> measures() {
    Map<String, String> m = new LinkedHashMap<String, String>();
    m.put("Crime Type by Victim Count", "victim_count");
    m.put("Crime Type by Victim Loss", "victim_loss_usd");
    m.put("Crime Type by Subject Count", "subject_count");
    m.put("Crime Type by Subject Loss", "subject_loss_usd");
    return Collections.unmodifiableMap(m);
  }

  private static Map<String, String> stateCodes() {
    String[] pairs = {
        "Alabama:AL", "Alaska:AK", "American Samoa:AS", "Arizona:AZ", "Arkansas:AR",
        "California:CA", "Colorado:CO", "Connecticut:CT", "Delaware:DE",
        "District of Columbia:DC", "Florida:FL", "Georgia:GA", "Guam:GU", "Hawaii:HI",
        "Idaho:ID", "Illinois:IL", "Indiana:IN", "Iowa:IA", "Kansas:KS", "Kentucky:KY",
        "Louisiana:LA", "Maine:ME", "Maryland:MD", "Massachusetts:MA", "Michigan:MI",
        "Minnesota:MN", "Mississippi:MS", "Missouri:MO", "Montana:MT", "Nebraska:NE",
        "Nevada:NV", "New Hampshire:NH", "New Jersey:NJ", "New Mexico:NM", "New York:NY",
        "North Carolina:NC", "North Dakota:ND", "Northern Mariana Islands:MP", "Ohio:OH",
        "Oklahoma:OK", "Oregon:OR", "Pennsylvania:PA", "Puerto Rico:PR", "Rhode Island:RI",
        "South Carolina:SC", "South Dakota:SD", "Tennessee:TN", "Texas:TX",
        "United States Minor Outlying Islands:UM", "Utah:UT", "Vermont:VT",
        "Virgin Islands:VI", "Virgin Islands, U.S.:VI", "Virginia:VA", "Washington:WA", "West Virginia:WV",
        "Wisconsin:WI", "Wyoming:WY"};
    Map<String, String> m = new HashMap<String, String>();
    for (String pair : pairs) {
      int colon = pair.indexOf(':');
      m.put(pair.substring(0, colon), pair.substring(colon + 1));
    }
    return Collections.unmodifiableMap(m);
  }
}
