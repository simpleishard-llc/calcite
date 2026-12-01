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
package org.apache.calcite.adapter.govdata.fec;

import org.apache.calcite.adapter.file.etl.RowContext;
import org.apache.calcite.adapter.file.etl.RowTransformer;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Emits each distinct row of the Cal-Access {@code FILERNAME_CD} export once.
 *
 * <p>The export lists many filer records on several lines with every field identical, and carries
 * no line identifier. Rows are compared on every source field as the loaded columns read them:
 * surrounding whitespace is removed, and a blank field or a lone hyphen is absent. Rows
 * differing in any other way are all kept. One instance serves one file, and holds one digest per
 * distinct row.
 */
public class CalAccessFilerRepeatedRowTransformer implements RowTransformer {

  private final Set<ByteBuffer> seen = new HashSet<ByteBuffer>();

  @Override public List<Map<String, Object>> transform(Map<String, Object> row,
      RowContext context) {
    if (!seen.add(ByteBuffer.wrap(digest(row)))) {
      return Collections.emptyList();
    }
    return Collections.singletonList(row);
  }

  private static byte[] digest(Map<String, Object> row) {
    MessageDigest sha256;
    try {
      sha256 = MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is not available", e);
    }
    for (Map.Entry<String, Object> field : new TreeMap<String, Object>(row).entrySet()) {
      if (field.getValue() == null) {
        continue;
      }
      String value = field.getValue().toString().trim();
      if (value.isEmpty() || "-".equals(value)) {
        continue;
      }
      // Length prefixes keep field boundaries unambiguous.
      update(sha256, field.getKey());
      update(sha256, value);
    }
    return sha256.digest();
  }

  private static void update(MessageDigest digest, String text) {
    byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
    digest.update(ByteBuffer.allocate(4).putInt(0, bytes.length).array());
    digest.update(bytes);
  }
}
