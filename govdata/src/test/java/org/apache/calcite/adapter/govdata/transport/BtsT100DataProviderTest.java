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
package org.apache.calcite.adapter.govdata.transport;

import org.apache.calcite.adapter.file.etl.PipelineClock;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Raw-cache keying of the open year for {@link BtsT100DataProvider}. */
@Tag("unit")
class BtsT100DataProviderTest {

  @AfterEach void reset() {
    PipelineClock.clearOverride();
  }

  @Test void openYearKeyedByMonth() {
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 12, 21));
    assertEquals("&asof=2026-12", BtsT100DataProvider.openYearCacheSuffix("2026"));
    assertEquals("", BtsT100DataProvider.openYearCacheSuffix("2025"));
  }

  @Test void priorYearStaysOpenUntilApril() {
    PipelineClock.setOverrideForTest(LocalDate.of(2027, 2, 10));
    assertEquals("&asof=2027-02", BtsT100DataProvider.openYearCacheSuffix("2026"));
    PipelineClock.setOverrideForTest(LocalDate.of(2027, 4, 10));
    assertEquals("", BtsT100DataProvider.openYearCacheSuffix("2026"));
  }
}
