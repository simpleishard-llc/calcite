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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.RowContext;
import org.apache.calcite.adapter.file.etl.RowTransformer;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Drops rows of HRSA's HPSA designation files that repeat an earlier row in every field.
 *
 * <p>The {@code BCD_HPSA_FCT_DET_*.csv} files carry about 100 such repeats among 149,000 rows
 * (observed 2026-12-07). Rows that differ in any field are kept. One instance serves one file,
 * and holds a digest per distinct row rather than the row itself.
 */
public class HrsaHpsaExactDuplicateTransformer implements RowTransformer {

  private final Set<String> seen = new HashSet<String>();

  @Override public List<Map<String, Object>> transform(Map<String, Object> row,
      RowContext context) {
    if (!seen.add(digest(row))) {
      return Collections.emptyList();
    }
    return Collections.singletonList(row);
  }

  private static String digest(Map<String, Object> row) {
    try {
      MessageDigest sha = MessageDigest.getInstance("SHA-256");
      byte[] bytes = new TreeMap<String, Object>(row).toString().getBytes(StandardCharsets.UTF_8);
      return Base64.getEncoder().encodeToString(sha.digest(bytes));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is not available", e);
    }
  }
}
