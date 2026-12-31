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

import org.apache.calcite.adapter.file.partition.IncrementalTracker;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Which combinations a period's completion marker stands for.
 *
 * <p>A period marker is keyed on the period alone, so it cannot say which dimension values existed
 * when it was written. It stands for a combination only when the tracker holds a result for the same
 * period and the same value of every dimension that takes several values in this run. A value added
 * to such a dimension afterwards (a new series, say) has no result and is therefore loaded.
 *
 * <p>A dimension with one value in the run is not compared, so a value that is re-stamped on every
 * run (a refresh month) does not make a completed period look unloaded.
 */
final class PeriodMarkerScope {

  /** Key under which a tracker returns a one-dimension combination, whose name it does not keep. */
  private static final String BARE_KEY = "source_key";

  private final Set<String> comparedKeys;
  private final Set<Map<String, String>> results = new HashSet<Map<String, String>>();

  /**
   * @param combinations every combination of this run
   * @param recorded     combinations the tracker holds a result for
   */
  PeriodMarkerScope(List<Map<String, String>> combinations, Set<Map<String, String>> recorded) {
    this.comparedKeys = comparedKeys(combinations);
    Map<String, String> first = combinations.get(0);
    for (Map<String, String> record : recorded) {
      if (first.size() == 1 && record.size() == 1 && record.containsKey(BARE_KEY)) {
        Map<String, String> named = new LinkedHashMap<String, String>();
        named.put(first.keySet().iterator().next(), record.get(BARE_KEY));
        results.add(project(named));
      } else {
        results.add(project(record));
      }
    }
  }

  /** Whether the period marker stands for {@code combo}. */
  boolean covers(Map<String, String> combo) {
    return results.contains(project(combo));
  }

  private static Set<String> comparedKeys(List<Map<String, String>> combinations) {
    Map<String, String> firstValues = new LinkedHashMap<String, String>();
    Set<String> keys = new LinkedHashSet<String>();
    for (Map<String, String> combo : combinations) {
      for (Map.Entry<String, String> entry : combo.entrySet()) {
        String seen = firstValues.get(entry.getKey());
        if (seen == null) {
          firstValues.put(entry.getKey(), entry.getValue());
        } else if (!seen.equals(entry.getValue())) {
          keys.add(entry.getKey());
        }
      }
    }
    List<String> periodSlots = new ArrayList<String>(IncrementalTracker.PERIOD_SLOTS);
    periodSlots.retainAll(firstValues.keySet());
    keys.addAll(periodSlots);
    return keys;
  }

  private Map<String, String> project(Map<String, String> combo) {
    Map<String, String> projected = new LinkedHashMap<String, String>();
    for (String key : comparedKeys) {
      projected.put(key, combo.get(key));
    }
    return projected;
  }
}
