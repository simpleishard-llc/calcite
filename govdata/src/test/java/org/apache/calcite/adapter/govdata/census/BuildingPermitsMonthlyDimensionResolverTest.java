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
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.PipelineClock;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The monthly permit periods run to last month, and keep December until it has been posted. */
@Tag("unit")
class BuildingPermitsMonthlyDimensionResolverTest {

  @AfterEach void clearPin() {
    PipelineClock.clearOverride();
  }

  private static List<String> resolve(LocalDate today, int start) {
    PipelineClock.setOverrideForTest(today);
    DimensionConfig config = DimensionConfig.builder()
        .name("period_code")
        .start(start)
        .dataMonthLag(1)
        .build();
    return new BuildingPermitsMonthlyDimensionResolver()
        .resolve("period_code", config, Collections.<String, String>emptyMap(), null);
  }

  @Test void requestsThroughLastMonth() {
    List<String> codes = resolve(LocalDate.of(2026, 12, 31), 2026);
    assertEquals("2601", codes.get(0));
    assertEquals("2611", codes.get(codes.size() - 1));
    assertEquals(11, codes.size());
  }

  @Test void januaryCoversThePriorYear() {
    List<String> codes = resolve(LocalDate.of(2027, 1, 1), 2027);
    assertEquals("2601", codes.get(0));
    assertEquals("2612", codes.get(codes.size() - 1));
  }

  @Test void februaryStillRequestsDecember() {
    List<String> codes = resolve(LocalDate.of(2027, 2, 1), 2027);
    assertEquals("2601", codes.get(0));
    assertEquals("2701", codes.get(codes.size() - 1));
    assertEquals(13, codes.size());
  }

  @Test void marchStartsAtThePipelineYear() {
    List<String> codes = resolve(LocalDate.of(2027, 3, 1), 2027);
    assertEquals("2701", codes.get(0));
    assertEquals("2702", codes.get(codes.size() - 1));
  }
}
