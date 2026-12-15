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
package org.apache.calcite.adapter.govdata.edu;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * IPEDS Fall Enrollment part D (EF{year}D): fall-to-fall retention of first-time
 * degree/certificate-seeking undergraduates, full-time and part-time, one row per UNITID.
 */
public class IpedsRetentionResponseTransformer extends IpedsBulkCsvTransformer {

  private static final Map<String, String> COLUMN_MAP;

  static {
    Map<String, String> m = new HashMap<String, String>();
    m.put("UNITID", "unitid");
    m.put("RRFTCT", "ft_cohort_initial");
    m.put("RRFTEX", "ft_cohort_exclusions");
    m.put("RRFTCTA", "ft_cohort_adjusted");
    m.put("RET_NMF", "ft_retained");
    m.put("RET_PCF", "ft_retention_rate");
    m.put("RRPTCT", "pt_cohort_initial");
    m.put("RRPTEX", "pt_cohort_exclusions");
    m.put("RRPTCTA", "pt_cohort_adjusted");
    m.put("RET_NMP", "pt_retained");
    m.put("RET_PCP", "pt_retention_rate");
    COLUMN_MAP = Collections.unmodifiableMap(m);
  }

  @Override String csvBaseName(String effectiveYear) {
    return "ef" + effectiveYear + "d";
  }

  @Override Map<String, String> columnMap() {
    return COLUMN_MAP;
  }

  @Override void derive(Map<String, Object> row) {
    // All measures come straight from the file; nothing to derive.
  }
}
