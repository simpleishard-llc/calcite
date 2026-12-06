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

import org.apache.calcite.adapter.govdata.fiscal.SenateEarmarkPublicLawProvider.Bill;
import org.apache.calcite.adapter.govdata.fiscal.SenateEarmarkPublicLawProvider.Field;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reader for the earmark tables the Congressional Record prints as fixed-width text, used for the
 * two enacted FY2026 bills whose Senate Committee PDFs are scanned images: Financial Services and
 * General Government and Homeland Security. Section 4 of P.L. 119-75 and of P.L. 119-86 gives
 * those printings of the explanatory statement the effect of a joint explanatory statement.
 * (P.L. 119-86 voids the U.S. Immigration and Customs Enforcement and Border Security Operations
 * headings; every row of the earmark table is a FEMA row.)
 *
 * <p>A table runs from the first column header after its title line (the documents also print
 * other tables under the same header) to the first page graphic that follows. Rows are closed
 * by a rule of hyphens; cells are cut at fixed character positions, and any line that puts text
 * across a column boundary fails the run.
 */
final class CongressionalRecordEarmarkTable {

  private static final Pattern PAGE = Pattern.compile("\\[\\[Page H(\\d+)\\]\\]");
  private static final Pattern DOT_LEADER = Pattern.compile("\\.{3,}$|(?<=\\d)\\.\\.$");

  /** One bill's table as the Record prints it. */
  static final class Layout {
    final Bill bill;
    final String url;
    /** Trimmed text of the line that announces the earmark disclosure table. */
    final String titleLine;
    /** Trimmed text of the last column-header line; the table starts after the rule below it. */
    final String headerLine;
    /** First character position of each printed column. */
    final int[] starts;
    /** Per printed column, the width at which a single word is cut mid-word; 0 where never. */
    final int[] cutWidths;
    /** Misprinted lines of the Record, each with the line as the Senate's copy shows it. */
    final Map<String, String> corrections;

    Layout(Bill bill, String url, String titleLine, String headerLine, int[] starts, int[] cutWidths,
        Map<String, String> corrections) {
      this.bill = bill;
      this.url = url;
      this.titleLine = titleLine;
      this.headerLine = headerLine;
      this.starts = starts;
      this.cutWidths = cutWidths;
      this.corrections = corrections;
    }
  }

  /** The Financial Services table has one requestor column and names only Senators. */
  static final Layout FSGG =
      new Layout(
          new Bill("fsgg", "Financial Services and General Government", "119-75", 1, "",
              Field.STATE, Field.ACCOUNT, Field.PROJECT, Field.RECIPIENT, Field.AMOUNT,
              Field.SENATE, Field.AGENCY, Field.ORIGINATION),
          "https://www.govinfo.gov/content/pkg/CREC-2026-01-14/html/"
              + "CREC-2026-01-14-pt1-PgH811.htm",
          "DISCLOSURE OF EARMARKS AND CONGRESSIONALLY DIRECTED SPENDING ITEMS",
          "State             Account                    Project Name              Recipient"
              + "       Amount ($)  Requestor(s)",
          new int[] {0, 9, 38, 67, 88, 100},
          new int[] {0, 0, 0, 0, 0, 12},
          new LinkedHashMap<String, String>());

  static final Layout HLS =
      new Layout(
          new Bill("hls", "Homeland Security", "119-86", 1, "",
              Field.AGENCY, Field.ACCOUNT, Field.PROJECT, Field.RECIPIENT, Field.STATE,
              Field.AMOUNT, Field.HOUSE, Field.SENATE, Field.ORIGINATION),
          "https://www.govinfo.gov/content/pkg/CREC-2026-01-22/html/"
              + "CREC-2026-01-22-pt2-PgH1353-2.htm",
          "HOMELAND SECURITY",
          "House        Senate",
          new int[] {0, 9, 32, 61, 90, 101, 115, 128, 141},
          new int[] {0, 0, 0, 0, 0, 0, 11, 11, 0},
          homelandCorrections());

  private CongressionalRecordEarmarkTable() {
  }

  private static Map<String, String> homelandCorrections() {
    Map<String, String> m = new LinkedHashMap<String, String>();
    // A field separator printed as "}" ran the recipient into the project and shifted the row.
    m.put("FEMA     Federal Assistance-    Coffee County Emergency      AL"
            + "                           977,000..  Moore (AL)    ...........  H",
        "FEMA     Federal Assistance-    Coffee County Emergency      Coffee County, Alabama"
            + "       AL.......  977,000       Moore (AL)   ...........  H");
    m.put("          EOC                    Operation Center}Coffee",
        "          EOC                    Operation Center");
    m.put("                                 County, Alabama", "");
    // A stray hyphen after the agency of one row.
    m.put("FEMA-    Federal Assistance-    Covington County Emergency   Covington County Emergency"
            + "   MS.......  1,303,000     Guest        ...........  H",
        "FEMA     Federal Assistance-    Covington County Emergency   Covington County Emergency"
            + "   MS.......  1,303,000     Guest        ...........  H");
    return m;
  }

