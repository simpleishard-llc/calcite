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

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses Tables 1, 3, 4, 5 and 6 of one "Outlook for U.S. Agricultural Trade" (AES) report from
 * the text of its PDF.
 *
 * <p>The column layout of a table is read from its own header lines, never assumed:
 * <ul>
 *   <li>an optional year-to-date block ("October-March"): two columns, one per fiscal year;</li>
 *   <li>the full-year columns: every bare year in the header (Table 1: every year of the
 *       {@code Item} line but the forecast ones);</li>
 *   <li>Tables 4 and 6 of the regional kind carry one "share of total" column when the header says
 *       {@code total};</li>
 *   <li>the forecast columns: one per month name in the header, 2 or 3. The first forecast fiscal
 *       year is the year after the last full year; with 3 columns the third is the year after
 *       that.</li>
 * </ul>
 * The number of values on every data row must equal the number of columns the header implies, and
 * a table with a header but no rows, a row with a different count, or an unreadable value fails
 * the parse; nothing is skipped.
 */
final class ErsAgTradeOutlookParser {

  /** Tables the parser reads, by table number. */
  static final int[] TABLES = {1, 3, 4, 5, 6};

  private static final Pattern TITLE = Pattern.compile("^\\s*Table\\s+(\\d+)\\s*[–−—-]+(.*)$");
  private static final Pattern SECTION_END = Pattern.compile(
      "^\\s*(?:Note|Source|Sources)\\s*:|^\\s*\\d+/\\s");
  private static final Pattern HEADER_END = Pattern.compile("^\\s*(?:VALUE|VOLUME|Exports)\\b"
      + "|^\\s*[-−–—]");
  private static final Pattern YTD = Pattern.compile("October\\s*[−–-]\\s*([A-Za-z]+)");
  private static final Pattern YEAR = Pattern.compile("(?<![\\d.])(?:FY\\s?)?((?:19|20)\\d\\d)(?![\\d.])");
  private static final Pattern MONTH = Pattern.compile(
      "\\b(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*\\.?(?=\\s|$)");
  private static final Pattern FOOTNOTE = Pattern.compile("\\s+\\d+/(?=\\s|$)");
  private static final Pattern VALUE_TOKEN = Pattern.compile("-?\\d[\\d,]*(?:\\.\\d+)?|NA|[-−–—]");
  private static final Pattern PAGE_NUMBER = Pattern.compile("^\\s*\\d+\\s*$");
  private static final Pattern PAGE_FOOTER = Pattern.compile(
      "^\\s*(?:Outlook for U\\.S\\. Agricultural Trade|USDA, Economic Research Service"
      + "|Economic Research Service)");

  private static final String[] MONTH_NAMES = {"January", "February", "March", "April", "May",
      "June", "July", "August", "September", "October", "November", "December"};

  private ErsAgTradeOutlookParser() {
  }

  /** One value column of a table. */
  private static final class Column {
    final String measure;
    final String period;
    final int fiscalYear;
    final boolean forecast;
    final String forecastMonth;

    Column(String measure, String period, int fiscalYear, boolean forecast, String forecastMonth) {
      this.measure = measure;
      this.period = period;
      this.fiscalYear = fiscalYear;
      this.forecast = forecast;
      this.forecastMonth = forecastMonth;
    }
  }

  /**
   * Parses every expected table of the report.
   *
   * @param text PDF text, one line per text row
   * @param releaseDate ISO release date
   * @param reportNumber report number, e.g. {@code AES-138}
   * @return the rows; every table in {@link #TABLES} contributes at least one
   */
  static List<Map<String, Object>> parse(String text, String releaseDate, String reportNumber)
      throws IOException {
    String[] lines = text.split("\\r?\\n");
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    for (int table : TABLES) {
      int before = out.size();
      parseTable(lines, table, releaseDate, reportNumber, out);
      if (out.size() == before) {
        throw new IOException("ERS AES: " + reportNumber + " yielded no rows for Table " + table);
      }
    }
    return out;
  }

