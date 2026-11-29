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

import org.apache.calcite.adapter.file.etl.RowContext;
import org.apache.calcite.adapter.file.etl.RowTransformer;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Emits each (state, ZIP, AGI class) row of an IRS SOI {@code zpallagi.csv} once.
 *
 * <p>Some annual files list a row twice with identical values (tax year 2012 does). The repeat
 * is dropped. Two rows sharing the key with different values are a source the table's key cannot
 * represent, so the load fails. One instance serves one file.
 */
public class SoiZipRepeatedRowTransformer implements RowTransformer {

  /** Row key to the full row, rendered with case-insensitively ordered field names. */
  private final Map<String, String> seen = new HashMap<String, String>();

  @Override public List<Map<String, Object>> transform(Map<String, Object> row,
      RowContext context) {
    // The header case of the key fields differs between annual files.
    Map<String, Object> fields = new TreeMap<String, Object>(String.CASE_INSENSITIVE_ORDER);
    fields.putAll(row);
    String key = required(fields, "STATEFIPS") + '|' + required(fields, "zipcode") + '|'
        + required(fields, "agi_stub");
    String rendered = fields.toString();
    String previous = seen.put(key, rendered);
    if (previous == null) {
      return Collections.singletonList(row);
    }
    if (previous.equals(rendered)) {
      return Collections.emptyList();
    }
    throw new IllegalStateException("zpallagi.csv lists (STATEFIPS|zipcode|agi_stub) " + key
        + " twice with different values");
  }

  private static String required(Map<String, Object> fields, String name) {
    Object value = fields.get(name);
    if (value == null) {
      throw new IllegalStateException("zpallagi.csv row has no " + name + " field: "
          + fields.keySet());
    }
    return value.toString();
  }
}
