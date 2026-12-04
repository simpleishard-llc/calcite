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
package org.apache.calcite.adapter.govdata.ag;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Transformer for the monthly NASS Fats and Oils series (table nass_fats_oils).
 *
 * <p>One QuickStats request carries every commodity and statistic category of the
 * program, so the cross product also returns series of other NASS programs. Those
 * are dropped here:
 * <ul>
 *   <li>SOYBEANS, CANOLA and COTTON: only CRUSHED rows (cotton ginning production
 *       and cotton fiber stocks are other programs).</li>
 *   <li>MILLFEED: only the SOYBEAN class (wheat and rye millfeed belong to flour
 *       milling and are quarterly).</li>
 * </ul>
 *
 * <p>Adds {@code month} (1-12) from {@code begin_code}. A kept record that does not
 * cover exactly one month is an error.
 */
public class NassFatsOilsTransformer extends NassQuickStatsTransformer {

  @Override protected boolean includes(JsonNode record) {
    String commodity = getTextValue(record, "commodity_desc");
    if ("SOYBEANS".equals(commodity) || "CANOLA".equals(commodity)
        || "COTTON".equals(commodity)) {
      return "CRUSHED".equals(getTextValue(record, "statisticcat_desc"));
    }
    if ("MILLFEED".equals(commodity)) {
      return "SOYBEAN".equals(getTextValue(record, "class_desc"));
    }
    return true;
  }

  @Override protected void enrich(JsonNode record, ObjectNode result) {
    String begin = getTextValue(record, "begin_code");
    String end = getTextValue(record, "end_code");
    if (begin == null || !begin.equals(end) || !begin.matches("0[1-9]|1[0-2]")) {
      throw new IllegalStateException("NASS Fats and Oils record is not a single month: "
          + "short_desc=" + getTextValue(record, "short_desc")
          + " begin_code=" + begin + " end_code=" + end);
    }
    result.put("month", Integer.parseInt(begin));
  }
}
