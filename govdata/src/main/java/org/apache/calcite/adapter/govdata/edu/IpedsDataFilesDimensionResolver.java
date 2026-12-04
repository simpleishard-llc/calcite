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
package org.apache.calcite.adapter.govdata.edu;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionResolver;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Resolves the {@code ipeds_dir} dimension: the NCES directory that holds the bulk ZIP for the
 * vintage year ({@code year - dataLag}).
 *
 * <p>NCES publishes vintages from 2023 on under {@code complete-data-files}, including later
 * revisions ({@code _rv}) and releases newer than 2023. Earlier vintages exist only under
 * {@code datacenter/data}, whose copy of 2023 is the unrevised provisional file.
 */
public class IpedsDataFilesDimensionResolver implements DimensionResolver {

  static final int FIRST_COMPLETE_DATA_FILES_VINTAGE = 2023;

  @Override public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    if (!"ipeds_dir".equals(dimensionName)) {
      throw new IllegalArgumentException("Unsupported IPEDS dimension " + dimensionName);
    }
    String yearStr = context.get("year");
    if (yearStr == null || config.getDataLag() == null) {
      throw new IllegalStateException(
          "ipeds_dir needs a preceding year dimension and its own dataLag");
    }
    int vintage = Integer.parseInt(yearStr) - config.getDataLag();
    return Collections.singletonList(vintage >= FIRST_COMPLETE_DATA_FILES_VINTAGE
        ? "complete-data-files" : "datacenter/data");
  }
}
