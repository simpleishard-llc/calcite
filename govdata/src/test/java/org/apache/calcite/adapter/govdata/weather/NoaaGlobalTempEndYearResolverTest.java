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
package org.apache.calcite.adapter.govdata.weather;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("unit")
class NoaaGlobalTempEndYearResolverTest {

  /** A probe answering {@code current} for 2027 and {@code previous} for 2026. */
  private static NoaaGlobalTempEndYearResolver.StatusProbe probe(final int current,
      final int previous) {
    return new NoaaGlobalTempEndYearResolver.StatusProbe() {
      @Override public int status(int endYear) {
        return endYear == 2027 ? current : previous;
      }
    };
  }

  @Test void usesCurrentYearOncePublished() {
    assertEquals(2027,
        NoaaGlobalTempEndYearResolver.newestPublishedYear(2027, probe(200, 200)));
  }

  @Test void usesPreviousYearBeforeFirstMonthIsPublished() {
    assertEquals(2026,
        NoaaGlobalTempEndYearResolver.newestPublishedYear(2027, probe(404, 200)));
  }

  @Test void serverErrorIsNotTreatedAsUnpublished() {
    assertThrows(IllegalStateException.class,
        () -> NoaaGlobalTempEndYearResolver.newestPublishedYear(2027, probe(503, 200)));
  }

  @Test void bothYearsMissingIsAnError() {
    assertThrows(IllegalStateException.class,
        () -> NoaaGlobalTempEndYearResolver.newestPublishedYear(2027, probe(404, 404)));
  }
}
