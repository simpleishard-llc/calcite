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
 * Builds {@code crime.nics_checks_by_state_month} from the FBI's "NICS Firearm Background Checks:
 * Month/Year by State" PDF: one row per year, month and state or territory with the number of
 * firearm background checks. The PDF has one table per year; the current year stops at the last
 * month published. Every row's months must add up to the "Grand Total" the PDF prints for it.
 */
public class NicsChecksByStateMonthTransformer implements ResponseTransformer {
  private static final ObjectMapper MAPPER = new ObjectMapper();
  /** "Alabama 40,698 41,886 ... 444,644": a name, then the months and the grand total. */
  private static final Pattern ROW =
      Pattern.compile("^([A-Za-z][A-Za-z ]*?) ((?:\\d[\\d,]* )*\\d[\\d,]*)\\s*$");

  @Override
  public String transform(String response, RequestContext context) {
    String url = context.getUrl();
    try {
      return MAPPER.writeValueAsString(parse(NicsPdfSupport.lines(url)));
    } catch (Exception e) {
      throw new RuntimeException("FBI NICS by-state month PDF: failed to parse from " + url, e);
    }
  }

  static ArrayNode parse(String[] lines) {
    ArrayNode rows = MAPPER.createArrayNode();
    Set<String> seen = new HashSet<String>();
    NicsPdfSupport.Period period = null;
    for (String line : lines) {
      Matcher p = NicsPdfSupport.PERIOD.matcher(line);
      if (p.matches()) {
        period = NicsPdfSupport.parsePeriod(p);
        continue;
      }
      Matcher m = ROW.matcher(line);
      if (!m.matches() || line.startsWith("Year ") || line.startsWith("Page ")) {
        continue;
      }
      if (period == null) {
        throw new IllegalStateException("State row before any period line: " + line);
      }
      String[] state = NicsPdfSupport.state(m.group(1));
      String[] tokens = m.group(2).split(" ");
      int months = period.months();
      if (tokens.length != months + 1) {
        throw new IllegalStateException(state[0] + " " + period.start.getYear() + ": expected "
            + months + " months and a total, found " + tokens.length + " numbers: " + line);
      }
      long sum = 0;
      for (int i = 0; i < months; i++) {
        long checks = NicsPdfSupport.number(tokens[i]);
        sum += checks;
        ObjectNode row = rows.addObject();
        row.put("year", period.start.plusMonths(i).getYear());
        row.put("month", period.start.plusMonths(i).getMonthValue());
        row.put("state", state[0]);
        row.put("state_abbr", state[1]);
        row.put("checks", checks);
      }
      long printed = NicsPdfSupport.number(tokens[months]);
      if (sum != printed) {
        throw new IllegalStateException(state[0] + " " + period.start.getYear()
            + ": months add up to " + sum + " but the PDF prints " + printed);
      }
      if (!seen.add(period.start + "|" + state[1])) {
        throw new IllegalStateException("Duplicate row for " + state[0] + " " + period.start);
      }
    }
    if (rows.size() == 0) {
      throw new IllegalStateException("No state rows found in the NICS by-state month PDF");
    }
    return rows;
  }
}
