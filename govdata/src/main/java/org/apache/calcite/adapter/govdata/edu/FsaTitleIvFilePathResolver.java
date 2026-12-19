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
 * Resolves the {@code file_path} dimension: the path, under
 * {@code studentaid.gov/sites/default/files}, of the Direct Loan volume-by-school workbook for an
 * award year (its starting calendar year, the {@code year} dimension) and quarter.
 *
 * <p>FSA's publication has two naming styles in two directories (listed on
 * studentaid.gov/data-center/student/title-iv, 2026-12-18): {@code DL_Dashboard_AY2013_2014_Q4.xls}
 * at the root through award year 2013-14, the same name under {@code fsawg/datacenter/library}
 * through 2017-18, and {@code dl-dashboard-ay2018-2019-q4.xls} there from 2018-19.
 */
public class FsaTitleIvFilePathResolver implements DimensionResolver {

  private static final String LIBRARY = "fsawg/datacenter/library/";

  @Override public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    if (!"file_path".equals(dimensionName)) {
      throw new IllegalArgumentException("Unsupported FSA dimension " + dimensionName);
    }
    String year = context.get("year");
    String quarter = context.get("quarter");
    if (year == null || quarter == null) {
      throw new IllegalStateException("file_path needs preceding year and quarter dimensions");
    }
    return Collections.singletonList(path(Integer.parseInt(year), Integer.parseInt(quarter)));
  }

  static String path(int year, int quarter) {
    if (year >= 2018) {
      return LIBRARY + "dl-dashboard-ay" + year + "-" + (year + 1) + "-q" + quarter + ".xls";
    }
    String name = "DL_Dashboard_AY" + year + "_" + (year + 1) + "_Q" + quarter + ".xls";
    return year >= 2014 ? LIBRARY + name : name;
  }
}
