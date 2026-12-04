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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for {@link ScotusReportsVolumes}; the hrefs are copied from the live page.
 */
@Tag("unit")
class ScotusReportsVolumesTest {

  private static final String PAGE = "<html><body><ul>"
      + "<li><a id='597' href='preliminaryprint/597US1PP_Ord.pdf'>Volume 597 Part 1</a></li>"
      + "<li><a id='592' href='preliminaryprint/592US2PP.pdf'>Volume 592 Part 2</a></li>"
      + "<li><a id='591' href='preliminaryprint/591US1PP_web.pdf'>Volume 591 Part 1</a></li>"
      + "<li><a id='591' href='preliminaryprint/591US2PP_web.pdf'>Volume 591 Part 2</a></li>"
      + "<li><a id='585' href='preliminaryprint/585US1PP_final.pdf'>Volume 585 Part 1</a></li>"
      + "<li><a href='boundvolumes/585BV.pdf'>Volume 585</a></li>"
      + "<li><a href='/pdfs/USReports/USREPORTS-591_PDFA.pdf'>scan</a></li>"
      + "</ul></body></html>";

  @Test void listsEveryPreliminaryPrintPartOfTheVolume() {
    assertEquals(
        Arrays.asList("/opinions/preliminaryprint/591US1PP_web.pdf",
            "/opinions/preliminaryprint/591US2PP_web.pdf"),
        ScotusReportsVolumes.opinionFiles(PAGE, 591));
  }

  @Test void putsTheBoundVolumeFirst() {
    assertEquals(
        Arrays.asList("/opinions/boundvolumes/585BV.pdf",
            "/opinions/preliminaryprint/585US1PP_final.pdf"),
        ScotusReportsVolumes.opinionFiles(PAGE, 585));
  }

  @Test void leavesOutOrdersOnlyParts() {
    assertEquals(Collections.emptyList(), ScotusReportsVolumes.opinionFiles(PAGE, 597));
  }
}
