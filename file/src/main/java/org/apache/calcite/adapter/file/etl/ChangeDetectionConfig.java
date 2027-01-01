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
package org.apache.calcite.adapter.file.etl;

import java.util.Map;

/** The {@code changeDetection:} block of a table: its detector and the oldest a load may get. */
final class ChangeDetectionConfig {

  private final String detectorClass;
  private final Integer fullReloadDays;

  private ChangeDetectionConfig(String detectorClass, Integer fullReloadDays) {
    this.detectorClass = detectorClass;
    this.fullReloadDays = fullReloadDays;
  }

  /** Parses the block, failing the load on anything it cannot honour. */
  static ChangeDetectionConfig fromMap(String tableName, Map<String, Object> map) {
    Object detector = map.get("detector");
    if (!(detector instanceof String) || ((String) detector).trim().isEmpty()) {
      throw new IllegalArgumentException("Pipeline '" + tableName
          + "': changeDetection.detector must name a PartitionChangeDetector class");
    }
    Object days = map.get("fullReloadDays");
    if (days != null && (!(days instanceof Integer) || (Integer) days < 1)) {
      throw new IllegalArgumentException("Pipeline '" + tableName
          + "': changeDetection.fullReloadDays must be a positive integer, got '" + days + "'");
    }
    return new ChangeDetectionConfig(((String) detector).trim(), (Integer) days);
  }

  Integer getFullReloadDays() {
    return fullReloadDays;
  }

  PartitionChangeDetector createDetector() {
    try {
      Class<?> clazz = Class.forName(detectorClass);
      if (!PartitionChangeDetector.class.isAssignableFrom(clazz)) {
        throw new IllegalArgumentException(
            "Class " + detectorClass + " does not implement PartitionChangeDetector");
      }
      return (PartitionChangeDetector) clazz.getDeclaredConstructor().newInstance();
    } catch (ReflectiveOperationException e) {
      throw new IllegalArgumentException(
          "Failed to instantiate PartitionChangeDetector: " + detectorClass, e);
    }
  }
}
