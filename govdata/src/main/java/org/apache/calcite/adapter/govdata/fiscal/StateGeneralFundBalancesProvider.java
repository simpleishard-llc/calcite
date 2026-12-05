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
package org.apache.calcite.adapter.govdata.fiscal;

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;

import org.apache.pdfbox.io.MemoryUsageSetting;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DataProvider for {@code state_general_fund_balances}: the state-by-state general fund tables
 * of NASBO's Fiscal Survey of States.
 *
 * <p>The survey is published each spring and fall. The archive page lists every edition by
 * "YYYY Spring" / "YYYY Fall", so one {@code year} partition is the editions of one calendar
 * year and a new edition needs no configuration. Each edition carries three tables, for the
 * prior fiscal year (actual), the current one (estimated or preliminary actual) and the next
 * (recommended, appropriated or enacted), each with eight amounts per state in millions of
 * dollars. All three tables must parse with all 50 states, or the edition fails. Some editions
 * leave a cell empty; such a row's amounts are placed in the columns whose right edges they
 * line up with, taken from the table's complete rows.
 */
public class StateGeneralFundBalancesProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(StateGeneralFundBalancesProvider.class);

  private static final String TABLE = "state_general_fund_balances";
  private static final int VALUES_PER_ROW = 8;
  private static final int SECTION_MAX_LINES = 140;
  /** Share of fully reported rows whose columns must add up, which catches shifted columns. */
  private static final double MIN_RECONCILED_SHARE = 0.9;
  private static final double RECONCILE_TOLERANCE_MILLIONS = 3;
  /** Biennial states can repeat an amount a year, but never this share of all states. */
  private static final double MAX_REPEATED_SHARE = 0.8;

  private static final Pattern EDITION = Pattern.compile("(\\d{4})\\s+(Spring|Fall)");
  private static final Pattern TABLE_HEADING =
      Pattern.compile("^\\s*(TABLE|Table)\\s*(A\\s*-\\s*)?\\d+");
  private static final Pattern TITLE = Pattern.compile("Fiscal\\s+(\\d{4})\\s+(?:State\\s+)?"
      + "General\\s+Fund,\\s+(Actual|Preliminary\\s+Actual|Estimated|Recommended|Appropriated"
      + "|Enacted)\\**\\s*\\(Millions\\)");
  /** The footnote that says which asterisk marks an ending balance holding the rainy day fund. */
  private static final Pattern INCLUDES_LEGEND = Pattern.compile(
      "(\\*+)\\s*In these states,? (?:the )?ending balance includes", Pattern.CASE_INSENSITIVE);
  private static final Pattern VALUE =
      Pattern.compile("-?(\\d{1,3}(,\\d{3})+|\\d+)|N/?A|-{2,}");
  private static final Pattern TOKEN = Pattern.compile("-\\s*(?=\\d)\\S+|\\S+");
  /** How far, in PDF points, an amount's right edge may sit from its column's. */
  private static final float COLUMN_TOLERANCE = 6f;
  /** A row with fewer amounts than this is not read as a table row with empty cells. */
  private static final int MIN_VALUES_WITH_EMPTY_CELLS = 6;
  private static final Pattern MARKERS = Pattern.compile("^[\\s*]*");

  private static final String[][] STATES = {
      {"Alabama", "AL", "01"}, {"Alaska", "AK", "02"}, {"Arizona", "AZ", "04"},
      {"Arkansas", "AR", "05"}, {"California", "CA", "06"}, {"Colorado", "CO", "08"},
      {"Connecticut", "CT", "09"}, {"Delaware", "DE", "10"}, {"Florida", "FL", "12"},
      {"Georgia", "GA", "13"}, {"Hawaii", "HI", "15"}, {"Idaho", "ID", "16"},
      {"Illinois", "IL", "17"}, {"Indiana", "IN", "18"}, {"Iowa", "IA", "19"},
      {"Kansas", "KS", "20"}, {"Kentucky", "KY", "21"}, {"Louisiana", "LA", "22"},
      {"Maine", "ME", "23"}, {"Maryland", "MD", "24"}, {"Massachusetts", "MA", "25"},
      {"Michigan", "MI", "26"}, {"Minnesota", "MN", "27"}, {"Mississippi", "MS", "28"},
      {"Missouri", "MO", "29"}, {"Montana", "MT", "30"}, {"Nebraska", "NE", "31"},
      {"Nevada", "NV", "32"}, {"New Hampshire", "NH", "33"}, {"New Jersey", "NJ", "34"},
      {"New Mexico", "NM", "35"}, {"New York", "NY", "36"}, {"North Carolina", "NC", "37"},
      {"North Dakota", "ND", "38"}, {"Ohio", "OH", "39"}, {"Oklahoma", "OK", "40"},
      {"Oregon", "OR", "41"}, {"Pennsylvania", "PA", "42"}, {"Rhode Island", "RI", "44"},
      {"South Carolina", "SC", "45"}, {"South Dakota", "SD", "46"}, {"Tennessee", "TN", "47"},
      {"Texas", "TX", "48"}, {"Utah", "UT", "49"}, {"Vermont", "VT", "50"},
      {"Virginia", "VA", "51"}, {"Washington", "WA", "53"}, {"West Virginia", "WV", "54"},
      {"Wisconsin", "WI", "55"}, {"Wyoming", "WY", "56"}};

  /** Spellings NASBO has printed for a state besides its name. */
  private static final Map<String, String> MISSPELLINGS = new HashMap<String, String>();

  static {
    MISSPELLINGS.put("New Mexico", "New Mexco");
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    int year = Integer.parseInt(variables.get("year"));
    String indexUrl = config.getSource().getUrl();
    Map<String, String> editions = editions(readPage(indexUrl), indexUrl, year);
    if (editions.isEmpty()) {
      throw new IOException(TABLE + ": " + indexUrl + " lists no " + year + " survey edition");
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (Map.Entry<String, String> edition : editions.entrySet()) {
      List<Line> lines = pdfLines(edition.getValue());
      List<Map<String, Object>> parsed =
          parse(lines, year, edition.getKey(), edition.getValue());
      LOGGER.info("{}: {} {} edition gave {} rows from {}", TABLE, Integer.valueOf(year),
          edition.getKey(), Integer.valueOf(parsed.size()), edition.getValue());
      rows.addAll(parsed);
    }
    return rows.iterator();
  }

  /** The editions of one calendar year the archive page links, season (SPRING/FALL) to PDF. */
  static Map<String, String> editions(String html, String baseUrl, int year) {
    Document doc = Jsoup.parse(html, baseUrl);
    Map<String, String> found = new LinkedHashMap<String, String>();
    for (Element a : doc.select("a[href]")) {
      Matcher m = EDITION.matcher(a.text().replace(' ', ' ').trim());
      if (!m.matches() || Integer.parseInt(m.group(1)) != year) {
        continue;
      }
      String href = a.attr("href").trim();
      if (href.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
        found.put(m.group(2).toUpperCase(Locale.ROOT), href.replace(" ", "%20"));
      }
    }
    return found;
  }

  /** Parses the three state general fund tables of one edition. */
  static List<Map<String, Object>> parse(List<Line> lines, int surveyYear, String season,
      String url) throws IOException {
    String edition = surveyYear + " " + season;
    Map<Integer, List<Map<String, Object>>> tables =
        new LinkedHashMap<Integer, List<Map<String, Object>>>();
    for (int i = 0; i < lines.size(); i++) {
      // A table of contents repeats the title behind dot leaders.
      if (!TABLE_HEADING.matcher(lines.get(i).text).find() || lines.get(i).text.contains("..")) {
        continue;
      }
      Matcher title = TITLE.matcher(join(lines, i, i + 4));
      if (!title.find()) {
        continue;
      }
      int fiscalYear = Integer.parseInt(title.group(1));
      // A biennial state table for a later year carries the same title wording.
      if (Math.abs(fiscalYear - surveyYear) > 1 || tables.containsKey(fiscalYear)) {
        continue;
      }
      String label = title.group(2).replaceAll("\\s+", " ");
      tables.put(fiscalYear,
          parseTable(lines, i, surveyYear, season, fiscalYear, label, url));
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (int fy = surveyYear - 1; fy <= surveyYear + 1; fy++) {
      List<Map<String, Object>> table = tables.get(fy);
      if (table == null) {
        throw new IOException(TABLE + ": " + edition + " has no fiscal " + fy
            + " general fund table (" + url + ")");
      }
      if (fy > surveyYear - 1 && sameAmounts(tables.get(fy - 1), table)) {
        throw new IOException(TABLE + ": " + edition + " fiscal " + fy
            + " table repeats fiscal " + (fy - 1) + " for nearly every state (" + url + ")");
      }
      rows.addAll(table);
    }
    return rows;
  }

  /** True when two tables print the same revenues and expenditures for most states. */
  private static boolean sameAmounts(List<Map<String, Object>> first,
      List<Map<String, Object>> second) {
    int same = 0;
    for (int i = 0; i < first.size(); i++) {
      if (Objects.equals(first.get(i).get("revenues_millions"),
          second.get(i).get("revenues_millions"))
          && Objects.equals(first.get(i).get("expenditures_millions"),
              second.get(i).get("expenditures_millions"))) {
        same++;
      }
    }
    return same > first.size() * MAX_REPEATED_SHARE;
  }

  private static List<Map<String, Object>> parseTable(List<Line> lines, int start,
      int surveyYear, String season, int fiscalYear, String label, String url)
      throws IOException {
    String where = surveyYear + " " + season + " fiscal " + fiscalYear;
    int end = Math.min(lines.size(), start + SECTION_MAX_LINES);
    for (int i = start + 1; i < end; i++) {
      Matcher next = TITLE.matcher(join(lines, i, i + 4));
      if (TABLE_HEADING.matcher(lines.get(i).text).find() && next.find()
          && Integer.parseInt(next.group(1)) != fiscalYear) {
        end = i;
        break;
      }
    }
    Matcher legend = INCLUDES_LEGEND.matcher(join(lines, start, end).replaceAll("\\s+", " "));
    if (!legend.find()) {
      throw new IOException(TABLE + ": " + where
          + " table has no footnote saying which states include the rainy day fund");
    }
    String includesMarker = legend.group(1);

    List<List<Float>> edges = new ArrayList<List<Float>>();
    for (int c = 0; c < VALUES_PER_ROW; c++) {
      edges.add(new ArrayList<Float>());
    }
    Map<String, StateLine> complete = new HashMap<String, StateLine>();
    for (String[] state : STATES) {
      for (int i = start; i < end && !complete.containsKey(state[0]); i++) {
        StateLine found = StateLine.find(lines.get(i), state[0]);
        if (found != null) {
          complete.put(state[0], found);
          for (int c = 0; c < VALUES_PER_ROW; c++) {
            edges.get(c).add(found.rightEdges[c]);
          }
        }
      }
    }
    if (complete.isEmpty()) {
      throw new IOException(TABLE + ": " + where + " table has no complete state row");
    }
    float[] columns = new float[VALUES_PER_ROW];
    for (int c = 0; c < VALUES_PER_ROW; c++) {
      Collections.sort(edges.get(c));
      columns[c] = edges.get(c).get(edges.get(c).size() / 2);
    }

    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    int checked = 0;
    int reconciled = 0;
    for (String[] state : STATES) {
      StateLine found = complete.get(state[0]);
      for (int i = start; i < end && found == null; i++) {
        found = StateLine.findWithEmptyCells(lines.get(i), state[0], columns);
      }
      if (found == null) {
        throw new IOException(TABLE + ": " + where + " table has no row for " + state[0]);
      }
      Double[] v = found.values;
      if (v[0] != null && v[1] != null && v[2] != null && v[3] != null && v[4] != null
          && v[5] != null && v[6] != null) {
        checked++;
        if (Math.abs(v[0] + v[1] + v[2] - v[3]) <= RECONCILE_TOLERANCE_MILLIONS
            && Math.abs(v[3] - v[4] - v[5] - v[6]) <= RECONCILE_TOLERANCE_MILLIONS) {
          reconciled++;
        }
      }
      boolean includes = found.markers.contains(includesMarker);
      rows.add(row(surveyYear, season, fiscalYear, label, state, v, includes, url));
    }
    if (checked == 0 || reconciled < MIN_RECONCILED_SHARE * checked) {
      throw new IOException(TABLE + ": " + where + " columns add up for only " + reconciled
          + " of " + checked + " states; the table layout is not the one expected");
    }
    return rows;
  }

  private static Map<String, Object> row(int surveyYear, String season, int fiscalYear,
      String label, String[] state, Double[] v, boolean includes, String url) {
    Double expenditures = v[4];
    Double ending = v[6];
    Double rainyDay = v[7];
    Double total = null;
    if (ending != null) {
      if (includes) {
        total = ending;
      } else if (rainyDay != null) {
        total = ending + rainyDay;
      }
    }
    Map<String, Object> out = new LinkedHashMap<String, Object>();
    out.put("year", surveyYear);
    out.put("survey_season", season);
    out.put("fiscal_year", fiscalYear);
    out.put("data_stage", label.toUpperCase(Locale.ROOT).replace(' ', '_'));
    out.put("state_fips", state[2]);
    out.put("state_abbr", state[1]);
    out.put("beginning_balance_millions", v[0]);
    out.put("revenues_millions", v[1]);
    out.put("revenue_adjustments_millions", v[2]);
    out.put("total_resources_millions", v[3]);
    out.put("expenditures_millions", expenditures);
    out.put("expenditure_adjustments_millions", v[5]);
    out.put("ending_balance_millions", ending);
    out.put("rainy_day_fund_balance_millions", rainyDay);
    out.put("ending_balance_includes_rainy_day_fund", includes);
    out.put("total_balance_millions", total);
    out.put("ending_balance_pct_of_expenditures", percent(ending, expenditures));
    out.put("rainy_day_fund_pct_of_expenditures", percent(rainyDay, expenditures));
    out.put("total_balance_pct_of_expenditures", percent(total, expenditures));
    out.put("source_url", url);
    return out;
  }

  private static Double percent(Double part, Double whole) {
    if (part == null || whole == null || whole == 0) {
      return null;
    }
    return Math.round(part / whole * 10000d) / 100d;
  }

  /** One line of the PDF's text, with the right edge of each character in PDF points. */
  static final class Line {
    final String text;
    final float[] rightEdges;

    Line(String text, float[] rightEdges) {
      this.text = text;
      this.rightEdges = rightEdges;
    }
  }

  /** A table line holding one state's asterisks and amounts. */
  static final class StateLine {
    final List<String> markers;
    final Double[] values;
    final Float[] rightEdges;

    private StateLine(List<String> markers, Double[] values, Float[] rightEdges) {
      this.markers = markers;
      this.values = values;
      this.rightEdges = rightEdges;
    }

    /**
     * The state's row on this line when all eight amounts are printed, else null. Chart text set
     * beside a table can precede the name, and a second table can follow the eight amounts.
     */
    static StateLine find(Line line, String state) {
      return search(line, state, null);
    }

    /**
     * The state's row on this line when some cells are empty: each amount goes to the column
     * whose right edge it lines up with, and a column with none stays null.
     */
    static StateLine findWithEmptyCells(Line line, String state, float[] columns) {
      return search(line, state, columns);
    }

    private static StateLine search(Line line, String state, float[] columns) {
      String misspelled = MISSPELLINGS.get(state);
      for (String name : misspelled == null ? new String[] {state}
          : new String[] {state, misspelled}) {
        for (int at = line.text.indexOf(name); at >= 0; at = line.text.indexOf(name, at + 1)) {
          if ("Virginia".equals(name) && line.text.substring(0, at).trim().endsWith("West")) {
            continue;
          }
          StateLine parsed = parseAfter(line, at + name.length(), columns);
          if (parsed != null) {
            return parsed;
          }
        }
      }
      return null;
    }

    private static StateLine parseAfter(Line line, int from, float[] columns) {
      Matcher m = MARKERS.matcher(line.text.substring(from));
      m.find();
      List<String> markers = new ArrayList<String>(Arrays.asList(m.group().trim().split("\\s+")));
      // Same-length replacements, so a token's offset still indexes its character edges.
      Matcher token = TOKEN.matcher(line.text.replace('\u2013', '-').replace('$', ' '));
      token.region(from + m.end(), line.text.length());
      Double[] values = new Double[VALUES_PER_ROW];
      Float[] edges = new Float[VALUES_PER_ROW];
      int read = 0;
      int column = 0;
      while (column < VALUES_PER_ROW && token.find()) {
        String text = token.group().replaceAll("\\s", "");
        if (columns != null && ".".equals(text)) {
          continue;
        }
        if (!VALUE.matcher(text).matches()) {
          break;
        }
        float edge = line.rightEdges[token.end() - 1];
        if (columns != null) {
          while (column < VALUES_PER_ROW
              && Math.abs(columns[column] - edge) > COLUMN_TOLERANCE) {
            column++;
          }
          if (column == VALUES_PER_ROW) {
            break;
          }
        }
        boolean missing = text.startsWith("N") || text.startsWith("--");
        values[column] = missing ? null : Double.valueOf(text.replace(",", ""));
        edges[column] = edge;
        column++;
        read++;
      }
      int needed = columns == null ? VALUES_PER_ROW : MIN_VALUES_WITH_EMPTY_CELLS;
      return read < needed ? null : new StateLine(markers, values, edges);
    }
  }

  private static String join(List<Line> lines, int from, int to) {
    StringBuilder b = new StringBuilder();
    for (int i = from; i < Math.min(to, lines.size()); i++) {
      b.append(lines.get(i).text.trim()).append(' ');
    }
    return b.toString();
  }

  private static String readPage(String url) throws IOException {
    HttpURLConnection conn = FiscalHttp.openGetWithRetry(url);
    try (InputStream in = conn.getInputStream()) {
      return new String(FiscalHttp.readBytes(in), StandardCharsets.UTF_8);
    }
  }

  private static List<Line> pdfLines(String url) throws IOException {
    File pdf = File.createTempFile("nasbo-", ".pdf");
    try {
      HttpURLConnection conn = FiscalHttp.openGetWithRetry(url);
      try (InputStream in = conn.getInputStream()) {
        Files.copy(in, pdf.toPath(), StandardCopyOption.REPLACE_EXISTING);
      }
      return textLines(pdf);
    } finally {
      Files.delete(pdf.toPath());
    }
  }

  /** The PDF's text in reading order, one entry per line. */
  static List<Line> textLines(File pdf) throws IOException {
    try (PDDocument document = PDDocument.load(pdf, MemoryUsageSetting.setupTempFileOnly())) {
      LineCollector collector = new LineCollector();
      collector.setSortByPosition(true);
      collector.getText(document);
      collector.endLine();
      return collector.lines;
    }
  }

  /** A text stripper that keeps, beside each line, where each of its characters ends. */
  private static final class LineCollector extends PDFTextStripper {
    final List<Line> lines = new ArrayList<Line>();
    private final StringBuilder text = new StringBuilder();
    private final List<Float> edges = new ArrayList<Float>();

    LineCollector() throws IOException {
      super();
    }

    /**
     * Drops text set off the sides of the page. A spread exported page by page keeps its
     * neighbour's table there, unseen, which would otherwise be read in place of this one.
     */
    @Override protected void processTextPosition(TextPosition position) {
      float left = position.getXDirAdj();
      if (left + position.getWidthDirAdj() <= 0) {
        return;
      }
      if (position.getDir() == 0 && getCurrentPage().getRotation() == 0
          && left >= getCurrentPage().getCropBox().getWidth()) {
        return;
      }
      super.processTextPosition(position);
    }

    @Override protected void writeString(String word, List<TextPosition> positions) {
      int at = 0;
      for (TextPosition position : positions) {
        float edge = position.getXDirAdj() + position.getWidthDirAdj();
        for (int c = 0; c < position.getUnicode().length() && at < word.length(); c++, at++) {
          text.append(word.charAt(at));
          edges.add(edge);
        }
      }
      for (; at < word.length(); at++) {
        text.append(word.charAt(at));
        edges.add(edges.isEmpty() ? 0f : edges.get(edges.size() - 1));
      }
    }

    @Override protected void writeWordSeparator() {
      text.append(' ');
      edges.add(edges.isEmpty() ? 0f : edges.get(edges.size() - 1));
    }

    @Override protected void writeLineSeparator() {
      endLine();
    }

    @Override protected void writePageEnd() {
      endLine();
    }

    void endLine() {
      if (text.length() == 0) {
        return;
      }
      float[] right = new float[edges.size()];
      for (int i = 0; i < right.length; i++) {
        right[i] = edges.get(i);
      }
      lines.add(new Line(text.toString(), right));
      text.setLength(0);
      edges.clear();
    }
  }
}
