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

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * DataProvider for {@code ag.wasde_livestock_projections}: the animal-product tables of every
 * WASDE (World Agricultural Supply and Demand Estimates) release of one calendar year.
 *
 * <p>Read from each release's XML: U.S. Meats Supply and Use, U.S. Quarterly Animal Product
 * Production, U.S. Quarterly Prices for Animal Products and U.S. Egg Supply and Use. The annual
 * columns print the previous month's projection beside the current one; only the current
 * release's column is kept, because the previous one is that earlier release's own row.
 * Until May 2019 price forecasts were published as ranges: those rows carry the bounds in
 * {@code value_low} and {@code value_high} and their midpoint in {@code value}.
 * A label, period or value this class does not recognise fails the load.
 */
public class WasdeLivestockProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(WasdeLivestockProvider.class);

  static final String MEATS = "meat_supply_use";
  static final String PRODUCTION = "quarterly_production";
  static final String PRICES = "quarterly_prices";
  static final String EGGS = "egg_supply_use";

  private static final Pattern MATRIX_PREFIX = Pattern.compile("^m[0-9]+_");
  private static final Pattern TRAILING_DIGITS = Pattern.compile("[0-9]+$");
  private static final Pattern FOOTNOTE = Pattern.compile("\\s*[0-9]+\\s*/");
  private static final Pattern YEAR_LABEL =
      Pattern.compile("([0-9]{4})(?:\\s*(Est\\.|Proj\\.))?");
  private static final Pattern QUARTER_LABEL = Pattern.compile("(IV|III|II|I)\\s*(\\*?)");
  private static final Pattern MONTH_COLUMN =
      Pattern.compile("([A-Za-z]{3,})\\.?(?:\\s*(Est\\.|Proj\\.))?");

  private static final Pattern RANGE =
      Pattern.compile("([0-9]+(?:\\.[0-9]+)?)\\s*-\\s*([0-9]+(?:\\.[0-9]+)?)");

  private static final Map<String, String> COMMODITIES = new HashMap<String, String>();
  private static final Map<String, String> ATTRIBUTES = new HashMap<String, String>();
  private static final Map<String, Integer> QUARTERS = new HashMap<String, Integer>();

  static {
    COMMODITIES.put("beef", "Beef");
    COMMODITIES.put("pork", "Pork");
    COMMODITIES.put("red meat", "Total red meat");
    COMMODITIES.put("total red meat", "Total red meat");
    COMMODITIES.put("broiler", "Broiler");
    COMMODITIES.put("broilers", "Broiler");
    COMMODITIES.put("turkey", "Turkey");
    COMMODITIES.put("turkeys", "Turkey");
    COMMODITIES.put("total poultry", "Total poultry");
    COMMODITIES.put("red meat & poultry", "Total red meat and poultry");
    COMMODITIES.put("egg", "Eggs");
    COMMODITIES.put("eggs", "Eggs");
    COMMODITIES.put("milk", "Milk");
    COMMODITIES.put("steers", "Steers");
    COMMODITIES.put("barrows and gilts", "Barrows and gilts");

    ATTRIBUTES.put("beginning stocks", "Beginning Stocks");
    ATTRIBUTES.put("production", "Production");
    ATTRIBUTES.put("imports", "Imports");
    ATTRIBUTES.put("total supply", "Total Supply");
    ATTRIBUTES.put("exports", "Exports");
    ATTRIBUTES.put("ending stocks", "Ending Stocks");
    ATTRIBUTES.put("total use", "Total Use");
    ATTRIBUTES.put("per capita", "Disappearance Per Capita");
    ATTRIBUTES.put("per capita (number)", "Disappearance Per Capita");
    ATTRIBUTES.put("hatching use", "Hatching Use");
    ATTRIBUTES.put("disappearance total", "Total Disappearance");
    // The January 2011 XML cuts these two egg-table labels short.
    ATTRIBUTES.put("beginning sto", "Beginning Stocks");
    ATTRIBUTES.put("disappearance to", "Total Disappearance");

    QUARTERS.put("I", 1);
    QUARTERS.put("II", 2);
    QUARTERS.put("III", 3);
    QUARTERS.put("IV", 4);
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String yearValue = variables.get("year");
    if (yearValue == null) {
      throw new IOException("WASDE: no year dimension value");
    }
    Map<YearMonth, WasdeReleaseIndex.Release> releases =
        WasdeReleaseIndex.releasesFor(config.getSource().getUrl(), Integer.parseInt(yearValue));
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (Map.Entry<YearMonth, WasdeReleaseIndex.Release> entry : releases.entrySet()) {
      final String url = entry.getValue().xmlUrl;
      List<Map<String, Object>> release;
      try (InputStream in = rawCache.openStream(url,
          () -> CompleteBody.of(WasdeReleaseIndex.open(url)))) {
        release = parse(in, entry.getKey(), entry.getValue().date, url);
      }
      LOGGER.info("WASDE: {} release {} gave {} rows", entry.getKey(), url, release.size());
      rows.addAll(release);
    }
    return rows.iterator();
  }

  /** Rows of the animal-product tables in one release's XML. */
  static List<Map<String, Object>> parse(InputStream xml, YearMonth reportMonth,
      LocalDate releaseDate, String source) throws IOException {
    Element root = read(xml, source).getDocumentElement();
    Release release = new Release(reportMonth, releaseDate, source);
    boolean meats = false;
    boolean quarterly = false;
    boolean eggs = false;
    for (Element subReport : children(root)) {
      for (Element report : children(subReport)) {
        if (!"Report".equals(report.getTagName())) {
          continue;
        }
        String title = collapse(report.getAttribute("sub_report_title"));
        if (title.startsWith("U.S. Meats Supply and Use")) {
          release.checkMonth(report);
          release.walk(matrix(report, "matrix1", source), MEATS);
          meats = true;
        } else if (title.startsWith("U.S. Quarterly Animal Product Production")) {
          release.checkMonth(report);
          release.walk(matrix(report, "matrix1", source), PRODUCTION);
          release.walk(matrix(report, "matrix2", source), PRICES);
          quarterly = true;
        } else if (title.startsWith("U.S. Egg Supply and Use")) {
          release.checkMonth(report);
          release.walk(matrix(report, "matrix1", source), EGGS);
          eggs = true;
        }
      }
    }
    if (!meats || !quarterly || !eggs) {
      throw new IOException("WASDE: missing table in " + source + " (meats=" + meats
          + ", quarterly=" + quarterly + ", eggs=" + eggs + ")");
    }
    return new ArrayList<Map<String, Object>>(release.rows.values());
  }

  /** Accumulates the rows of one release. */
  private static final class Release {
    private final YearMonth reportMonth;
    private final LocalDate releaseDate;
    private final String source;
    private final Map<String, Map<String, Object>> rows =
        new LinkedHashMap<String, Map<String, Object>>();

    /** Est./Proj. marker of each quarterly table's annual column, by table and year. */
    private final Map<String, String> annualMarkers = new HashMap<String, String>();

    Release(YearMonth reportMonth, LocalDate releaseDate, String source) {
      this.reportMonth = reportMonth;
      this.releaseDate = releaseDate;
      this.source = source;
    }

    void checkMonth(Element report) throws IOException {
      String expected = reportMonth.getMonth().getDisplayName(TextStyle.FULL, Locale.US) + " "
          + reportMonth.getYear();
      String actual = collapse(report.getAttribute("Report_Month"));
      if (!expected.equals(actual)) {
        throw new IOException("WASDE: " + source + " says it is the " + actual
            + " report, listed as " + expected);
      }
    }

    void walk(Element matrix, String table) throws IOException {
      int before = rows.size();
      walk(matrix, table, new HashMap<String, String>());
      if (rows.size() == before) {
        throw new IOException("WASDE: no values in the " + table + " table of " + source);
      }
    }

    private void walk(Element element, String table, Map<String, String> inherited)
        throws IOException {
      Map<String, String> context = new HashMap<String, String>(inherited);
      NamedNodeMap attributes = element.getAttributes();
      for (int i = 0; i < attributes.getLength(); i++) {
        Node attribute = attributes.item(i);
        String name = MATRIX_PREFIX.matcher(attribute.getNodeName()).replaceFirst("");
        context.put(TRAILING_DIGITS.matcher(name).replaceFirst(""), attribute.getNodeValue());
      }
      if ("Cell".equals(element.getTagName()) && context.containsKey("cell_value")) {
        add(table, context);
      }
      for (Element child : children(element)) {
        walk(child, table, context);
      }
    }

    private void add(String table, Map<String, String> context) throws IOException {
      String text = context.get("cell_value").replace(",", "").trim();
      if (text.isEmpty()) {
        return;
      }
      Matcher yearLabel = YEAR_LABEL.matcher(collapse(require(context, "market_year", table)));
      if (!yearLabel.matches()) {
        throw new IOException("WASDE: unrecognised year label '" + context.get("market_year")
            + "' in " + table + " of " + source);
      }
      Integer marketYear = Integer.valueOf(yearLabel.group(1));
      String column = collapse(require(context, "forecast_month", table));

      String periodType = "annual";
      Integer quarter = null;
      String estimateType = estimateType(yearLabel.group(2));
      if (PRODUCTION.equals(table) || PRICES.equals(table)) {
        Matcher quarterLabel = QUARTER_LABEL.matcher(column);
        Matcher monthColumn = MONTH_COLUMN.matcher(column);
        if (quarterLabel.matches()) {
          periodType = "quarter";
          quarter = QUARTERS.get(quarterLabel.group(1));
          estimateType = quarterLabel.group(2).isEmpty() ? "actual" : "projection";
        } else if (!"Annual".equals(column)) {
          if (!monthColumn.matches()) {
            throw new IOException("WASDE: unrecognised period '" + column + "' in " + table
                + " of " + source);
          }
          // Some 2010 releases head one of a year's two month columns with the month alone;
          // the other column, printed before or after it, carries the marker for the year.
          String markerKey = table + "|" + marketYear;
          String marker = monthColumn.group(2);
          if (marker != null) {
            annualMarkers.put(markerKey, marker);
          }
          if (!isReportMonth(monthColumn.group(1))) {
            return;
          }
          if (marker == null) {
            marker = annualMarkers.get(markerKey);
          }
          if (marker == null) {
            throw new IOException("WASDE: no Est./Proj. marker for column '" + column + "' of "
                + marketYear + " in " + table + " of " + source);
          }
          estimateType = estimateType(marker);
        }
      } else if (!column.isEmpty() && !isReportMonth(column)) {
        return;
      }

      String commodity;
      String attribute;
      String unit;
      if (MEATS.equals(table)) {
        commodity = commodity(require(context, "commodity", table));
        attribute = attribute(require(context, "attribute", table));
        unit = "Disappearance Per Capita".equals(attribute)
            ? "Pounds per capita" : "Million pounds";
      } else if (EGGS.equals(table)) {
        commodity = "Eggs";
        attribute = attribute(require(context, "attribute", table));
        unit = "Disappearance Per Capita".equals(attribute) ? "Eggs per capita" : "Million dozen";
      } else if (PRODUCTION.equals(table)) {
        commodity = commodity(require(context, "commodity", table));
        attribute = "Production";
        unit = "Eggs".equals(commodity) ? "Million dozen"
            : "Milk".equals(commodity) ? "Billion pounds" : "Million pounds";
      } else {
        commodity = commodity(require(context, "commodity", table));
        attribute = "Price";
        unit = collapse(require(context, "unit_description", table));
        if (unit.isEmpty()) {
          throw new IOException("WASDE: price without a unit for " + commodity + " in " + source);
        }
      }

      Double value;
      Double low = null;
      Double high = null;
      Matcher range = RANGE.matcher(text);
      if (range.matches()) {
        low = Double.valueOf(range.group(1));
        high = Double.valueOf(range.group(2));
        // Decimal arithmetic: 16.95 and 17.05 average to 17.0, not 16.999999999999996.
        value = new BigDecimal(range.group(1)).add(new BigDecimal(range.group(2)))
            .divide(BigDecimal.valueOf(2)).doubleValue();
      } else {
        try {
          value = Double.valueOf(text);
        } catch (NumberFormatException e) {
          throw new IOException("WASDE: non-numeric value '" + text + "' for " + commodity + " "
              + attribute + " in " + table + " of " + source, e);
        }
      }

      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("year", reportMonth.getYear());
      row.put("report_month", reportMonth.toString());
      row.put("release_date", releaseDate.toString());
      row.put("report_table", table);
      row.put("commodity", commodity);
      row.put("attribute", attribute);
      row.put("market_year", marketYear);
      row.put("period_type", periodType);
      row.put("quarter", quarter);
      row.put("estimate_type", estimateType);
      row.put("value", value);
      row.put("value_low", low);
      row.put("value_high", high);
      row.put("unit", unit);
      String key = table + "|" + commodity + "|" + attribute + "|" + marketYear + "|" + periodType
          + "|" + quarter;
      Map<String, Object> previous = rows.put(key, row);
      if (previous != null && !previous.equals(row)) {
        throw new IOException("WASDE: two different values for " + key + " in " + source + ": "
            + previous.get("value") + " and " + value);
      }
    }

    private String require(Map<String, String> context, String name, String table)
        throws IOException {
      String value = context.get(name);
      if (value == null) {
        throw new IOException("WASDE: value without a " + name + " in " + table + " of " + source);
      }
      return value;
    }

    /** Whether a column heading such as Nov or Sept names this release's own month. */
    private boolean isReportMonth(String heading) throws IOException {
      for (Month month : Month.values()) {
        String full = month.getDisplayName(TextStyle.FULL, Locale.US);
        String letters = heading.replace(".", "");
        if (letters.length() >= 3 && full.regionMatches(true, 0, letters, 0, letters.length())) {
          return month == reportMonth.getMonth();
        }
      }
      throw new IOException("WASDE: unrecognised month column '" + heading + "' in " + source);
    }

    private String commodity(String label) throws IOException {
      return lookup(COMMODITIES, collapse(FOOTNOTE.matcher(label).replaceAll("")), "commodity");
    }

    /** The egg table indents its rows under a Supply or Use heading printed in the same label. */
    private String attribute(String label) throws IOException {
      String text = collapse(FOOTNOTE.matcher(label).replaceAll(""));
      if (text.startsWith("Supply ")) {
        text = text.substring("Supply ".length());
      } else if (text.startsWith("Use ")) {
        text = text.substring("Use ".length());
      }
      return lookup(ATTRIBUTES, text, "attribute");
    }

    private String lookup(Map<String, String> names, String label, String kind)
        throws IOException {
      String name = names.get(label.toLowerCase(Locale.ROOT));
      if (name == null) {
        throw new IOException("WASDE: unrecognised " + kind + " '" + label + "' in " + source);
      }
      return name;
    }
  }

  private static String estimateType(String marker) {
    if (marker == null) {
      return "actual";
    }
    return "Est.".equals(marker) ? "estimate" : "projection";
  }

  private static String collapse(String text) {
    return text.replaceAll("\\s+", " ").trim();
  }

  private static Element matrix(Element report, String tag, String source) throws IOException {
    for (Element child : children(report)) {
      if (tag.equals(child.getTagName())) {
        return child;
      }
    }
    throw new IOException("WASDE: no " + tag + " under "
        + report.getAttribute("sub_report_title") + " in " + source);
  }

  private static List<Element> children(Element parent) {
    List<Element> out = new ArrayList<Element>();
    for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
      if (n instanceof Element) {
        out.add((Element) n);
      }
    }
    return out;
  }

  private static Document read(InputStream xml, String source) throws IOException {
    try {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      return factory.newDocumentBuilder().parse(xml);
    } catch (ParserConfigurationException | SAXException e) {
      throw new IOException("WASDE: cannot parse " + source, e);
    }
  }
}