  static List<Map<String, Object>> parse(String document, Layout layout) throws IOException {
    String source = "earmark_projects_public_law " + layout.bill.code;
    String[] lines = document.split("\r?\n", -1);
    int page = -1;
    int i = 0;
    boolean titled = false;
    for (; i < lines.length && !(titled && lines[i].trim().equals(layout.headerLine)); i++) {
      titled |= lines[i].trim().equals(layout.titleLine);
      page = pageAfter(lines[i], page);
    }
    if (i + 1 >= lines.length || !isRule(lines[i + 1])) {
      throw new IOException(source + ": title '" + layout.titleLine + "' and column header '"
          + layout.headerLine + "' not found");
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    List<String> block = new ArrayList<String>();
    int rowPage = -1;
    int rowOnPage = 0;
    int corrected = 0;
    for (i += 2; i < lines.length && !lines[i].startsWith("[GRAPHIC]"); i++) {
      String line = lines[i];
      if (PAGE.matcher(line).matches()) {
        page = pageAfter(line, page);
      } else if (isRule(line)) {
        if (block.isEmpty()) {
          throw new IOException(source + ": empty row at line " + (i + 1));
        }
        String where = source + " page " + rowPage + " row " + rowOnPage;
        rows.add(
            SenateEarmarkPublicLawProvider.toRow(
                new EarmarkPdfGrid.GridRow(rowPage, rowOnPage, cells(block, layout, where)),
                layout.bill, layout.url, where));
        block.clear();
      } else if (!line.trim().isEmpty()) {
        if (block.isEmpty()) {
          if (page < 0) {
            throw new IOException(source + ": no page number before line " + (i + 1));
          }
          rowOnPage = page == rowPage ? rowOnPage + 1 : 1;
          rowPage = page;
        }
        String printed = layout.corrections.get(line);
        if (printed != null) {
          corrected++;
          line = printed;
        }
        if (!line.isEmpty()) {
          block.add(line);
        }
      }
    }
    if (i == lines.length || !block.isEmpty()) {
      throw new IOException(source + ": the table does not end with a closed row and a graphic");
    }
    if (corrected < layout.corrections.size()) {
      throw new IOException(source + ": " + corrected + " of " + layout.corrections.size()
          + " misprinted lines found; the Record text has changed");
    }
    return rows;
  }

  private static boolean isRule(String line) {
    return line.startsWith("-----") && line.trim().replace("-", "").isEmpty();
  }

  private static int pageAfter(String line, int page) {
    Matcher m = PAGE.matcher(line);
    return m.matches() ? Integer.parseInt(m.group(1)) : page;
  }

  /** Cuts a row's lines into columns, then appends the cells the table implies. */
  private static String[] cells(List<String> block, Layout layout, String where)
      throws IOException {
    int printed = layout.starts.length;
    StringBuilder[] text = new StringBuilder[printed];
    boolean[] cut = new boolean[printed];
    for (String line : block) {
      for (int c = 0; c < printed; c++) {
        int start = layout.starts[c];
        if (start > 0 && start < line.length() && line.charAt(start - 1) != ' ') {
          throw new IOException(where + ": text crosses the column at " + start + ": " + line);
        }
        int end = c + 1 < printed ? Math.min(layout.starts[c + 1], line.length()) : line.length();
        if (start >= end) {
          continue;
        }
        String raw = trimRight(line.substring(start, end));
        String part = DOT_LEADER.matcher(raw.trim()).replaceFirst("");
        if (part.isEmpty()) {
          continue;
        }
        if (text[c] == null) {
          text[c] = new StringBuilder(part);
        } else {
          if (!cut[c] && text[c].charAt(text[c].length() - 1) != '-') {
            text[c].append(' ');
          }
          text[c].append(part);
        }
        cut[c] = layout.cutWidths[c] > 0 && raw.length() >= layout.cutWidths[c]
            && part.indexOf(' ') < 0 && !part.endsWith(",");
      }
    }
    List<Field> columns = layout.bill.columns;
    String[] cells = new String[columns.size()];
    for (int c = 0; c < printed; c++) {
      cells[c] = text[c] == null ? null : text[c].toString().replace("--", "—");
    }
    if (columns.size() > printed) {
      // Financial Services: the "Account" column names the agency, and with Senators as the only
      // requestors every item originated in the Senate.
      cells[columns.indexOf(Field.AGENCY)] = cells[columns.indexOf(Field.ACCOUNT)];
      cells[columns.indexOf(Field.ORIGINATION)] = "S";
    }
    return cells;
  }

  private static String trimRight(String s) {
    int n = s.length();
    while (n > 0 && s.charAt(n - 1) == ' ') {
      n--;
    }
    return s.substring(0, n);
  }

  static List<Layout> layouts() {
    return Arrays.asList(FSGG, HLS);
  }
}
