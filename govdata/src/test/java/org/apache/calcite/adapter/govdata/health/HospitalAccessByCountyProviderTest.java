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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.govdata.health.HospitalAccessByCountyProvider.Hospital;
import org.apache.calcite.adapter.govdata.health.HospitalAccessByCountyProvider.Tract;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("unit")
class HospitalAccessByCountyProviderTest {

  @Test void haversineMatchesKnownDistance() {
    // Cheyenne WY to Denver CO is about 91 miles in a straight line.
    double d = HospitalAccessByCountyProvider.haversineMiles(41.14, -104.82, 39.74, -104.99);
    assertEquals(97.0, d, 6.0);
    assertEquals(0.0, HospitalAccessByCountyProvider.haversineMiles(40, -100, 40, -100), 1e-9);
  }

  @Test void parseTractsRejectsUnexpectedHeader() {
    assertThrows(IOException.class,
        () -> HospitalAccessByCountyProvider.parseTracts("A,B\n1,2\n"));
  }

  @Test void parseTractsReadsBomAndSignedCoordinates() throws IOException {
    List<Tract> tracts = HospitalAccessByCountyProvider.parseTracts(
        "\uFEFFSTATEFP,COUNTYFP,TRACTCE,POPULATION,LATITUDE,LONGITUDE\n"
            + "56,001,962700,3371,+41.295491,-105.596441\n");
    assertEquals(1, tracts.size());
    assertEquals("56001", tracts.get(0).countyFips);
    assertEquals(-105.596441, tracts.get(0).longitude, 1e-9);
  }

  @Test void nearestPrunesByLatitudeWithoutChangingTheAnswer() {
    List<Hospital> hospitals = Arrays.asList(
        new Hospital(45.0, -100.0, true), new Hospital(40.1, -100.0, false),
        new Hospital(40.5, -100.2, true));
    double any = HospitalAccessByCountyProvider.nearestMiles(40.0, -100.0, hospitals, false);
    double acute = HospitalAccessByCountyProvider.nearestMiles(40.0, -100.0, hospitals, true);
    assertEquals(HospitalAccessByCountyProvider.haversineMiles(40.0, -100.0, 40.1, -100.0), any,
        1e-9);
    assertEquals(HospitalAccessByCountyProvider.haversineMiles(40.0, -100.0, 40.5, -100.2),
        acute, 1e-9);
  }

  @Test void aggregateWeightsTractsAndSkipsEmptyOnes() {
    List<Hospital> hospitals = Arrays.asList(new Hospital(40.0, -100.0, true));
    List<Tract> tracts = Arrays.asList(
        new Tract("31001", 300, 40.0, -100.0),     // 0 miles
        new Tract("31001", 100, 41.0, -100.0),     // about 69 miles
        new Tract("31001", 0, 45.0, -100.0));      // empty: ignored
    List<Map<String, Object>> rows = HospitalAccessByCountyProvider.aggregate(tracts, hospitals);
    assertEquals(1, rows.size());
    Map<String, Object> row = rows.get(0);
    assertEquals("31", row.get("state_fips"));
    assertEquals(400L, row.get("population_2020"));
    assertEquals(2, row.get("tract_count"));
    assertEquals(17.25, (Double) row.get("mean_miles_to_acute_hospital"), 0.3);
    assertEquals(0.0, (Double) row.get("median_miles_to_acute_hospital"), 1e-9);
    assertEquals(25.0, (Double) row.get("pct_pop_over_10_miles_from_acute"), 1e-9);
    assertEquals(25.0, (Double) row.get("pct_pop_over_50_miles_from_acute"), 1e-9);
  }
}
