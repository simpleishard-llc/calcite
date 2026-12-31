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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link PeriodMarkerScope}. */
@Tag("unit")
class PeriodMarkerScopeTest {

  private static Map<String, String> combo(String... keyValues) {
    Map<String, String> combo = new LinkedHashMap<String, String>();
    for (int i = 0; i < keyValues.length; i += 2) {
      combo.put(keyValues[i], keyValues[i + 1]);
    }
    return combo;
  }

  /** A tracker keeps only the value of a one-dimension combination. */
  @Test void coversAOneDimensionCombinationRecordedByValueAlone() {
    List<Map<String, String>> combinations = new ArrayList<Map<String, String>>();
    combinations.add(combo("year", "2020"));
    combinations.add(combo("year", "2021"));

    PeriodMarkerScope scope = new PeriodMarkerScope(combinations,
        Collections.singleton(combo("source_key", "2020")));

    assertTrue(scope.covers(combo("year", "2020")));
    assertFalse(scope.covers(combo("year", "2021")));
  }

  /** The period is compared even when a run covers a single one. */
  @Test void aResultFromAnotherYearDoesNotCoverASingleYearRun() {
    List<Map<String, String>> combinations = new ArrayList<Map<String, String>>();
    combinations.add(combo("series", "A", "year", "2006"));
    combinations.add(combo("series", "B", "year", "2006"));

    PeriodMarkerScope scope = new PeriodMarkerScope(combinations,
        Collections.singleton(combo("series", "A", "year", "2023")));

    assertFalse(scope.covers(combo("series", "A", "year", "2006")));
  }
}
