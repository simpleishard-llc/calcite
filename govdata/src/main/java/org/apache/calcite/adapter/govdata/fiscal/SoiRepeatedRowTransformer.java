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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Emits each keyed row of an IRS SOI annual income CSV once.
 *
 * <p>Some annual files list a row twice with identical values. The repeat is dropped. Two rows
 * sharing the key with different values are a source the table's key cannot represent, so the
 * load fails. One instance serves one file, and holds one digest per distinct key.
 */
public abstract class SoiRepeatedRowTransformer implements RowTransformer {

  private final String fileName;
  private final String[] keyFields;

  /** Row key to the digest of the full row, rendered with case-insensitively ordered names. */
  private final Map<String, byte[]> seen = new HashMap<String, byte[]>();

  /**
   * @param fileName source file family, named in failure messages
   * @param keyFields source fields identifying a row, matched without regard to case
   */
  protected SoiRepeatedRowTransformer(String fileName, String... keyFields) {
    this.fileName = fileName;
    this.keyFields = keyFields.clone();
  }

  @Override public List<Map<String, Object>> transform(Map<String, Object> row,
      RowContext context) {
    // The header case of the key fields differs between annual files.
    Map<String, Object> fields = new TreeMap<String, Object>(String.CASE_INSENSITIVE_ORDER);
    fields.putAll(row);
    StringBuilder key = new StringBuilder();
    for (String name : keyFields) {
      if (key.length() > 0) {
        key.append('|');
      }
      key.append(required(fields, name));
    }
    byte[] digest = sha256(fields.toString());
    byte[] previous = seen.put(key.toString(), digest);
    if (previous == null) {
      return Collections.singletonList(row);
    }
    if (Arrays.equals(previous, digest)) {
      return Collections.emptyList();
    }
    throw new IllegalStateException(fileName + " lists " + Arrays.toString(keyFields) + " = "
        + key + " twice with different values");
  }

  private String required(Map<String, Object> fields, String name) {
    Object value = fields.get(name);
    if (value == null) {
      throw new IllegalStateException(fileName + " row has no " + name + " field: "
          + fields.keySet());
    }
    return value.toString();
  }

  private static byte[] sha256(String text) {
    try {
      return MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is not available", e);
    }
  }
}
