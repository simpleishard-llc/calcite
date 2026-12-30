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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.RequestContext;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.regex.Pattern;

/**
 * Base for tables built from the DHS Office of Homeland Security Statistics (OHSS) Yearbook of
 * Immigration Statistics enforcement workbook.
 *
 * <p>The workbook's URL carries its publication date
 * ({@code /system/files/2026-08/2026_0806_ohss_yearbook_enforcement_fy2023.xlsx}), so it cannot be
 * written into the schema. The configured source URL is the Yearbook index page; this class finds
 * the newest yearbook year whose page links an {@code ..._yearbook_enforcement_fy....xlsx} file
 * (a year's page can exist before its enforcement workbook is published) and downloads it. Each
 * workbook holds the complete history, so the newest one supersedes the older ones.
 */
public abstract class OhssEnforcementXlsxTransformer extends OhssXlsxTransformer {

  private static final Pattern ENFORCEMENT_LINK =
      Pattern.compile("href=\"(/[^\"]*yearbook_enforcement_fy\\d{4}[^\"]*\\.xlsx)\"");

  /** Parses the workbook's sheets into rows. */
  protected abstract String parseWorkbook(XSSFWorkbook workbook) throws Exception;

  /**
   * Parses the workbook that was downloaded from {@code workbookUrl}. Tables that record which
   * edition a row came from override this; the default ignores the URL.
   */
  protected String parseWorkbook(XSSFWorkbook workbook, String workbookUrl) throws Exception {
    return parseWorkbook(workbook);
  }

  @Override public String transform(String response, RequestContext context) {
    String indexUrl = context.getUrl();
    try {
      String workbookUrl = findYearbookWorkbook(response, ENFORCEMENT_LINK);
      LOGGER.info("OHSS enforcement workbook: {}", workbookUrl);
      XSSFWorkbook workbook = openWorkbook(workbookUrl);
      try {
        return parseWorkbook(workbook, workbookUrl);
      } finally {
        workbook.close();
      }
    } catch (Exception e) {
      throw new RuntimeException("OHSS enforcement: failed to read workbook via " + indexUrl, e);
    }
  }
}
