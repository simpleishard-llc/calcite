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

import org.apache.calcite.adapter.file.etl.SkippedBatchException;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests how {@link Eia860PowerPlantsProvider} locates a year's archive on the EIA-860 page. */
@Tag("unit")
class Eia860PowerPlantsProviderTest {

  /** The link forms of the live landing page, including its commented-out early release. */
  private static final String PAGE = "<a href=\"xls/eia8602025.zip\">ZIP</a>"
      + "<!--<a href=\"xls/eia8602026.zip\">ZIP</a>\n-->"
      + "<a href=\"xls/eia8602025ER.zip\">Early release</a>"
      + "<a href=\"archive/xls/eia8602024.zip\">ZIP</a>";

  private final Eia860PowerPlantsProvider provider = new Eia860PowerPlantsProvider();

  @Test void readsEachYearsLocationFromThePage() throws Exception {
    assertEquals("xls/eia8602025.zip", provider.archiveLink(PAGE, 2025));
    assertEquals("archive/xls/eia8602024.zip", provider.archiveLink(PAGE, 2024));
  }

  @Test void skipsAYearThatIsOnlyLinkedInAComment() {
    assertThrows(SkippedBatchException.class, () -> provider.archiveLink(PAGE, 2026));
  }

  @Test void failsOnAPageWithoutArchiveLinks() {
    IOException e = assertThrows(IOException.class,
        () -> provider.archiveLink("<html>moved</html>", 2025));
    assertFalse(e instanceof SkippedBatchException);
  }
}
