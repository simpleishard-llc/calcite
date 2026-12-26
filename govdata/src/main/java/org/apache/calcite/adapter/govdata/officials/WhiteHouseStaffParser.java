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
package org.apache.calcite.adapter.govdata.officials;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses one "Annual Report to Congress on White House Office Personnel" PDF (3 U.S.C. 105) into
 * one row per listed person. The parse is strict: a line that is neither a page header, a row, a
 * wrapped position title nor a printed total fails the parse, and a printed total that differs
 * from the number of rows parsed fails it too.
 */
final class WhiteHouseStaffParser {

  /** A report: the year of its "As of" date and the PDF's location. */
  static final class Report {
    final int year;
    final String url;

    Report(int year, String url) {
      this.year = year;
      this.url = url;
    }
  }

  /**
   * The reports, newest last. The URLs follow no pattern, so each July's report is added here
   * (the current one is linked from https://www.whitehouse.gov/disclosures/).
   */
  static final Report[] REPORTS = {
      new Report(2017, "https://trumpwhitehouse.archives.gov/sites/whitehouse.gov/files/docs/"
          + "disclosures/07012017-report-final.pdf"),
      new Report(2018, "https://trumpwhitehouse.archives.gov/wp-content/uploads/2018/06/"
          + "07012018-report-final.pdf"),
      new Report(2019, "https://trumpwhitehouse.archives.gov/wp-content/uploads/2019/06/"
          + "July-1-2019-Report-FINAL.pdf"),
      new Report(2020, "https://trumpwhitehouse.archives.gov/wp-content/uploads/2020/06/"
          + "July-1-2020-Report-FINAL.pdf"),
      new Report(2021, "https://bidenwhitehouse.archives.gov/wp-content/uploads/2021/07/"
          + "July-1-2021-Report-Final.pdf"),
      new Report(2022, "https://bidenwhitehouse.archives.gov/wp-content/uploads/2022/07/"
          + "July-1-2022-Report-Final.pdf"),
      new Report(2023, "https://bidenwhitehouse.archives.gov/wp-content/uploads/2023/06/"
          + "July-1-2023-Report-Final-Version.pdf"),
      new Report(2024, "https://bidenwhitehouse.archives.gov/wp-content/uploads/2024/07/"
          + "2024-July-1-Report-to-Congress.pdf"),
      new Report(2025, "https://www.whitehouse.gov/wp-content/uploads/2025/07/"
          + "2025-Annual-Report-to-Congress-on-White-House-Staff.pdf"),
      new Report(2026, "https://www.whitehouse.gov/wp-content/uploads/2026/07/"
          + "2026-Annual-Report-to-Congress-on-White-House-Staff.pdf"),
  };

  /** Page furniture; matched against the whitespace-normalised line. */
  private static final Pattern FURNITURE = Pattern.compile(
      "NAME STATUS SALARY PAY BASIS ?POSITION TITLE"
          + "|For Official Use Only"
          + "|EXECUTIVE OFFICE OF THE PRESIDENT"
          + "|ANNUAL REPORT TO CONGRESS ON WHITE HOUSE OFFICE PERSONNEL"
          + "|W ?HITE HOUSE OFFICE|HITE HOUSE OFFICE"
          + "|As of( Date)?:? .*\\d{4}"
          + "|(Page )?\\d+ of \\d+");

  /** A printed total: "Total Count: 377", "TOTAL: 418", or the bare number printed in 2021. */
  private static final Pattern TOTAL =
      Pattern.compile("(?:Total Count:|TOTAL:)\\s*(\\d+)|(\\d+)", Pattern.CASE_INSENSITIVE);

  /**
   * Name, status, then either "$salary Per Annum" or, for 2020 detailees whose pay is not
   * shown, "* ---------------", then the position title.
   */
  private static final Pattern ROW = Pattern.compile(
      "(.+?) ?(Employee|Detailee) ?(?:(\\$ ?[\\d, ]*\\d(?:\\.\\d\\d)?) Per Annum|\\* ?-+) ?(.*)",
      Pattern.CASE_INSENSITIVE);

