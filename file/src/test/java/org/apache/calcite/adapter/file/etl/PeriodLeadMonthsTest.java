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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verifies {@code periodLeadMonths}: a year range whose newest label runs ahead of the calendar,
 * as with a fiscal year published before October of the preceding calendar year.
 */
@Tag("unit")
@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock(PipelineClockTest.CLOCK_LOCK)
public class PeriodLeadMonthsTest {

  @AfterEach void unpin() {
    PipelineClock.clearOverride();
  }

  private static DimensionConfig yearRange(Object... extra) {
    Map<String, Object> m = new LinkedHashMap<String, Object>();
    m.put("name", "year");
    m.put("type", "yearRange");
    m.put("start", 2024);
    m.put("end", "current");
    for (int i = 0; i < extra.length; i += 2) {
      m.put(String.valueOf(extra[i]), extra[i + 1]);
    }
    return DimensionConfig.fromMap("year", m);
  }

  private static List<String> years(DimensionConfig year) {
    Map<String, DimensionConfig> dims = new LinkedHashMap<String, DimensionConfig>();
    dims.put("year", year);
    List<String> out = new ArrayList<String>();
    for (Map<String, String> c : new DimensionIterator().expand(dims)) {
      out.add(c.get("year"));
    }
    return out;
  }

  @Test void nextLabelOpensWhenTheLeadReachesIntoIt() {
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 9, 30));
    assertEquals("2026", years(yearRange("periodLeadMonths", 3)).get(0));
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 10, 1));
    assertEquals("2027", years(yearRange("periodLeadMonths", 3)).get(0));
    PipelineClock.setOverrideForTest(LocalDate.of(2027, 1, 15));
    assertEquals("2027", years(yearRange("periodLeadMonths", 3)).get(0));
  }

  @Test void explicitEndStillCapsTheRange() {
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 12, 3));
    assertEquals("2025", years(yearRange("periodLeadMonths", 3, "end", 2025)).get(0));
  }

  @Test void labelAheadOfTheClockSurvivesAStartAtTheCurrentYear() {
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 12, 3));
    assertEquals(java.util.Arrays.asList("2027", "2026"),
        years(yearRange("periodLeadMonths", 3, "start", 2026)));
  }

  @Test void leadIsRefusedWithALagOrOutOfRange() {
    assertThrows(IllegalArgumentException.class,
        () -> yearRange("periodLeadMonths", 3, "dataLag", 1));
    assertThrows(IllegalArgumentException.class,
        () -> yearRange("periodLeadMonths", 3, "dataMonthLag", 2));
    assertThrows(IllegalArgumentException.class, () -> yearRange("periodLeadMonths", 0));
    assertThrows(IllegalArgumentException.class, () -> yearRange("periodLeadMonths", 36));
  }

  @Test void leadOfTwoYearsReachesTwoLabelsAheadAllYear() {
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 1, 15));
    assertEquals(java.util.Arrays.asList("2028", "2027", "2026"),
        years(yearRange("periodLeadMonths", 24, "start", 2026, "end", null)));
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 12, 9));
    assertEquals("2028", years(yearRange("periodLeadMonths", 24, "start", 2026, "end", null)).get(0));
  }
}
