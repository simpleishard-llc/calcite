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

import org.apache.calcite.adapter.file.etl.RowContext;
import org.apache.calcite.adapter.file.etl.RowTransformer;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Adds the FARS data year to each row as {@code DATA_YEAR}.
 *
 * <p>The FARS vehicle file carries no year column, and the meaning of some codes (the travel
 * speed sentinels) depends on it. Column expressions cannot reference a dimension value inside
 * a larger expression, so the year is attached to the row.
 */
public class FarsDataYearTransformer implements RowTransformer {

  @Override public List<Map<String, Object>> transform(Map<String, Object> row, RowContext context) {
    String year = context.getDimensionValues().get("effective_year");
    if (year == null) {
      throw new IllegalStateException("FARS rows need the effective_year dimension value");
    }
    row.put("DATA_YEAR", year);
    return Collections.singletonList(row);
  }
}
