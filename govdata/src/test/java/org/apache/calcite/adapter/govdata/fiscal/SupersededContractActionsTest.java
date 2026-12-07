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
package org.apache.calcite.adapter.govdata.fiscal;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("unit")
class SupersededContractActionsTest {

  private static Map<String, Object> row(String key, String award, String mod, double amount,
      String modified) {
    Map<String, Object> r = new LinkedHashMap<String, Object>();
    r.put("contract_transaction_unique_key", key);
    r.put("contract_award_unique_key", award);
    r.put("modification_number", mod);
    r.put("action_date", "2024-06-28");
    r.put("federal_action_obligation", amount);
    r.put("last_modified_date", modified);
    return r;
  }

  private static List<String> kept(List<Map<String, Object>> rows) {
    SupersededContractActions actions = new SupersededContractActions();
    for (Map<String, Object> r : rows) {
      actions.observe(r);
    }
    List<String> keys = new ArrayList<String>();
    for (Iterator<Map<String, Object>> it = actions.current(rows.iterator()); it.hasNext();) {
      keys.add((String) it.next().get("contract_transaction_unique_key"));
    }
    return keys;
  }

  @Test void dropsTheCopyModifiedOnAnEarlierDayWhicheverComesFirst() {
    assertEquals(Arrays.asList("A_16", "A_14"),
        kept(
            Arrays.asList(
                row("A_16", "A", "0", 100, "2026-11-04 10:11:48+00"),
                row("A_1", "A", "0", 100, "2026-02-24 12:37:30+00"),
                row("A_2", "A", "0", 60, "2024-11-06 13:48:15+00"),
                row("A_14", "A", "0", 60, "2026-11-04 10:11:48+00"))));
  }

  @Test void keepsEqualActionsOfOneSubmissionDay() {
    assertEquals(Arrays.asList("B_1", "B_2"),
        kept(
            Arrays.asList(
                row("B_1", "B", "P1", 0, "2024-04-30 14:12:09+00"),
                row("B_2", "B", "P1", 0, "2024-04-30 14:12:29+00"))));
  }

  @Test void keepsRowsThatDifferInAwardModificationOrAmount() {
    assertEquals(Arrays.asList("C", "D", "E", "F"),
        kept(
            Arrays.asList(
                row("C", "C", "0", 5, "2024-01-01 00:00:00+00"),
                row("D", "D", "0", 5, "2025-01-01 00:00:00+00"),
                row("E", "C", "P1", 5, "2025-01-01 00:00:00+00"),
                row("F", "C", "0", 6, "2025-01-01 00:00:00+00"))));
  }

  @Test void indexSurvivesGrowth() {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (int i = 0; i < 100000; i++) {
      rows.add(row("old" + i, "G" + i, "0", 1, "2024-01-01 00:00:00+00"));
      rows.add(row("new" + i, "G" + i, "0", 1, "2025-01-01 00:00:00+00"));
    }
    List<String> keys = kept(rows);
    assertEquals(100000, keys.size());
    assertEquals("new99999", keys.get(99999));
  }

  @Test void failsOnARowWithoutAModificationTimestamp() {
    assertThrows(IllegalStateException.class,
        () -> new SupersededContractActions().observe(row("H", "H", "0", 1, null)));
  }
}
