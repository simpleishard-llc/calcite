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

import org.apache.calcite.adapter.file.etl.PipelineClock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.Map;

/**
 * Locates and opens one USCIS quarterly workbook. USCIS publishes one workbook per fiscal quarter
 * with an irregular folder ({@code data/}, {@code reports/}) and file suffix ({@code _v1} or none),
 * so each quarter is found by probing the known combinations. A local directory
 * ({@code uscisLocalDir} source parameter) is checked first; otherwise the file is fetched
 * through the headed browser session, because uscis.gov refuses non-browser clients. A workbook
 * reports a finished quarter, so uscis.gov is not asked for a quarter that has not ended.
 */
final class UscisWorkbookSource {

  private static final Logger LOGGER = LoggerFactory.getLogger(UscisWorkbookSource.class);

  private static final String BASE_URL = "https://www.uscis.gov/sites/default/files/document/";
  private static final String[] FOLDERS = {"data", "reports"};
  private static final String[] SUFFIXES = {"_v1", "", "_v2", "_v3"};

  private UscisWorkbookSource() {
  }

  static String fileName(String stem, int fiscalYear, int quarter, String suffix) {
    return String.format("%s_fy%d_q%d%s.xlsx", stem, fiscalYear, quarter, suffix);
  }

  static String url(String stem, String folder, int fiscalYear, int quarter, String suffix) {
    return BASE_URL + folder + "/" + fileName(stem, fiscalYear, quarter, suffix);
  }

  /** Last day of the quarter; the federal fiscal year begins on October 1 of the year before. */
  static LocalDate quarterEnd(int fiscalYear, int quarter) {
    return LocalDate.of(fiscalYear - 1, 10, 1).plusMonths(3L * quarter).minusDays(1);
  }

  /**
   * The workbook for the quarter, or null when USCIS has not published one.
   *
   * @param table table name used in log and error messages
   */
  static InputStream open(String table, String stem, Map<String, String> settings, int fiscalYear,
      int quarter) {
    InputStream local = openLocal(table, stem, settings.get("uscisLocalDir"), fiscalYear, quarter);
    if (local != null) {
      return local;
    }
    if (!quarterEnd(fiscalYear, quarter).isBefore(PipelineClock.today())) {
      LOGGER.info("{}: FY{} Q{} has not ended, so no workbook is published", table, fiscalYear,
          quarter);
      return null;
    }
    for (String folder : FOLDERS) {
      for (String suffix : SUFFIXES) {
        String url = url(stem, folder, fiscalYear, quarter, suffix);
        InputStream in = openBrowser(table, settings, url);
        if (in != null) {
          LOGGER.info("{}: FY{} Q{} workbook served from {}", table, fiscalYear, quarter, url);
          return in;
        }
      }
    }
    LOGGER.info("{}: FY{} Q{} workbook not published", table, fiscalYear, quarter);
    return null;
  }

  private static InputStream openLocal(String table, String stem, String dir, int fiscalYear,
      int quarter) {
    if (dir == null || dir.trim().isEmpty()) {
      return null;
    }
    for (String suffix : SUFFIXES) {
      File f = new File(dir.trim(), fileName(stem, fiscalYear, quarter, suffix));
      if (f.isFile()) {
        LOGGER.info("{}: FY{} Q{} workbook served from local file {}", table, fiscalYear, quarter,
            f);
        try {
          return new FileInputStream(f);
        } catch (IOException e) {
          throw new RuntimeException(table + ": cannot read local workbook " + f, e);
        }
      }
    }
    return null;
  }

  private static InputStream openBrowser(String table, Map<String, String> settings, String url) {
    UscisBrowserSession.Config config = new UscisBrowserSession.Config(
        settings.get("uscisNodeCommand"),
        settings.get("uscisBrowserScript"),
        settings.get("uscisDataPageUrl"),
        parseDelay(table, settings.get("uscisRequestDelayMs")),
        settings.get("uscisBrowserCacheDir"),
        settings.get("uscisChromeExecutable"));
    try {
      return UscisBrowserSession.get(config).fetch(url);
    } catch (IOException e) {
      throw new RuntimeException(table + ": browser fetch failed for " + url, e);
    }
  }

  private static long parseDelay(String table, String value) {
    if (value == null || value.trim().isEmpty()) {
      return -1L;
    }
    try {
      return Long.parseLong(value.trim());
    } catch (NumberFormatException e) {
      throw new IllegalStateException(table + ": uscisRequestDelayMs is not a number: " + value, e);
    }
  }
}
