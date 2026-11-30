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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tests the station-name state rule of {@link CdoStationDataProvider}. */
@Tag("unit")
class CdoStationDataProviderTest {

  @Test void takesStateFromNameEndingInCountry() {
    assertEquals("32", CdoStationDataProvider.stateFipsFromName("LAS VEGAS, NV US"));
    assertEquals("02", CdoStationDataProvider.stateFipsFromName("HAINES 40 NW, AK CA"));
  }

  @Test void takesStateFromNameWithoutCountry() {
    assertEquals("22", CdoStationDataProvider.stateFipsFromName("QUARANTINE, LA"));
  }

  @Test void findsNoStateInNameWithoutOne() {
    assertNull(CdoStationDataProvider.stateFipsFromName("MIDDLETON ISLAND, US"));
    assertNull(CdoStationDataProvider.stateFipsFromName(null));
  }
}
