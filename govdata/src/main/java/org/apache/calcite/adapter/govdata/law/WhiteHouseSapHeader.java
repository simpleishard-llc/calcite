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
package org.apache.calcite.adapter.govdata.law;

import java.io.IOException;
import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the header every Statement of Administration Policy carries on its first page:
 * the Executive Office of the President letterhead, the issue date, the stage in parentheses
 * ({@code (House)}, {@code (Senate)}, {@code (House Rules)}) and "STATEMENT OF ADMINISTRATION
 * POLICY".
 */
final class WhiteHouseSapHeader {

  private static final Pattern HEADER = Pattern.compile(
      "WASHINGTON, D\\.C\\.\\s+20503\\s+(" + WhiteHouseSapListing.DATE.pattern()
          + ")\\s*(?:\\(([^)\\n]*)\\)\\s*)?STATEMENT OF ADMINISTRATION\\s+POLICY");

  final LocalDate date;
  /** The text in parentheses under the date, null when the statement has none. */
  final String stage;

  private WhiteHouseSapHeader(LocalDate date, String stage) {
    this.date = date;
    this.stage = stage;
  }

  static WhiteHouseSapHeader parse(String firstPageText, String url) throws IOException {
    Matcher m = HEADER.matcher(firstPageText);
    if (!m.find()) {
      throw new IOException(url + ": first page has no 'date / STATEMENT OF ADMINISTRATION POLICY'"
          + " header; the statement layout has changed");
    }
    String stage = m.group(5) == null ? null : m.group(5).trim();
    return new WhiteHouseSapHeader(WhiteHouseSapListing.parseDate(m.group(1)),
        stage == null || stage.isEmpty() ? null : stage);
  }
}
