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
package org.apache.calcite.adapter.govdata.lands;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transforms the congress.gov HTML of CRS report R42346, "Federal Land Ownership: Overview and
 * Data", into {@code federal_land_acreage_by_state} rows: one per state (and DC), joining the
 * report's "Total Federal Land ... by State" table (federal and total state acreage) to its
 * "Federal Acreage in Each State, by Agency" table.
 *
 * <p>The report is republished irregularly with a new data year, so nothing is located by table
 * position and every published total is reconciled against the rows: a layout change fails the
 * run instead of loading shifted figures.
 */
public class CrsFederalLandAcreageTransformer implements ResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(CrsFederalLandAcreageTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** CRS states that totals may differ from the sum of rows by rounding; observed: 1 acre. */
  static final long ROUNDING_TOLERANCE_ACRES = 5L;

  private static final Pattern STATE_TOTALS_TITLE = Pattern.compile(
      "Total Federal Land in the United States Administered by Five Agencies, by State, (\\d{4})");
  private static final Pattern BY_AGENCY_TITLE = Pattern.compile(
      "Federal Acreage in Each State, by Agency, (\\d{4})");
  private static final Pattern COVER_DATE = Pattern.compile("([A-Z][a-z]+ \\d{1,2}, \\d{4})");

  private static final String[] STATE_TOTALS_HEADER = {
      "", "Total Federal Acreage", "Total Acreage in State"};
  private static final String[] BY_AGENCY_HEADER = {
      "State", "Bureau of Land Management", "U.S. Forest Service",
      "U.S. Fish and Wildlife Service", "National Park Service", "Department of Defense"};
  private static final String[] AGENCY_COLUMNS = {
      "blm_acres", "usfs_acres", "fws_acres", "nps_acres", "dod_acres"};
  private static final String US_TOTAL = "U.S. Total";

  /** Row label as CRS prints it, USPS code, FIPS code. */
  private static final String[][] STATES = {
      {"Alabama", "AL", "01"}, {"Alaska", "AK", "02"}, {"Arizona", "AZ", "04"},
      {"Arkansas", "AR", "05"}, {"California", "CA", "06"}, {"Colorado", "CO", "08"},
      {"Connecticut", "CT", "09"}, {"Delaware", "DE", "10"}, {"DC", "DC", "11"},
      {"Florida", "FL", "12"}, {"Georgia", "GA", "13"}, {"Hawaii", "HI", "15"},
      {"Idaho", "ID", "16"}, {"Illinois", "IL", "17"}, {"Indiana", "IN", "18"},
      {"Iowa", "IA", "19"}, {"Kansas", "KS", "20"}, {"Kentucky", "KY", "21"},
      {"Louisiana", "LA", "22"}, {"Maine", "ME", "23"}, {"Maryland", "MD", "24"},
      {"Massachusetts", "MA", "25"}, {"Michigan", "MI", "26"}, {"Minnesota", "MN", "27"},
      {"Mississippi", "MS", "28"}, {"Missouri", "MO", "29"}, {"Montana", "MT", "30"},
      {"Nebraska", "NE", "31"}, {"Nevada", "NV", "32"}, {"New Hampshire", "NH", "33"},
      {"New Jersey", "NJ", "34"}, {"New Mexico", "NM", "35"}, {"New York", "NY", "36"},
      {"North Carolina", "NC", "37"}, {"North Dakota", "ND", "38"}, {"Ohio", "OH", "39"},
      {"Oklahoma", "OK", "40"}, {"Oregon", "OR", "41"}, {"Pennsylvania", "PA", "42"},
      {"Rhode Island", "RI", "44"}, {"South Carolina", "SC", "45"},
      {"South Dakota", "SD", "46"}, {"Tennessee", "TN", "47"}, {"Texas", "TX", "48"},
      {"Utah", "UT", "49"}, {"Vermont", "VT", "50"}, {"Virginia", "VA", "51"},
      {"Washington", "WA", "53"}, {"West Virginia", "WV", "54"}, {"Wisconsin", "WI", "55"},
      {"Wyoming", "WY", "56"}};

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      throw new IllegalStateException("CRS R42346: empty response from " + context.getUrl());
    }
    Document doc = Jsoup.parse(response);
    // Footnote markers are superscripts glued to row labels ("Hawaii<sup>a</sup>").
    doc.select("sup").remove();

    String reportDate = reportDate(doc);
    CrsTable totals = table(doc, STATE_TOTALS_TITLE, STATE_TOTALS_HEADER);
    CrsTable byAgency = table(doc, BY_AGENCY_TITLE, BY_AGENCY_HEADER);
    if (totals.year != byAgency.year) {
      throw new IllegalStateException("CRS R42346: state-total table is for " + totals.year
          + " but by-agency table is for " + byAgency.year);
    }

    ArrayNode result = MAPPER.createArrayNode();
    long[] agencySums = new long[AGENCY_COLUMNS.length];
    long federalSum = 0;
    long areaSum = 0;
    for (String[] state : STATES) {
      String[] total = totals.row(state[0]);
      String[] agency = byAgency.row(state[0]);
      long federal = acres(total[1]);
      long stateArea = acres(total[2]);

      ObjectNode row = MAPPER.createObjectNode();
      row.put("fiscal_year", byAgency.year);
      row.put("state_fips", state[2]);
      row.put("state_abbr", state[1]);
      row.put("state_name", "DC".equals(state[0]) ? "District of Columbia" : state[0]);
      long rowSum = 0;
      for (int i = 0; i < AGENCY_COLUMNS.length; i++) {
        long value = acres(agency[i + 1]);
        row.put(AGENCY_COLUMNS[i], value);
        agencySums[i] += value;
        rowSum += value;
      }
      reconcile(state[0] + " agency columns", rowSum, federal);
      row.put("federal_acres", federal);
      row.put("state_total_acres", stateArea);
      row.put("report_date", reportDate);
      federalSum += federal;
      areaSum += stateArea;
      result.add(row);
    }

    String[] usTotals = totals.row(US_TOTAL);
    String[] usByAgency = byAgency.row(US_TOTAL);
    reconcile("U.S. federal acreage", federalSum, acres(usTotals[1]));
    reconcile("U.S. total acreage", areaSum, acres(usTotals[2]));
    for (int i = 0; i < AGENCY_COLUMNS.length; i++) {
      reconcile("U.S. " + AGENCY_COLUMNS[i], agencySums[i], acres(usByAgency[i + 1]));
    }
    totals.requireOnly(STATES.length + 1);
    byAgency.requireOnly(STATES.length + 1);

    LOGGER.info("CRS R42346 ({}): {} states, FY{}, {} federal acres across five agencies",
        reportDate, result.size(), byAgency.year, federalSum);
    return result.toString();
  }

  private static String reportDate(Document doc) {
    Element cover = doc.selectFirst("div.CoverDate");
    Matcher m = cover == null ? null : COVER_DATE.matcher(cover.text());
    if (m == null || !m.find()) {
      throw new IllegalStateException("CRS R42346: no cover date; page is not the report HTML");
    }
    return LocalDate.parse(m.group(1), DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US))
        .toString();
  }

  /**
   * Finds the table captioned by {@code title}, checks its leading header cells, and keeps the
   * data rows up to and including "U.S. Total". Rows after it (territories, overseas, agency
   * total) are outside this table's state grain.
   */
  private static CrsTable table(Document doc, Pattern title, String[] header) {
    for (Element caption : doc.select("p.TableTitle")) {
      Matcher m = title.matcher(normalize(caption.text()));
      if (!m.find()) {
        continue;
      }
      Element table = caption.parent().nextElementSibling();
      if (table == null || !"table".equals(table.tagName())) {
        throw new IllegalStateException("CRS R42346: no table follows caption " + m.group());
      }
      List<String[]> rows = new ArrayList<String[]>();
      for (Element tr : table.select("tr")) {
        List<String> cells = new ArrayList<String>();
        for (Element td : tr.select("td, th")) {
          cells.add(normalize(td.text()));
        }
        rows.add(cells.toArray(new String[0]));
      }
      if (rows.isEmpty() || rows.get(0).length < header.length) {
        throw new IllegalStateException("CRS R42346: table " + m.group() + " has no header");
      }
      for (int i = 0; i < header.length; i++) {
        if (!header[i].equals(rows.get(0)[i])) {
          throw new IllegalStateException("CRS R42346: table " + m.group() + " column " + i
              + " is '" + rows.get(0)[i] + "', expected '" + header[i] + "'");
        }
      }
      Map<String, String[]> byLabel = new LinkedHashMap<String, String[]>();
      for (String[] row : rows.subList(1, rows.size())) {
        if (row.length != rows.get(0).length) {
          throw new IllegalStateException("CRS R42346: table " + m.group() + " row '"
              + (row.length > 0 ? row[0] : "") + "' has " + row.length + " cells");
        }
        if (byLabel.put(row[0], row) != null) {
          throw new IllegalStateException("CRS R42346: table " + m.group()
              + " repeats row " + row[0]);
        }
        if (US_TOTAL.equals(row[0])) {
          return new CrsTable(m.group(), Integer.parseInt(m.group(1)), byLabel);
        }
      }
      throw new IllegalStateException("CRS R42346: table " + m.group() + " has no U.S. Total row");
    }
    throw new IllegalStateException("CRS R42346: no table captioned /" + title.pattern() + "/");
  }

  private static String normalize(String text) {
    return text.replace(' ', ' ').replaceAll("\\s+", " ").trim();
  }

  private static long acres(String cell) {
    return Long.parseLong(cell.replace(",", ""));
  }

  private static void reconcile(String what, long computed, long published) {
    if (Math.abs(computed - published) > ROUNDING_TOLERANCE_ACRES) {
      throw new IllegalStateException("CRS R42346: " + what + " sum to " + computed
          + " but the report publishes " + published);
    }
  }

  /** One captioned report table, keyed by row label. */
  private static final class CrsTable {
    private final String caption;
    private final int year;
    private final Map<String, String[]> rows;

    CrsTable(String caption, int year, Map<String, String[]> rows) {
      this.caption = caption;
      this.year = year;
      this.rows = rows;
    }

    String[] row(String label) {
      String[] row = rows.get(label);
      if (row == null) {
        throw new IllegalStateException("CRS R42346: table " + caption + " has no row " + label);
      }
      return row;
    }

    void requireOnly(int expected) {
      if (rows.size() != expected) {
        throw new IllegalStateException("CRS R42346: table " + caption + " has " + rows.size()
            + " rows through U.S. Total, expected " + expected + ": " + rows.keySet());
      }
    }
  }
}
