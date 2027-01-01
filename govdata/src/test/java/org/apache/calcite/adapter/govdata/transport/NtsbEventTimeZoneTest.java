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
package org.apache.calcite.adapter.govdata.transport;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tests {@link NtsbEventTimeZone}. */
@Tag("unit")
class NtsbEventTimeZoneTest {

  private static String zone(String country, String state, Double lat, Double lon,
      LocalDate date, LocalTime time) {
    return NtsbEventTimeZone.zoneFor(country, state, lat, lon, date, time);
  }

  @Test void eveningEventIsDatedTheDayBeforeItsUtcDate() {
    LocalDate utc = LocalDate.of(2025, 1, 30);
    LocalTime time = LocalTime.of(1, 48);
    String zone = zone("USA", "DC", 38.84, -77.02, utc, time);
    assertEquals("America/New_York", zone);
    assertEquals(LocalDate.of(2025, 1, 29), NtsbEventTimeZone.localDate(utc, time, zone));
  }

  @Test void newYearsEveEventKeepsItsLocalYear() {
    LocalDate date = NtsbEventTimeZone.localDate(LocalDate.of(2025, 1, 1), LocalTime.of(3, 0),
        "America/Los_Angeles");
    assertEquals(LocalDate.of(2024, 12, 31), date);
  }

  @Test void splitStateUsesCoordinates() {
    LocalDate date = LocalDate.of(2024, 6, 1);
    LocalTime time = LocalTime.NOON;
    assertEquals("America/Chicago", zone("USA", "FL", 30.4, -87.2, date, time));
    assertEquals("America/New_York", zone("USA", "FL", 25.8, -80.3, date, time));
    assertEquals("America/Denver", zone("USA", "TX", 31.8, -106.4, date, time));
    assertEquals("America/Adak", zone("USA", "AK", 51.9, -176.6, date, time));
  }

  @Test void splitStateWithoutCoordinatesNeedsBothZonesToAgree() {
    LocalDate date = LocalDate.of(2024, 6, 2);
    assertEquals("America/Chicago", zone("USA", "TX", null, null, date, LocalTime.NOON));
    // 05:30 UTC is 00:30 in Chicago and 23:30 the day before in Denver.
    assertNull(zone("USA", "TX", null, null, date, LocalTime.of(5, 30)));
  }

  @Test void noZoneOutsideTheUnitedStates() {
    LocalDate date = LocalDate.of(2024, 6, 1);
    assertNull(zone("BR", "OF", -23.5, -46.6, date, LocalTime.NOON));
    assertNull(zone("USA", "GM", 27.0, -90.0, date, LocalTime.NOON));
    assertNull(zone("USA", null, null, null, date, LocalTime.NOON));
  }
}
