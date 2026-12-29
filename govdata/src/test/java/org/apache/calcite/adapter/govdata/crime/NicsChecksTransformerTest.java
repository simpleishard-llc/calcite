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

import com.fasterxml.jackson.databind.node.ArrayNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Parsing of the FBI NICS PDFs, on lines copied from the live files (2026-12-29). */
@Tag("unit")
class NicsChecksTransformerTest {
  private static final String ALABAMA =
      "Alabama 122,959 3,107 145,962 113,655 21,443 10,181 3 78 33 7 18,569 7,482 149 791 52 0 0 0"
          + " 78 74 12 4 5 Ala0. 444,644";
  private static final String CALIFORNIA =
      "California 359,763 134,267 377,648 201,479 26,909 6 0 0 5 0 6,923 4,856 568 23,509 11,963"
          + " 553 0 0 93,750 35,281 6,097 735 302 Ca1l0i. 1,284,624";
  private static final String HAWAII =
      "Hawai 19,577 2 0 0 0 0 0 0 0 0 0 0 0 342 193 1 0 0 0 0 0 0 0 Ha.0 20,115";

  private static String[] lines(String... l) {
    return l;
  }

  @Test void monthRowsFollowThePeriod() {
    ArrayNode rows = NicsChecksByStateMonthTransformer.parse(lines(
        "State / Territory January February March April May June July August September October"
            + " November December Grand Total",
        "Year 1998 These statistics represent the number of firearm background checks",
        "November 1, 1998 - December 31,1998",
        "Alabama 1,062 35,506 36,568",
        "Ilinois 10 20 30"));
    assertEquals(4, rows.size());
    assertEquals(1998, rows.get(0).get("year").asInt());
    assertEquals(11, rows.get(0).get("month").asInt());
    assertEquals(12, rows.get(1).get("month").asInt());
    assertEquals("AL", rows.get(0).get("state_abbr").asText());
    assertEquals(35506L, rows.get(1).get("checks").asLong());
    assertEquals("Illinois", rows.get(2).get("state").asText());
  }

  @Test void monthRowForPartialYearHasOnlyPublishedMonths() {
    ArrayNode rows = NicsChecksByStateMonthTransformer.parse(lines(
        "January 1, 2026 - November 30, 2026",
        "Alabama 1 1 1 1 1 1 1 1 1 1 1 11"));
    assertEquals(11, rows.size());
    assertEquals(11, rows.get(10).get("month").asInt());
  }

  @Test void monthTotalMismatchFails() {
    IllegalStateException e = assertThrows(IllegalStateException.class,
        () -> NicsChecksByStateMonthTransformer.parse(lines(
            "November 1, 1998 - December 31,1998", "Alabama 1,062 35,506 36,569")));
    assertTrue(e.getMessage().contains("36,569") || e.getMessage().contains("36569"));
  }

  @Test void monthUnknownStateFails() {
    assertThrows(IllegalStateException.class, () -> NicsChecksByStateMonthTransformer.parse(
        lines("November 1, 1998 - December 31,1998", "Atlantis 1 1 2")));
  }

  @Test void typeRowTakesTheLastColumnFromTheSplicedAbbreviation() {
    ArrayNode rows = NicsChecksByStateTypeTransformer.parse(lines(
        "Year 2026", "January 1, 2026 - November 30, 2026", ALABAMA, CALIFORNIA, HAWAII));
    assertEquals(72, rows.size());
    long california = 0;
    for (int i = 24; i < 48; i++) {
      california += rows.get(i).get("checks").asLong();
      assertEquals("CA", rows.get(i).get("state_abbr").asText());
    }
    assertEquals(1284624L, california);
    // the spliced "10" is the last column of California
    assertEquals(10L, rows.get(47).get("checks").asLong());
    assertEquals("return_to_seller_private_sale", rows.get(47).get("transaction_type").asText());
    assertEquals("other", rows.get(47).get("firearm_type").asText());
    assertEquals("Hawaii", rows.get(48).get("state").asText());
    assertEquals("permit", rows.get(0).get("transaction_type").asText());
    assertEquals("none", rows.get(0).get("firearm_type").asText());
    assertEquals("2026-11-30", rows.get(0).get("period_end").asText());
  }

  @Test void typeRowThatDoesNotAddUpFails() {
    assertThrows(IllegalStateException.class, () -> NicsChecksByStateTypeTransformer.parse(lines(
        "January 1, 2026 - November 30, 2026", ALABAMA.replace("444,644", "444,645"))));
  }

  @Test void typeTotalsRowMustMatchTheStates() {
    String totals = "Totals 123,000 3,107 145,962 113,655 21,443 10,181 3 78 33 7 18,569 7,482 149"
        + " 791 52 0 0 0 78 74 12 4 5 0 444,685";
    assertThrows(IllegalStateException.class, () -> NicsChecksByStateTypeTransformer.parse(lines(
        "January 1, 2026 - November 30, 2026", ALABAMA, totals)));
    String good = "Grand Total 122,959 3,107 145,962 113,655 21,443 10,181 3 78 33 7 18,569 7,482 149"
        + " 791 52 0 0 0 78 74 12 4 5 0 444,644";
    assertEquals(24, NicsChecksByStateTypeTransformer.parse(lines(
        "January 1, 2026 - November 30, 2026", ALABAMA, good)).size());
  }
}
