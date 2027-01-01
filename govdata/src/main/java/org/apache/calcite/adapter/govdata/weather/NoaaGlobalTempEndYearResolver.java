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
package org.apache.calcite.adapter.govdata.weather;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionResolver;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Resolves the {@code end_year} dimension of the NCEI Climate at a Glance global series.
 *
 * <p>NCEI serves a {@code 1850-<year>} file only once it holds data for {@code <year>}, and a
 * file ending in an earlier year stops at that December. The newest end year is therefore the
 * current year once its first month is published, and the previous year until then. The
 * {@code currentYear} dimension property supplies the current year.
 */
public class NoaaGlobalTempEndYearResolver implements DimensionResolver {

  private static final String URL_FORMAT =
      "https://www.ncei.noaa.gov/access/monitoring/climate-at-a-glance/global/time-series"
          + "/globe/land_ocean/1/0/1850-%d/data.csv";

  private static final int ATTEMPTS = 3;
  private static final long RETRY_DELAY_MS = 5000L;

  /** Returns the HTTP status of the series file ending in a year. */
  interface StatusProbe {
    int status(int endYear);
  }

  @Override public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    if (!"end_year".equals(dimensionName)) {
      return Collections.emptyList();
    }
    String currentYear = config.getProperty("currentYear");
    if (currentYear == null) {
      throw new IllegalStateException(
          "NOAAGlobalTemp: dimension 'end_year' needs the 'currentYear' property");
    }
    int year = newestPublishedYear(Integer.parseInt(currentYear),
        new StatusProbe() {
          @Override public int status(int endYear) {
            return head(String.format(Locale.ROOT, URL_FORMAT, endYear));
          }
        });
    return Collections.singletonList(String.valueOf(year));
  }

  /**
   * Returns {@code currentYear} if its file is served, the year before if the current one is not
   * published yet (404) and the earlier file is served; any other answer is an error.
   */
  static int newestPublishedYear(int currentYear, StatusProbe probe) {
    int status = probe.status(currentYear);
    if (status == 200) {
      return currentYear;
    }
    if (status != 404) {
      throw new IllegalStateException(
          "NOAAGlobalTemp: HTTP " + status + " for end year " + currentYear);
    }
    int previous = probe.status(currentYear - 1);
    if (previous != 200) {
      throw new IllegalStateException("NOAAGlobalTemp: no file for end year " + currentYear
          + " and HTTP " + previous + " for end year " + (currentYear - 1));
    }
    return currentYear - 1;
  }

  /** HEAD request, retrying server errors and connection failures. */
  private static int head(String url) {
    for (int attempt = 1;; attempt++) {
      try {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod("HEAD");
        c.setRequestProperty("User-Agent", "calcite-govdata");
        c.setConnectTimeout(30000);
        c.setReadTimeout(60000);
        int status = c.getResponseCode();
        if (status < 500 || attempt == ATTEMPTS) {
          return status;
        }
      } catch (IOException e) {
        if (attempt == ATTEMPTS) {
          throw new IllegalStateException(
              "NOAAGlobalTemp: cannot reach " + url + ": " + e.getMessage(), e);
        }
      }
      try {
        Thread.sleep(RETRY_DELAY_MS * attempt);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IllegalStateException("NOAAGlobalTemp: interrupted probing " + url, e);
      }
    }
  }
}
