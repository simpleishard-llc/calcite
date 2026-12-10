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
package org.apache.calcite.adapter.govdata.housing;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionResolver;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Resolves the {@code soc_file} dimension: the Census Survey of Construction microdata file
 * name for the year in context. Names carry a two-digit data year and change format
 * ({@code socYY.zip} holding an .xls through data year 2019, {@code socYY.xlsx} from 2020),
 * which a URL template cannot express.
 */
public class SocMicrodataFileResolver implements DimensionResolver {

  /** Matches the {@code dataLag} of the table's year dimension. */
  private static final int PUBLICATION_LAG_YEARS = 1;
  private static final int FIRST_XLSX_DATA_YEAR = 2020;

  @Override public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    if (!"soc_file".equals(dimensionName)) {
      return Collections.emptyList();
    }
    String year = context.get("year");
    if (year == null) {
      throw new IllegalStateException("soc_file needs the year dimension before it");
    }
    return Collections.singletonList(
        fileName(Integer.parseInt(year) - PUBLICATION_LAG_YEARS));
  }

  static String fileName(int dataYear) {
    return String.format(Locale.ROOT, "soc%02d.%s", dataYear % 100,
        dataYear >= FIRST_XLSX_DATA_YEAR ? "xlsx" : "zip");
  }
}
