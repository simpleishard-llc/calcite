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
package org.apache.calcite.adapter.govdata.energy;

import java.util.regex.Pattern;

/** Base provider for the tables built from the annual EIA-861 ZIP archive. */
public abstract class Eia861ArchiveProvider extends EiaArchiveProvider {

  /** A link to a final annual archive; the early-release file ({@code ...er.zip}) is excluded. */
  private static final Pattern ARCHIVE_LINK =
      Pattern.compile("href=\"((?:archive/)?zip/f861(\\d{4})\\.zip)\"");

  @Override protected String formName() {
    return "EIA-861";
  }

  @Override protected Pattern archiveLinkPattern() {
    return ARCHIVE_LINK;
  }
}
