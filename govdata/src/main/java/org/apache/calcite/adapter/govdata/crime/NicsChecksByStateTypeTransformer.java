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

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Builds {@code crime.nics_checks_by_state_type} from the FBI's "NICS Firearm Background Checks:
 * Year by State and Type" PDF: one row per year, state or territory, transaction type and firearm
 * kind, {@value #FIRST_YEAR} onward. The PDF has one table per year, 24 numeric columns and a
 * total per state; the current year stops at the last month published.
 *
 * <p>Tables before {@value #FIRST_YEAR} are not read: the PDF leaves cells blank where a column
 * was not yet reported (2012 prints 12 numbers, 2008 prints 9), and the text carries no column
 * positions, so a number cannot be assigned to its column. From {@value #FIRST_YEAR} every row
 * prints all 24 columns and a row of any other width is an error.
 *
 * <p>From 2022 the last column of every state row is not printed as a separate number: PDFBox
 * reads it spliced into the state's abbreviation ("Ca1l0i." is California with 10). Each row is
 * therefore 23 numbers, one such token and the total, and the 24 values must add up to the total
 * the PDF prints, which is checked for every row; the state rows of a year must also add up to
 * that year's total row ("Totals" or "Grand Total").
 */
public class NicsChecksByStateTypeTransformer implements ResponseTransformer {
  private static final ObjectMapper MAPPER = new ObjectMapper();
  /** First year whose table prints all 24 columns. */
  static final int FIRST_YEAR = 2016;
  private static final Pattern NUMBER = Pattern.compile("\\d[\\d,]*");

  /** firearm_type of the columns that are not split by firearm kind. */
  private static final String NONE = "none";

  /** The 24 columns in the order the PDF prints them: transaction type and firearm kind. */
  private static final String[][] COLUMNS = {
      {"permit", NONE}, {"permit_recheck", NONE},
      {"standard", "handgun"}, {"standard", "long_gun"}, {"standard", "other"},
      {"standard", "multiple"}, {"admin", NONE},
      {"pre_pawn", "handgun"}, {"pre_pawn", "long_gun"}, {"pre_pawn", "other"},
      {"redemption", "handgun"}, {"redemption", "long_gun"}, {"redemption", "other"},
      {"returned_disposition", "handgun"}, {"returned_disposition", "long_gun"},
      {"returned_disposition", "other"},
      {"rentals", "handgun"}, {"rentals", "long_gun"},
      {"private_sale", "handgun"}, {"private_sale", "long_gun"}, {"private_sale", "other"},
      {"return_to_seller_private_sale", "handgun"},
      {"return_to_seller_private_sale", "long_gun"},
      {"return_to_seller_private_sale", "other"},
  };

  @Override
  public String transform(String response, RequestContext context) {
    String url = context.getUrl();
    try {
      return MAPPER.writeValueAsString(parse(NicsPdfSupport.lines(url)));
    } catch (Exception e) {
      throw new RuntimeException("FBI NICS by-state type PDF: failed to parse from " + url, e);
    }
  }

  static ArrayNode parse(String[] lines) {
    ArrayNode rows = MAPPER.createArrayNode();
    Set<String> seen = new HashSet<String>();
    NicsPdfSupport.Period period = null;
    long[] stateSums = new long[COLUMNS.length];
    long stateTotals = 0;
    boolean totalsSeen = false;
    boolean skip = false;
    for (String line : lines) {
      Matcher p = NicsPdfSupport.PERIOD.matcher(line);
      if (p.matches()) {
        period = NicsPdfSupport.parsePeriod(p);
        skip = period.start.getYear() < FIRST_YEAR;
        stateSums = new long[COLUMNS.length];
        stateTotals = 0;
        totalsSeen = false;
        continue;
      }
      if (period == null || skip) {
        continue;
      }
      String[] tokens = line.trim().split(" +");
      int firstNumber = -1;
      for (int i = 0; i < tokens.length; i++) {
        if (NUMBER.matcher(tokens[i]).matches()) {
          firstNumber = i;
          break;
        }
      }
      if (firstNumber < 1) {
        continue;
      }
      StringBuilder name = new StringBuilder();
      for (int i = 0; i < firstNumber; i++) {
        name.append(i > 0 ? " " : "").append(tokens[i]);
      }
      boolean isTotals = "Totals".equals(name.toString()) || "Grand Total".equals(name.toString());
      if (!isTotals && !NicsPdfSupport.isState(name.toString())) {
        continue;
      }
      long[] values = new long[COLUMNS.length];
      int n = COLUMNS.length - 1;
      if (tokens.length != firstNumber + n + 2) {
        throw new IllegalStateException("Unexpected column count in row for " + name + " "
            + period.start.getYear() + ": " + line);
      }
      for (int i = 0; i < n; i++) {
        values[i] = NicsPdfSupport.number(tokens[firstNumber + i]);
      }
      int next = firstNumber + n;
      if (NUMBER.matcher(tokens[next]).matches()) {
        values[n] = NicsPdfSupport.number(tokens[next++]);
      } else {
        String digits = tokens[next++].replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
          throw new IllegalStateException("No value spliced into the abbreviation of "
              + name + ": " + line);
        }
        values[n] = Long.parseLong(digits);
      }
      long printed = NicsPdfSupport.number(tokens[next]);
      long sum = 0;
      for (long v : values) {
        sum += v;
      }
      if (sum != printed) {
        throw new IllegalStateException(name + " " + period.start.getYear() + ": columns add up to "
            + sum + " but the PDF prints " + printed + ": " + line);
      }
      if (isTotals) {
        if (printed != stateTotals) {
          throw new IllegalStateException(period.start.getYear() + ": states add up to "
              + stateTotals + " but the Totals row prints " + printed);
        }
        for (int i = 0; i < values.length; i++) {
          if (values[i] != stateSums[i]) {
            throw new IllegalStateException(period.start.getYear() + ": column " + (i + 1)
                + " states add up to " + stateSums[i] + " but the Totals row prints " + values[i]);
          }
        }
        totalsSeen = true;
        continue;
      }
      if (totalsSeen) {
        throw new IllegalStateException("State row after the Totals row: " + line);
      }
      String[] state = NicsPdfSupport.state(name.toString());
      if (!seen.add(period.start + "|" + state[1])) {
        throw new IllegalStateException("Duplicate row for " + state[0] + " " + period.start);
      }
      for (int i = 0; i < values.length; i++) {
        stateSums[i] += values[i];
        ObjectNode row = rows.addObject();
        row.put("year", period.start.getYear());
        row.put("period_start", period.start.toString());
        row.put("period_end", period.end.toString());
        row.put("state", state[0]);
        row.put("state_abbr", state[1]);
        row.put("transaction_type", COLUMNS[i][0]);
        row.put("firearm_type", COLUMNS[i][1]);
        row.put("checks", values[i]);
      }
      stateTotals += printed;
    }
    if (rows.size() == 0) {
      throw new IllegalStateException("No state rows found in the NICS by-state type PDF");
    }
    return rows;
  }
}
