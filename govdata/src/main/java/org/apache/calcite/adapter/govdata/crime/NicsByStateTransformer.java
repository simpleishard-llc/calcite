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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * FBI "NICS Firearm Background Checks: Year by State and Type" PDF: one page per year (the
 * latest year is partial) with 24 count columns per state or territory plus a total. Cells are
 * placed by their right edge, because the printed numbers are right-aligned and a zero cell is
 * printed like any other. The last count column is overprinted by an abbreviated state name
 * whose characters interleave the digits ("Ala0.", "Ca1l0i."), so its value is the digits of
 * that token. Every row's 24 counts must add up to the printed total or the parse fails.
 */
public class NicsByStateTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Pattern YEAR_HEADING = Pattern.compile("^Year (\\d{4})$");
  private static final Pattern NUMBER = Pattern.compile("^\\d{1,3}(,\\d{3})*$");

  /** How far a cell's right edge may sit from its column's, in PDF points. */
  private static final double TOLERANCE = 4.0;
  private static final double LEFT_LAYOUT_LABEL = 27.9;
  private static final double RIGHT_LAYOUT_LABEL = 68.6;
  /** Right edges of the 24 count columns and the total, 2022 and later. */
  private static final double[] EDGES_LEFT = {
    100.2, 127.3, 154.4, 181.5, 209.1, 236.2, 263.3, 290.4, 318.0, 345.1, 372.2, 399.3,
    426.8, 454.0, 481.1, 508.2, 535.7, 562.8, 589.9, 617.0, 644.6, 671.7, 698.8, 727.0,
    762.5,
  };
  /** Right edges of the 24 count columns and the total, 2021 and earlier. */
  private static final double[] EDGES_RIGHT = {
    162.9, 198.4, 233.3, 271.6, 302.8, 337.8, 366.2, 397.9, 430.0, 460.4, 492.0, 524.2,
    555.4, 587.1, 619.3, 649.6, 678.9, 711.1, 743.2, 775.4, 807.6, 839.7, 871.9, 904.1,
    947.7,
  };
  private static final double LINE_BAND = 2.5;
  private static final double LABEL_LEFT_MAX = 95.0;
  private static final String GRAND_TOTAL = "Grand Total";
  private static final String TOTALS = "Totals";
  private static final int COLUMNS = 24;

  /** The 56 jurisdictions the FBI lists, in the names this table uses. */
  private static final String[] JURISDICTIONS = {
    "Alabama", "Alaska", "Arizona", "Arkansas", "California", "Colorado", "Connecticut",
    "Delaware", "District of Columbia", "Florida", "Georgia", "Guam", "Hawaii", "Idaho",
    "Illinois", "Indiana", "Iowa", "Kansas", "Kentucky", "Louisiana", "Maine", "Mariana Islands",
    "Maryland", "Massachusetts", "Michigan", "Minnesota", "Mississippi", "Missouri", "Montana",
    "Nebraska", "Nevada", "New Hampshire", "New Jersey", "New Mexico", "New York",
    "North Carolina", "North Dakota", "Ohio", "Oklahoma", "Oregon", "Pennsylvania",
    "Puerto Rico", "Rhode Island", "South Carolina", "South Dakota", "Tennessee", "Texas",
    "Utah", "Vermont", "Virgin Islands", "Virginia", "Washington", "West Virginia", "Wisconsin",
    "Wyoming",
  };

  /** Transaction type and firearm type of count columns 1 to 24, in printed order. */
  private static final String[][] COLUMN_MEANING = {
    {"permit", "none"}, {"permit_recheck", "none"},
    {"standard", "handgun"}, {"standard", "long_gun"}, {"standard", "other"},
    {"standard", "multiple"}, {"admin", "none"},
    {"pre_pawn", "handgun"}, {"pre_pawn", "long_gun"}, {"pre_pawn", "other"},
    {"redemption", "handgun"}, {"redemption", "long_gun"}, {"redemption", "other"},
    {"returned_disposition", "handgun"}, {"returned_disposition", "long_gun"},
    {"returned_disposition", "other"},
    {"rentals", "handgun"}, {"rentals", "long_gun"},
    {"private_sale", "handgun"}, {"private_sale", "long_gun"}, {"private_sale", "other"},
    {"return_to_seller_private_sale", "handgun"}, {"return_to_seller_private_sale", "long_gun"},
    {"return_to_seller_private_sale", "other"},
  };

  @Override public String transform(String response, RequestContext context) {
    String url = context.getUrl();
    try (PDDocument pdf = PDDocument.load(IceSources.download(url))) {
      return parse(pdf);
    } catch (IOException e) {
      throw new RuntimeException("NICS year by state: failed to read " + url, e);
    }
  }

  /** One text run on a page: where it starts and ends and what it says. */
  private static final class Run {
    final double y;
    final double left;
    final double right;
    final String text;

    Run(double y, double left, double right, String text) {
      this.y = y;
      this.left = left;
      this.right = right;
      this.text = text;
    }
  }

  static String parse(PDDocument pdf) throws IOException {
    final Map<Integer, List<Run>> pages = new TreeMap<>();
    PDFTextStripper stripper = new PDFTextStripper() {
      @Override protected void writeString(String s, List<TextPosition> positions) {
        if (positions.isEmpty()) {
          return;
        }
        TextPosition first = positions.get(0);
        TextPosition last = positions.get(positions.size() - 1);
        List<Run> runs = pages.get(getCurrentPageNo());
        if (runs == null) {
          runs = new ArrayList<>();
          pages.put(getCurrentPageNo(), runs);
        }
        runs.add(new Run(first.getYDirAdj(), first.getXDirAdj(),
            last.getXDirAdj() + last.getWidthDirAdj(), s.trim()));
      }
    };
    stripper.setSortByPosition(true);
    stripper.getText(pdf);

    ArrayNode out = MAPPER.createArrayNode();
    Set<Integer> years = new HashSet<>();
    for (List<Run> runs : pages.values()) {
      Integer year = null;
      for (Run run : runs) {
        Matcher m = YEAR_HEADING.matcher(run.text);
        if (m.matches()) {
          year = Integer.valueOf(m.group(1));
          break;
        }
      }
      if (year == null) {
        continue; // the introduction and the closing disclaimers
      }
      if (!years.add(year)) {
        throw new IllegalStateException("NICS year by state: year " + year + " on two pages");
      }
      parsePage(year.intValue(), runs, out);
    }
    if (years.isEmpty() || !years.contains(1999)) {
      throw new IllegalStateException("NICS year by state: years parsed " + years);
    }
    return out.toString();
  }

  private static void parsePage(int year, List<Run> runs, ArrayNode out) {
    // The overprinted last column and the total sit a point above or below the rest of the row,
    // so a row is every run within LINE_BAND points of its first run.
    List<Run> sorted = new ArrayList<>(runs);
    Collections.sort(sorted, new Comparator<Run>() {
      @Override public int compare(Run a, Run b) {
        return Double.compare(a.y, b.y);
      }
    });
    List<List<Run>> byLine = new ArrayList<>();
    double lineY = Double.NEGATIVE_INFINITY;
    for (Run run : sorted) {
      if (run.y - lineY > LINE_BAND) {
        byLine.add(new ArrayList<Run>());
        lineY = run.y;
      }
      byLine.get(byLine.size() - 1).add(run);
    }
    double[] edges = layout(year, byLine);
    Set<String> states = new HashSet<>();
    long stateTotals = 0;
    long grandTotal = -1;
    for (List<Run> line : byLine) {
      Run label = null;
      for (Run run : line) {
        if (run.left < LABEL_LEFT_MAX && run.text.matches("^[A-Za-z][A-Za-z .'-]*$")) {
          label = run;
        }
      }
      if (label == null || !isStateRow(line, edges)) {
        continue;
      }
      Long[] counts = new Long[COLUMNS];
      boolean[] filled = new boolean[COLUMNS];
      long total = -1;
      for (Run run : line) {
        if (run == label) {
          continue;
        }
        int column = column(edges, run.right);
        if (column < 0) {
          throw new IllegalStateException("NICS " + year + " " + label.text + ": '" + run.text
              + "' ends at " + run.right + ", on no column");
        }
        if (column == COLUMNS) {
          total = number(year, label, run);
          continue;
        }
        if (filled[column]) {
          throw new IllegalStateException("NICS " + year + " " + label.text + ": column "
              + (column + 1) + " has two values");
        }
        counts[column] = Long.valueOf(column == COLUMNS - 1 ? overprintedDigits(year, label, run)
            : number(year, label, run));
        filled[column] = true;
      }
      // A cell the FBI leaves blank is stored as NULL, which is not the same as a printed 0.
      long sum = 0;
      for (int c = 0; c < COLUMNS; c++) {
        if (filled[c]) {
          sum += counts[c].longValue();
        }
      }
      if (sum != total) {
        throw new IllegalStateException("NICS " + year + " " + label.text + ": counts add up to "
            + sum + " but the printed total is " + total);
      }
      if (GRAND_TOTAL.equals(label.text) || TOTALS.equals(label.text)) {
        grandTotal = total;
        continue;
      }
      String state = canonicalState(year, label.text);
      if (!states.add(state)) {
        throw new IllegalStateException("NICS " + year + ": " + state + " listed twice");
      }
      stateTotals += total;
      for (int c = 0; c < COLUMNS; c++) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("year", year);
        node.put("state", state);
        node.put("transaction_type", COLUMN_MEANING[c][0]);
        node.put("firearm_type", COLUMN_MEANING[c][1]);
        if (counts[c] == null) {
          node.putNull("checks");
        } else {
          node.put("checks", counts[c].longValue());
        }
        out.add(node);
      }
    }
    if (states.size() != JURISDICTIONS.length) {
      throw new IllegalStateException("NICS " + year + ": " + states.size() + " jurisdictions, "
          + "expected " + JURISDICTIONS.length + "; missing " + missing(states));
    }
    // Only the newer pages print a Grand Total row; the older ones end at Wyoming.
    if (grandTotal >= 0 && stateTotals != grandTotal) {
      throw new IllegalStateException("NICS " + year + ": jurisdictions add up to " + stateTotals
          + " but the Grand Total row is " + grandTotal);
    }
  }

  /**
   * The jurisdiction a printed name stands for. The PDF font drops one letter of a doubled pair
   * ("Hawai", "Ilinois", "Massachusets"), so names are compared with doubled letters collapsed.
   */
  private static String canonicalState(int year, String printed) {
    String key = collapse(printed);
    for (String name : JURISDICTIONS) {
      if (collapse(name).equals(key)) {
        return name;
      }
    }
    throw new IllegalStateException("NICS " + year + ": unknown jurisdiction '" + printed + "'");
  }

  private static List<String> missing(Set<String> states) {
    List<String> out = new ArrayList<>();
    for (String name : JURISDICTIONS) {
      if (!states.contains(name)) {
        out.add(name);
      }
    }
    return out;
  }

  private static String collapse(String name) {
    return name.toLowerCase(java.util.Locale.ROOT).replaceAll("(.)\\1+", "$1");
  }

  /** A state row has a numeric run in the total column. */
  private static boolean isStateRow(List<Run> line, double[] edges) {
    for (Run run : line) {
      if (column(edges, run.right) == COLUMNS && NUMBER.matcher(run.text).matches()) {
        return true;
      }
    }
    return false;
  }

  /** The column whose right edge is within TOLERANCE of {@code right}, or -1. */
  private static int column(double[] edges, double right) {
    for (int c = 0; c < edges.length; c++) {
      if (Math.abs(right - edges[c]) <= TOLERANCE) {
        return c;
      }
    }
    return -1;
  }

  /**
   * The right edge of each of the 24 count columns and the total column on one page. The PDF has
   * two layouts, told apart by where the state names start: the 2022-and-later pages and the
   * 2021-and-earlier ones. The edges are those of a fully printed Alabama row in each layout;
   * numbers are right-aligned, so a cell belongs to the column whose edge it ends on.
   */
  private static double[] layout(int year, List<List<Run>> lines) {
    for (List<Run> line : lines) {
      for (Run run : line) {
        if ("Alabama".equals(run.text) && run.left < LABEL_LEFT_MAX) {
          if (Math.abs(run.left - LEFT_LAYOUT_LABEL) < TOLERANCE) {
            return EDGES_LEFT;
          }
          if (Math.abs(run.left - RIGHT_LAYOUT_LABEL) < TOLERANCE) {
            return EDGES_RIGHT;
          }
          throw new IllegalStateException("NICS " + year + ": Alabama starts at " + run.left
              + ", which is neither known page layout");
        }
      }
    }
    throw new IllegalStateException("NICS " + year + ": no Alabama row to identify the layout");
  }

  private static long number(int year, Run label, Run run) {
    if (!NUMBER.matcher(run.text).matches()) {
      throw new IllegalStateException("NICS " + year + " " + label.text + ": '" + run.text
          + "' is not a count");
    }
    return Long.parseLong(run.text.replace(",", ""));
  }

  private static long overprintedDigits(int year, Run label, Run run) {
    if (NUMBER.matcher(run.text).matches()) {
      return Long.parseLong(run.text.replace(",", ""));
    }
    String digits = run.text.replaceAll("[^0-9]", "");
    if (digits.isEmpty()) {
      throw new IllegalStateException("NICS " + year + " " + label.text + ": no digits in '"
          + run.text + "'");
    }
    return Long.parseLong(digits);
  }
}
