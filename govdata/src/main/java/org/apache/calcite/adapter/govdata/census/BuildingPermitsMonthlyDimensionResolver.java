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
import org.apache.calcite.adapter.file.etl.PipelineClock;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Resolves the {@code period_code} dimension (YYMM) of the monthly Building Permits Survey files
 * ({@code coYYMMc.txt}, {@code coYYMMy.txt}).
 *
 * <p>Emits every month from January of the {@code start} year through the newest month Census has
 * published. A month's files appear in the following month (the October 2026 files were posted
 * 2026-11-25, September's on 2026-10-27), so the newest published month is the current month minus
 * {@code dataMonthLag} (2), which keeps the request ahead of the publication and never requests a
 * file that does not exist yet.
 */
public class BuildingPermitsMonthlyDimensionResolver implements DimensionResolver {

  @Override public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    List<String> codes = new ArrayList<String>();
    if (!"period_code".equals(dimensionName)) {
      return codes;
    }
    Integer start = config.getStart();
    if (start == null) {
      throw new IllegalStateException(
          "building_permits_monthly: period_code dimension requires a 'start' year");
    }
    Integer lag = config.getDataMonthLag();
    if (lag == null) {
      throw new IllegalStateException(
          "building_permits_monthly: period_code dimension requires 'dataMonthLag'");
    }
    YearMonth newest = YearMonth.from(PipelineClock.today()).minusMonths(lag);
    // Daily mode sets start to the current publish year; in January the newest published month
    // is still in the prior year, so never begin later than the newest month's own year.
    int firstYear = Math.min(start, newest.getYear());
    for (YearMonth ym = YearMonth.of(firstYear, 1); !ym.isAfter(newest); ym = ym.plusMonths(1)) {
      codes.add(String.format("%02d%02d", ym.getYear() % 100, ym.getMonthValue()));
    }
    return codes;
  }
}
