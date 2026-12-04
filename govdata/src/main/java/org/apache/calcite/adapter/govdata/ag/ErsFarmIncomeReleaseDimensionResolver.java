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

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionResolver;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Resolves the {@code release_date} dimension to every release ERS currently lists. */
public class ErsFarmIncomeReleaseDimensionResolver implements DimensionResolver {

  @Override public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    if (!"release_date".equals(dimensionName)) {
      throw new IllegalStateException("ERS: unexpected custom dimension " + dimensionName);
    }
    try {
      return new ArrayList<String>(ErsFarmIncomeReleaseIndex.fetch().keySet());
    } catch (IOException e) {
      throw new IllegalStateException("ERS: cannot list releases: " + e.getMessage(), e);
    }
  }
}
