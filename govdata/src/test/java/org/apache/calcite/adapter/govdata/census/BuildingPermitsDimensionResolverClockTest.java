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
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The resolver's current year is the pipeline's year, on both sides of New Year. */
@Tag("unit")
class BuildingPermitsDimensionResolverClockTest {

  @AfterEach void clearPin() {
    PipelineClock.clearOverride();
  }

  @Test void publishYearsEndAtThePipelineYear() {
    DimensionConfig config = DimensionConfig.builder()
        .name("period_code")
        .start(2030)
        .dataLag(1)
        .build();
    BuildingPermitsDimensionResolver resolver = new BuildingPermitsDimensionResolver();

    PipelineClock.setOverrideForTest(LocalDate.of(2030, 12, 31));
    assertEquals(Collections.singletonList("2912"),
        resolver.resolve("period_code", config, Collections.<String, String>emptyMap(), null));

    PipelineClock.setOverrideForTest(LocalDate.of(2031, 1, 1));
    assertEquals(Arrays.asList("2912", "3012"),
        resolver.resolve("period_code", config, Collections.<String, String>emptyMap(), null));
  }
}
