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
package org.apache.calcite.adapter.govdata.geo;

import org.apache.calcite.adapter.file.etl.RowContext;
import org.apache.calcite.adapter.file.etl.RowTransformer;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Aligns the newest ACS B25034 (year structure built) bins to one meaning across vintages.
 *
 * <p>Lines 002 and 003 are "2020 or later" and "2010 to 2019" from vintage 2021. Up to
 * vintage 2020 the same variable codes are "2014 or later" and "2010 to 2013", so:
 * <ul>
 *   <li>line 002 ("2020 or later") is null: no published line isolates it</li>
 *   <li>line 003 ("2010 to 2019") is the sum of both lines up to vintage 2019, where nothing
 *       built after 2019 can be reported, with the margin of error combined as the root sum of
 *       squares (the Census Bureau approximation for a sum of estimates)</li>
 *   <li>line 003 is null in vintage 2020, whose newest bin also holds units built in 2020</li>
 * </ul>
 * Lines 001 and 004 to 011 keep one definition in every vintage and pass through.
 */
public class AcsYearBuiltBinTransformer implements RowTransformer {

  /** First vintage whose lines 002 and 003 match the column definitions. */
  private static final int FIRST_DECADE_BIN_VINTAGE = 2021;

  /** Last vintage whose two newest bins together cover exactly 2010 to 2019. */
  private static final int LAST_SUMMABLE_VINTAGE = 2019;

  private static final String NEWEST_ESTIMATE = "B25034_002E";
  private static final String NEWEST_MOE = "B25034_002M";
  private static final String SECOND_ESTIMATE = "B25034_003E";
  private static final String SECOND_MOE = "B25034_003M";

  @Override public List<Map<String, Object>> transform(Map<String, Object> row,
      RowContext context) {
    String effectiveYear = context.getDimensionValues().get("effective_year");
    if (effectiveYear == null) {
      throw new IllegalStateException(
          "B25034 bins depend on the ACS vintage, but the batch has no effective_year: "
              + context.getDimensionValues());
    }
    int vintage = Integer.parseInt(effectiveYear);
    if (vintage >= FIRST_DECADE_BIN_VINTAGE) {
      return Collections.singletonList(row);
    }
    for (String variable : new String[] {
        NEWEST_ESTIMATE, NEWEST_MOE, SECOND_ESTIMATE, SECOND_MOE}) {
      if (!row.containsKey(variable)) {
        throw new IllegalStateException(
            "B25034 row for vintage " + vintage + " lacks " + variable + ": " + row.keySet());
      }
    }
    String estimate = null;
    String moe = null;
    if (vintage <= LAST_SUMMABLE_VINTAGE) {
      Long newest = published(row.get(NEWEST_ESTIMATE));
      Long second = published(row.get(SECOND_ESTIMATE));
      if (newest != null && second != null) {
        estimate = Long.toString(newest + second);
      }
      Long newestMoe = published(row.get(NEWEST_MOE));
      Long secondMoe = published(row.get(SECOND_MOE));
      if (newestMoe != null && secondMoe != null) {
        moe = Long.toString(Math.round(Math.hypot(newestMoe, secondMoe)));
      }
    }
    row.put(NEWEST_ESTIMATE, null);
    row.put(NEWEST_MOE, null);
    row.put(SECOND_ESTIMATE, estimate);
    row.put(SECOND_MOE, moe);
    return Collections.singletonList(row);
  }

  /** Returns the published value, or null for an absent value or a negative Census sentinel. */
  private static Long published(Object value) {
    if (value == null) {
      return null;
    }
    long number = Long.parseLong(value.toString());
    return number < 0 ? null : number;
  }
}
