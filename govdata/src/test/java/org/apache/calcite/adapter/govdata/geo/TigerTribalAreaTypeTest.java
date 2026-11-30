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
package org.apache.calcite.adapter.govdata.geo;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tests the area type derived from AIANNH shapefile codes. */
@Tag("unit")
class TigerTribalAreaTypeTest {

  @Test void reservationRecognitionComesFromAiannhr() {
    assertEquals("Federal American Indian reservation",
        TigerDataProvider.tribalAreaType("G2101", "F"));
    assertEquals("State American Indian reservation",
        TigerDataProvider.tribalAreaType("G2101", "S"));
  }

  @Test void otherTypesComeFromFeatureClass() {
    assertEquals("Off-reservation trust land",
        TigerDataProvider.tribalAreaType("G2102", "F"));
    assertEquals("Hawaiian home land", TigerDataProvider.tribalAreaType("G2120", "F"));
    assertEquals("Alaska Native village statistical area",
        TigerDataProvider.tribalAreaType("G2130", "F"));
    assertEquals("Oklahoma tribal statistical area",
        TigerDataProvider.tribalAreaType("G2140", "F"));
    assertEquals("State designated tribal statistical area",
        TigerDataProvider.tribalAreaType("G2150", "S"));
    assertEquals("Tribal designated statistical area",
        TigerDataProvider.tribalAreaType("G2160", "F"));
    assertEquals("Joint-use area", TigerDataProvider.tribalAreaType("G2170", "F"));
  }

  @Test void unknownCodesHaveNoType() {
    assertNull(TigerDataProvider.tribalAreaType("G9999", "F"));
    assertNull(TigerDataProvider.tribalAreaType("G2101", null));
    assertNull(TigerDataProvider.tribalAreaType(null, "F"));
  }
}
