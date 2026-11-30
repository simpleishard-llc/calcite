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
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests the station-name state rule of {@link CdoStationDataProvider}. */
@Tag("unit")
class CdoStationDataProviderTest {

  @Test void takesStateFromNameEndingInCountry() {
    assertEquals("32",
        CdoStationDataProvider.stateFipsFromName("NEXRAD:KESX", "LAS VEGAS, NV US"));
    assertEquals("02",
        CdoStationDataProvider.stateFipsFromName("COOP:503504", "HAINES 40 NW, AK CA"));
  }

  @Test void takesStateFromNameWithoutCountry() {
    assertEquals("22",
        CdoStationDataProvider.stateFipsFromName("COOP:167572", "QUARANTINE, LA"));
  }

  @Test void rejectsNameWithoutState() {
    assertThrows(IllegalStateException.class,
        () -> CdoStationDataProvider.stateFipsFromName("WBAN:21603", "JOHNSTON ISLAND, US"));
    assertThrows(IllegalStateException.class,
        () -> CdoStationDataProvider.stateFipsFromName("COOP:000000", null));
  }
}
