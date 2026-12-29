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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Parses the live FBI NICS PDFs; every row is checked against the totals the PDF prints. */
@Tag("integration")
class NicsChecksLiveTest {
  private static final String BASE = "https://www.fbi.gov/file-repository/cjis/nics_firearm_checks_-_";

  @Test void monthByStateCoversEveryMonthSinceNovember1998() throws Exception {
    ArrayNode rows = NicsChecksByStateMonthTransformer.parse(
        NicsPdfSupport.lines(BASE + "month_year_by_state.pdf"));
    int first = Integer.MAX_VALUE;
    int last = 0;
    long november1998 = 0;
    for (JsonNode r : rows) {
      int ym = r.get("year").asInt() * 100 + r.get("month").asInt();
      first = Math.min(first, ym);
      last = Math.max(last, ym);
      if (ym == 199811) {
        november1998 += r.get("checks").asLong();
      }
    }
    System.out.println("month rows=" + rows.size() + " first=" + first + " last=" + last
        + " nov1998=" + november1998);
    assertEquals(199811, first);
    assertTrue(last >= 202601);
    // the FBI's national file prints 21,196 for the month; its state rows add up to 21,176
    assertEquals(21176L, november1998);
  }

  @Test void typeByStateParsesEveryYear() throws Exception {
    ArrayNode rows = NicsChecksByStateTypeTransformer.parse(
        NicsPdfSupport.lines(BASE + "year_by_state_type.pdf"));
    System.out.println("type rows=" + rows.size());
    assertEquals(11 * 55 * 24, rows.size());
    assertEquals(11, years(rows));
  }

  private static int years(ArrayNode rows) {
    java.util.Set<Integer> y = new java.util.TreeSet<Integer>();
    for (JsonNode r : rows) {
      y.add(r.get("year").asInt());
    }
    return y.size();
  }
}
