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
package org.apache.calcite.adapter.govdata.fisheries;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Which per-year MRIP file is read, given the source's directory listing. */
@Tag("unit")
class FisheriesMripTransformerTest {
  private static final String LISTING =
      "<a href=\"mrip_catch_bywave_2025.csv\">mrip_catch_bywave_2025.csv</a>"
          + "<a href=\"mrip_catch_bywave_2025_prelim.csv\">x</a>"
          + "<a href=\"mrip_catch_bywave_2026_prelim.csv\">x</a>"
          + "<a href=\"mrip_effort_bywave_2027.csv\">x</a>";

  private static String name(int year) throws IOException {
    return FisheriesMripTransformer.plainFileName(LISTING, "catch", year, "https://x/");
  }

  @Test void finalFileWinsOverPreliminary() throws IOException {
    assertEquals("mrip_catch_bywave_2025.csv", name(2025));
  }

  @Test void preliminaryFileIsReadWhileTheYearHasOnlyThat() throws IOException {
    assertEquals("mrip_catch_bywave_2026_prelim.csv", name(2026));
  }

  @Test void yearWithNeitherFileFails() {
    assertThrows(IOException.class, () -> name(2027));
  }
}
