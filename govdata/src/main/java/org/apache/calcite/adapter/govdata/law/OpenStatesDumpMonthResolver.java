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
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionResolver;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Resolves the {@code dump_month} dimension to the newest published Open States monthly dump: the
 * current UTC month, or the previous one in the days before the current month's file appears. It
 * always returns exactly one value; the dimension declares {@code singleValued} on that basis.
 */
public class OpenStatesDumpMonthResolver implements DimensionResolver {

  @Override public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    if (!"dump_month".equals(dimensionName)) {
      throw new IllegalStateException(
          "OpenStatesDumpMonthResolver resolves only dump_month, not " + dimensionName);
    }
    YearMonth current = YearMonth.now(ZoneOffset.UTC);
    try {
      for (YearMonth month : new YearMonth[] {current, current.minusMonths(1)}) {
        if (OpenStatesDump.publishedSize(month.toString()) > 0) {
          return Collections.singletonList(month.toString());
        }
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    throw new IllegalStateException("No Open States monthly dump is published for " + current
        + " or the month before it under " + OpenStatesDump.URL_PREFIX);
  }
}
