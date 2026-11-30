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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionType;
import org.apache.calcite.adapter.file.etl.PipelineClock;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Only the quarterly (SQ*) Regional tables are requested for the current year.
 *
 * <p>The resolver is configured without a reference directory, so reaching the line code lookup
 * throws; an empty result means the combination was left out before it.
 */
@Tag("unit")
public class BeaDimensionResolverTest {

  private static final DimensionConfig LINE_CODE = DimensionConfig.builder()
      .name("line_code")
      .type(DimensionType.CUSTOM)
      .build();

  @BeforeEach void pinClock() {
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 11, 30));
  }

  @AfterEach void releaseClock() {
    PipelineClock.clearOverride();
  }

  @Test void annualTablesAreNotRequestedForTheCurrentYear() {
    for (String table : new String[] {"SAINC1", "CAGDP2", "MARPP", "SASUMMARY"}) {
      assertTrue(resolve(table, "2026").isEmpty(), table);
    }
  }

  @Test void quarterlyTablesAreRequestedForTheCurrentYear() {
    for (String table : new String[] {"SQINC1", "SQGDP9"}) {
      assertThrows(IllegalStateException.class, () -> resolve(table, "2026"), table);
    }
  }

  @Test void annualTablesAreRequestedForCompletedYears() {
    assertThrows(IllegalStateException.class, () -> resolve("SAINC1", "2025"));
  }

  @Test void yearIsRequiredContext() {
    assertThrows(IllegalStateException.class, () -> resolve("SQINC1", null));
  }

  private static java.util.List<String> resolve(String tablename, String year) {
    Map<String, String> context = new HashMap<String, String>();
    context.put("tablename", tablename);
    context.put("geo_fips_set", "STATE");
    if (year != null) {
      context.put("year", year);
    }
    return new BeaDimensionResolver().resolve("line_code", LINE_CODE, context, null);
  }
}