  private static void parseTable(String[] lines, int table, String releaseDate,
      String reportNumber, List<Map<String, Object>> out) throws IOException {
    int start = -1;
    for (int i = 0; i < lines.length; i++) {
      Matcher m = TITLE.matcher(lines[i]);
      if (m.matches() && Integer.parseInt(m.group(1)) == table) {
        start = i;
        break;
      }
    }
    if (start < 0) {
      throw new IOException("ERS AES: " + reportNumber + " has no Table " + table);
    }
    int bodyStart = start + 1;
    List<String> header = new ArrayList<String>();
    while (bodyStart < lines.length && !HEADER_END.matcher(lines[bodyStart]).find()
        && unitOf(lines[bodyStart].trim()) == null) {
      header.add(lines[bodyStart]);
      bodyStart++;
      if (header.size() > 8) {
        throw new IOException("ERS AES: " + reportNumber + " Table " + table
            + " header does not end: " + header);
      }
    }
    List<Column> valueColumns = columns(table, header, reportNumber, "value");
    String flowDefault = table == 3 || table == 4 ? "export" : table == 5 || table == 6 ? "import"
        : null;

    String measure = "value";
    String valueUnit = null;
    String volumeUnit = null;
    int order = 0;
    // Units may sit in the header (Table 1) or between sections.
    for (String h : header) {
      String u = unitOf(h);
      if (u != null) {
        if (u.endsWith("tons")) {
          volumeUnit = u;
        } else {
          valueUnit = u;
        }
      }
    }
    int nColumns = valueColumns.size();
    List<Column> volumeColumns = null;
    for (int i = bodyStart; i < lines.length; i++) {
      String line = lines[i];
      if (i > bodyStart && TITLE.matcher(line).matches()) {
        break;
      }
      if (SECTION_END.matcher(line).find()) {
        break;
      }
      String trimmed = line.trim();
      if (trimmed.isEmpty() || PAGE_NUMBER.matcher(line).matches()
          || PAGE_FOOTER.matcher(line).find()) {
        continue;
      }
      if (trimmed.startsWith("VALUE")) {
        measure = "value";
        String u = unitOf(trimmed);
        if (u != null) {
          valueUnit = u;
        }
        continue;
      }
      if (trimmed.startsWith("VOLUME")) {
        measure = "volume";
        String u = unitOf(trimmed);
        if (u != null) {
          volumeUnit = u;
        }
        continue;
      }
      String u = unitOf(trimmed);
      if (u != null) {
        if (u.endsWith("tons")) {
          volumeUnit = u;
        } else {
          valueUnit = u;
        }
        continue;
      }
      String[] tokens = trimmed.split("\\s+");
      int firstValue = tokens.length;
      while (firstValue > 0 && VALUE_TOKEN.matcher(tokens[firstValue - 1]).matches()) {
        firstValue--;
      }
      int count = tokens.length - firstValue;
      if (count == 0) {
        // a label line with no numbers: a section heading such as "Forecast" is not data,
        // but a stray one that could be a wrapped label is refused below by the next row
        continue;
      }
      String label = FOOTNOTE.matcher(join(tokens, 0, firstValue)).replaceAll("").trim();
      if (label.isEmpty()) {
        throw new IOException("ERS AES: " + reportNumber + " Table " + table
            + " numbers without a label: " + trimmed);
      }
      if (count != nColumns) {
        throw new IOException("ERS AES: " + reportNumber + " Table " + table + " row '" + label
            + "' has " + count + " values, header implies " + nColumns + ": " + trimmed);
      }
      List<Column> cols = valueColumns;
      if ("volume".equals(measure)) {
        if (volumeColumns == null) {
          volumeColumns = relabel(valueColumns, "volume");
        }
        cols = volumeColumns;
      }
      String unit = "volume".equals(measure) ? volumeUnit : valueUnit;
      order++;
      for (int c = 0; c < nColumns; c++) {
        Column col = cols.get(c);
        String raw = tokens[firstValue + c];
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("release_date", releaseDate);
        row.put("report_number", reportNumber);
        row.put("table_no", Integer.valueOf(table));
        row.put("line_order", Integer.valueOf(order));
        row.put("line_item", label);
        row.put("flow", flowDefault != null ? flowDefault : flowOfTable1(label));
        row.put("measure", col.measure);
        String rowUnit = "share_pct".equals(col.measure) ? "percent" : unit;
        if (rowUnit == null) {
          throw new IOException("ERS AES: " + reportNumber + " Table " + table
              + " has no unit line before row '" + label + "'");
        }
        row.put("unit", rowUnit);
        row.put("column_order", Integer.valueOf(c + 1));
        row.put("period", col.period);
        row.put("fiscal_year", Integer.valueOf(col.fiscalYear));
        row.put("is_forecast", Boolean.valueOf(col.forecast));
        row.put("forecast_month", col.forecastMonth);
        boolean missing = "NA".equals(raw) || raw.length() == 1 && !Character.isDigit(raw.charAt(0));
        row.put("value", missing ? null : Double.valueOf(raw.replace(",", "")));
        out.add(row);
      }
    }
  }

  private static List<Column> relabel(List<Column> columns, String measure) {
    List<Column> out = new ArrayList<Column>();
    for (Column c : columns) {
      out.add("share_pct".equals(c.measure) ? c
          : new Column(measure, c.period, c.fiscalYear, c.forecast, c.forecastMonth));
    }
    return out;
  }

