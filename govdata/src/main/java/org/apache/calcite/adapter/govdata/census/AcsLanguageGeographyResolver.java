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
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionResolver;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Supplies the {@code geo_for} companion dimension of the B16001 language tables and of
 * {@code acs1_housing_vacancy}: the Census API
 * {@code for=} geography name behind each {@code geography} partition value ({@code metro} is
 * "metropolitan statistical area/micropolitan statistical area", already URL-encoded).
 *
 * <p>The 5-year B16001 table carries county and metro estimates only through vintage 2015; from
 * vintage 2016 the API returns every cell null at those two levels, so no request is generated.
 *
 * <p>The {@code geo_for} dimension must declare the same {@code dataLag} as the {@code year}
 * dimension, and {@code type}, {@code year} and {@code geography} must be declared before it.
 */
public class AcsLanguageGeographyResolver implements DimensionResolver {

  static final String METRO_FOR =
      "metropolitan%20statistical%20area/micropolitan%20statistical%20area";
  private static final String FIVE_YEAR_TYPE = "acs";
  private static final int LAST_5_YEAR_SUB_STATE_VINTAGE = 2015;

  @Override public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    if (!"geo_for".equals(dimensionName)) {
      throw new IllegalStateException("Unexpected custom dimension: " + dimensionName);
    }
    String type = required(context, "type");
    String geography = required(context, "geography");
    int dataLag = config.getDataLag() != null ? config.getDataLag() : 0;
    int vintage = Integer.parseInt(required(context, "year")) - dataLag;

    boolean subState = "county".equals(geography) || "metro".equals(geography);
    if (FIVE_YEAR_TYPE.equals(type) && subState && vintage > LAST_5_YEAR_SUB_STATE_VINTAGE) {
      return Collections.emptyList();
    }
    return Collections.singletonList("metro".equals(geography) ? METRO_FOR : geography);
  }

  private static String required(Map<String, String> context, String name) {
    String value = context.get(name);
    if (value == null) {
      throw new IllegalStateException("geo_for needs dimension '" + name + "' declared before it");
    }
    return value;
  }
}
