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
package org.apache.calcite.adapter.file.etl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Which years of a dataset are open to freshness and which are closed.
 *
 * <p>A year is <em>open</em> when it is the current year or later, is the previous year and the
 * clock has not passed {@link #CARRY_OVER_LAST_MONTH}, or holds a period the lookback selected.
 * Sources go on publishing and revising a year after it ends, so the previous year keeps being
 * checked as the current one was. An open year is checked against its freshness gate on every run, completed or not.
 *
 * <p>A year is <em>closed</em> when it is not open and every one of its combinations is recorded
 * complete. A routine run does nothing for a closed year: no probe, no hash, no raw cache drop,
 * no download and no write. A year with a pending combination (failed, partial or never loaded) is
 * not closed, and a forced reprocess closes nothing.
 *
 * <p>The rule is stated in years, so it covers only a combination with an integer {@code year}.
 * Any other combination is neither open nor closed here and is governed by its freshness gate
 * alone.
 */
final class ClosedYears {

  /** Last month of a year in which the year before it is still open. */
  static final int CARRY_OVER_LAST_MONTH = 6;

  private static final Pattern INTEGER_YEAR = Pattern.compile("\\d{4}");

  private ClosedYears() {
  }

  /** The combination's year, or null when it carries no integer {@code year}. */
  static Integer yearOf(Map<String, String> combo) {
    String year = combo.get("year");
    return year != null && INTEGER_YEAR.matcher(year).matches() ? Integer.valueOf(year) : null;
  }

  /** The years holding any of the periods the lookback selected. */
  static Set<Integer> yearsOf(List<Map<String, String>> periods) {
    Set<Integer> years = new HashSet<Integer>();
    for (Map<String, String> period : periods) {
      Integer year = yearOf(period);
      if (year != null) {
        years.add(year);
      }
    }
    return years;
  }

  /** The oldest year the calendar alone keeps open: the previous year early in a year. */
  static int firstOpenYear() {
    int year = PipelineClock.currentYear();
    return PipelineClock.currentMonth() <= CARRY_OVER_LAST_MONTH ? year - 1 : year;
  }

  /** Whether the combination's year is a past year the calendar still keeps open. */
  static boolean isCarriedOver(Map<String, String> combo) {
    Integer year = yearOf(combo);
    return year != null && year >= firstOpenYear() && year < PipelineClock.currentYear();
  }

  /** Whether the calendar keeps {@code year} open, or the lookback does. */
  static boolean isOpen(int year, Set<Integer> lookbackYears) {
    return year >= firstOpenYear() || lookbackYears.contains(year);
  }

  /** Indices of the combinations belonging to an open year. */
  static List<Integer> openIndices(List<Map<String, String>> combinations,
      Set<Integer> lookbackYears) {
    List<Integer> open = new ArrayList<Integer>();
    for (int i = 0; i < combinations.size(); i++) {
      Integer year = yearOf(combinations.get(i));
      if (year != null && isOpen(year, lookbackYears)) {
        open.add(i);
      }
    }
    return open;
  }

  /** Indices of the combinations the rule does not cover. */
  static List<Integer> uncoveredIndices(List<Map<String, String>> combinations) {
    List<Integer> uncovered = new ArrayList<Integer>();
    for (int i = 0; i < combinations.size(); i++) {
      if (yearOf(combinations.get(i)) == null) {
        uncovered.add(i);
      }
    }
    return uncovered;
  }

  /**
   * The closed years among {@code combinations}.
   *
   * @param combinations  the expanded combinations
   * @param pending       indices the tracker does not record as complete
   * @param lookbackYears years inside the lookback
   * @return years that are not open and have no pending combination
   */
  static Set<Integer> closedYears(List<Map<String, String>> combinations, Set<Integer> pending,
      Set<Integer> lookbackYears) {
    Set<Integer> closed = new HashSet<Integer>();
    Set<Integer> incomplete = new HashSet<Integer>();
    for (int i = 0; i < combinations.size(); i++) {
      Integer year = yearOf(combinations.get(i));
      if (year == null || isOpen(year, lookbackYears)) {
        continue;
      }
      if (pending.contains(i)) {
        incomplete.add(year);
      } else {
        closed.add(year);
      }
    }
    closed.removeAll(incomplete);
    return closed;
  }

  /** The years having at least one combination the tracker records as complete. */
  static Set<Integer> yearsWithCompleted(List<Map<String, String>> combinations,
      Set<Integer> pending) {
    Set<Integer> years = new HashSet<Integer>();
    for (int i = 0; i < combinations.size(); i++) {
      Integer year = yearOf(combinations.get(i));
      if (year != null && !pending.contains(i)) {
        years.add(year);
      }
    }
    return years;
  }
}
