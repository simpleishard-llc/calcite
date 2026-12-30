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

import com.fasterxml.jackson.databind.node.ArrayNode;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.regex.Pattern;

/**
 * Base for tables built from the Lawful Permanent Residents workbook of the OHSS Yearbook of
 * Immigration Statistics. The configured source URL is the Yearbook index page; the newest
 * published LPR workbook is resolved from it and supersedes the older ones.
 */
public abstract class OhssLprYearbookTransformer extends OhssLprTransformer {

  private static final Pattern LPR_LINK = Pattern.compile(
      "href=\"(/[^\"]*yearbook_lawful_permanent_residents_fy\\d{4}[^\"]*\\.xlsx)\"");

  /** Parses the workbook's sheets into rows. */
  protected abstract ArrayNode parseWorkbook(XSSFWorkbook workbook);

  @Override public String transform(String response, RequestContext context) {
    String indexUrl = context.getUrl();
    try {
      String workbookUrl = findYearbookWorkbook(response, LPR_LINK);
      LOGGER.info("OHSS lawful permanent resident workbook: {}", workbookUrl);
      XSSFWorkbook workbook = openWorkbook(workbookUrl);
      try {
        ArrayNode rows = parseWorkbook(workbook);
        if (rows.size() == 0) {
          throw new IllegalStateException("no rows parsed from " + workbookUrl);
        }
        return rows.toString();
      } finally {
        workbook.close();
      }
    } catch (Exception e) {
      throw new RuntimeException("OHSS LPR: failed to read workbook via " + indexUrl, e);
    }
  }
}