  /** A wrapped second line of a position title. */
  private static final Pattern TITLE_CONTINUATION = Pattern.compile("[A-Z][A-Z0-9 ,&'/().\\-]*");

  /**
   * The footnote 2020 prints after its total: pay of detailees at security/sensitive agencies is
   * withheld, and their rows carry "* ---------------" in place of a salary.
   */
  private static final String WITHHELD_FOOTNOTE =
      "*Consistent with the Office of Personnel Management Data Release Policy,";

  private WhiteHouseStaffParser() { }

  static List<Map<String, Object>> parse(byte[] pdf, Report report) throws IOException {
    String text;
    try (PDDocument doc = PDDocument.load(pdf)) {
      PDFTextStripper stripper = new PDFTextStripper();
      stripper.setSortByPosition(true);
      text = stripper.getText(doc);
    }
    return parseText(text, report);
  }

  static List<Map<String, Object>> parseText(String text, Report report) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Map<String, Object> last = null;
    Integer printedTotal = null;
    int lineNo = 0;
    boolean footnote = false;
    for (String raw : text.split("\\r?\\n")) {
      lineNo++;
      String line = normalise(raw);
      if (printedTotal != null && line.startsWith(WITHHELD_FOOTNOTE)) {
        footnote = true;
      }
      if (footnote || line.isEmpty() || FURNITURE.matcher(line).matches()) {
        continue;
      }
      Matcher row = ROW.matcher(line);
      if (row.matches()) {
        last = new LinkedHashMap<String, Object>();
        last.put("year", Integer.valueOf(report.year));
        last.put("name", row.group(1).trim());
        last.put("status", capitalise(row.group(2)));
        String salary = row.group(3);
        last.put("salary", salary == null ? null
            : Double.valueOf(salary.replaceAll("[$, ]", "")));
        last.put("pay_basis", salary == null ? null : "Per Annum");
        last.put("position_title", row.group(4).trim());
        last.put("report_url", report.url);
        rows.add(last);
        continue;
      }
      Matcher total = TOTAL.matcher(line);
      if (total.matches()) {
        printedTotal = Integer.valueOf(total.group(1) != null ? total.group(1) : total.group(2));
        last = null;
        continue;
      }
      if (last != null && TITLE_CONTINUATION.matcher(line).matches()) {
        last.put("position_title", last.get("position_title") + " " + line);
        continue;
      }
      throw new IOException("white_house_staff " + report.year + " line " + lineNo
          + ": unclassified line '" + line + "' in " + report.url);
    }
    if (rows.isEmpty()) {
      throw new IOException("white_house_staff " + report.year + ": no rows in " + report.url);
    }
    if (printedTotal != null && printedTotal.intValue() != rows.size()) {
      throw new IOException("white_house_staff " + report.year + ": parsed " + rows.size()
          + " rows but the report prints a total of " + printedTotal);
    }
    for (Map<String, Object> r : rows) {
      if (((String) r.get("position_title")).isEmpty()) {
        throw new IOException("white_house_staff " + report.year + ": no position title for "
            + r.get("name"));
      }
    }
    return rows;
  }

  /** Collapses whitespace and rejoins the "Pe r Annum" / "Detai lee" splits some reports have. */
  static String normalise(String raw) {
    String s = raw.replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
    s = s.replaceAll("P ?e ?r ?A ?n ?n ?u ?m", " Per Annum ");
    s = s.replaceAll("(?i)\\bDetai ?lee\\b", "Detailee");
    s = s.replaceAll("(?i)(Employee|Detailee)(?=\\$)", "$1 ");
    return s.replaceAll("\\s+", " ").trim();
  }

  private static String capitalise(String s) {
    return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1).toLowerCase(Locale.ROOT);
  }
}
