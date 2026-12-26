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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class UsaSpendingContractsSummaryProviderTest {

  @Test void summarySqlFiltersOneYearAndGroupsByEveryGrainColumn() {
    String sql = UsaSpendingContractsSummaryProvider.summarySql("s3://b/fiscal/c", 2012);
    assertTrue(sql.contains("iceberg_scan('s3://b/fiscal/c', allow_moved_paths=true)"), sql);
    assertTrue(sql.contains("WHERE year = 2012"), sql);
    assertTrue(sql.endsWith("GROUP BY awarding_agency_code, recipient_parent_uei, recipient_uei, "
        + "pop_state_code, pop_county_fips, award_type_code, award_or_idv_flag"), sql);
  }

  @Test void summarySqlEmitsEveryOutputColumnOnce() {
    String sql = UsaSpendingContractsSummaryProvider.summarySql("/t", 2020);
    String select = sql.substring(0, sql.indexOf(" FROM "));
    for (String col : UsaSpendingContractsSummaryProvider.GRAIN) {
      assertEquals(1, count(select, col), col);
    }
    for (String col : UsaSpendingContractsSummaryProvider.LABELS) {
      assertTrue(select.contains("MAX(" + col + ") AS " + col), col);
    }
    assertTrue(select.contains("SUM(federal_action_obligation) AS federal_action_obligation"));
    assertTrue(select.contains("COUNT(*) AS action_count"));
  }

  private static int count(String s, String needle) {
    int n = 0;
    for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + 1)) {
      n++;
    }
    return n;
  }
}