  private static String flowOfTable1(String label) throws IOException {
    String l = label.toLowerCase(Locale.ROOT);
    if (l.startsWith("export")) {
      return "export";
    }
    if (l.startsWith("import")) {
      return "import";
    }
    if (l.startsWith("balance")) {
      return "balance";
    }
    throw new IOException("ERS AES: unexpected Table 1 item '" + label + "'");
  }

  /** The unit named by a unit line, or null when the line is not one. */
  private static String unitOf(String line) {
    String l = line.toLowerCase(Locale.ROOT);
    if (!l.matches("^[\\s\\p{Punct}−–—]*(value|volume)?[\\s\\p{Punct}−–—]*"
        + "(billion|million|thousand|percent|1,000)\\b.*")) {
      return null;
    }
    if (l.contains("metric tons")) {
      return l.contains("million") ? "million_metric_tons" : "1000_metric_tons";
    }
    if (l.contains("dollars") || l.contains("$")) {
      if (l.contains("billion")) {
        return "billion_usd";
      }
      if (l.contains("million")) {
        return "million_usd";
      }
    }
    return null;
  }

  private static List<Column> columns(int table, List<String> header, String reportNumber,
      String measure) throws IOException {
    String all = String.join(" ", header);
    String last = header.get(header.size() - 1);
    List<String> months = new ArrayList<String>();
    String cleaned = FOOTNOTE.matcher(last).replaceAll("");
    Matcher mm = MONTH.matcher(cleaned);
    while (mm.find()) {
      months.add(monthName(mm.group(1)));
    }
    if (months.size() < 1 || months.size() > 3) {
      throw new IOException("ERS AES: " + reportNumber + " Table " + table
          + " forecast months not found in header: " + header);
    }

    List<Integer> years = new ArrayList<Integer>();
    String yearLine = null;
    if (table == 1) {
      for (String h : header) {
        if (h.trim().startsWith("Item")) {
          yearLine = h;
        }
      }
      if (yearLine == null) {
        throw new IOException("ERS AES: " + reportNumber + " Table 1 header has no Item line: "
            + header);
      }
    } else {
      yearLine = last;
    }
    // Month text such as "Aug." never contains four digits, so years are the 4-digit tokens.
    Matcher ym = YEAR.matcher(FOOTNOTE.matcher(yearLine).replaceAll(""));
    while (ym.find()) {
      years.add(Integer.valueOf(ym.group(1)));
    }
    boolean ytd = YTD.matcher(all).find();
    String period = "fiscal_year";
    List<Column> cols = new ArrayList<Column>();
    int forecastFirst;
    if (table == 1) {
      int forecastYears = months.size() == 3 ? 2 : 1;
      if (years.size() <= forecastYears) {
        throw new IOException("ERS AES: " + reportNumber + " Table 1 header years: " + header);
      }
      int actual = years.size() - forecastYears;
      for (int i = 0; i < actual; i++) {
        cols.add(new Column("value", period, years.get(i), false, null));
      }
      forecastFirst = years.get(actual);
    } else {
      int idx = 0;
      if (ytd) {
        Matcher y = YTD.matcher(all);
        y.find();
        String ytdPeriod = "october_" + y.group(1).toLowerCase(Locale.ROOT);
        if (years.size() < 3) {
          throw new IOException("ERS AES: " + reportNumber + " Table " + table
              + " year-to-date header years: " + header);
        }
        cols.add(new Column("value", ytdPeriod, years.get(0), false, null));
        cols.add(new Column("value", ytdPeriod, years.get(1), false, null));
        idx = 2;
      }
      int lastFull = -1;
      for (; idx < years.size(); idx++) {
        cols.add(new Column("value", period, years.get(idx), false, null));
        lastFull = years.get(idx);
      }
      if (lastFull < 0) {
        throw new IOException("ERS AES: " + reportNumber + " Table " + table
            + " has no full-year columns: " + header);
      }
      if ((table == 4) && last.contains("total")) {
        cols.add(new Column("share_pct", period, lastFull, false, null));
      }
      forecastFirst = lastFull + 1;
    }
    for (int i = 0; i < months.size(); i++) {
      int fy = i < 2 ? forecastFirst : forecastFirst + 1;
      cols.add(new Column("value", period, fy, true, months.get(i)));
    }
    return cols;
  }

  private static String monthName(String abbreviation) {
    String a = abbreviation.substring(0, 3).toLowerCase(Locale.ROOT);
    for (String name : MONTH_NAMES) {
      if (name.substring(0, 3).toLowerCase(Locale.ROOT).equals(a)) {
        return name;
      }
    }
    throw new IllegalStateException("not a month: " + abbreviation);
  }

  private static String join(String[] tokens, int from, int to) {
    StringBuilder sb = new StringBuilder();
    for (int i = from; i < to; i++) {
      if (sb.length() > 0) {
        sb.append(' ');
      }
      sb.append(tokens[i]);
    }
    return sb.toString();
  }
}
