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
package org.apache.calcite.adapter.govdata.ref;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionResolver;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Resolves the {@code week} dimension of the {@code ref.wikidata_*} tables to the date of the
 * newest complete dump in the staging directory (the dimension's {@code dumpDir} property).
 *
 * <p>{@code week} is a calendar-period dimension, so the pipeline tracks completion per value: each
 * weekly dump is loaded once, and a later run with no newer dump does nothing.
 */
public class WikidataDumpDimensionResolver implements DimensionResolver {

  @Override public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    if (!"week".equals(dimensionName)) {
      throw new IllegalStateException("Unexpected Wikidata dimension: " + dimensionName);
    }
    return Collections.singletonList(
        WikidataDumps.newestDate(WikidataDumps.directory(config.getProperties().get("dumpDir"))));
  }
}
