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

import org.apache.calcite.adapter.file.etl.RowContext;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests {@link FarsCodeDecodeTransformer}. */
@Tag("unit")
class FarsCodeDecodeTransformerTest {

  private static Map<String, Object> codedRow(String weather, String light, String collision) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("STATE", "1");
    row.put("COUNTY", "73");
    row.put("CITY", "350");
    row.put("DAY_WEEK", "1");
    row.put("WEATHER", weather);
    row.put("LGT_COND", light);
    row.put("HARM_EV", "12");
    row.put("MAN_COLL", collision);
    row.put("ROAD_FNC", "11");
    return row;
  }

  private static Map<String, Object> transform(Map<String, Object> row, String year) {
    Map<String, String> dimensions = new HashMap<String, String>();
    dimensions.put("effective_year", year);
    return new FarsCodeDecodeTransformer()
        .transform(row, RowContext.builder().dimensionValues(dimensions).build()).get(0);
  }

  @Test void decodesCodeOnlyYear() {
    Map<String, Object> out = transform(codedRow("10", "2", "6"), "2012");
    assertEquals("Alabama", out.get("STATENAME"));
    assertEquals("Sunday", out.get("DAY_WEEKNAME"));
    assertEquals("Cloudy", out.get("WEATHERNAME"));
    assertEquals("Dark - Not Lighted", out.get("LGT_CONDNAME"));
    assertEquals("Motor Vehicle In-Transport", out.get("HARM_EVNAME"));
    assertEquals("Angle", out.get("MAN_COLLNAME"));
    assertEquals("Urban-Principal Arterial-Interstate", out.get("FUNC_SYSNAME"));
    assertEquals("JEFFERSON (73)", out.get("COUNTYNAME"));
    assertEquals("BIRMINGHAM", out.get("CITYNAME"));
  }

  @Test void codeMeaningFollowsTheDataYear() {
    assertEquals("Dark", transform(codedRow("1", "2", "6"), "2008").get("LGT_CONDNAME"));
    assertEquals("Clear/Cloudy", transform(codedRow("1", "2", "6"), "2009").get("WEATHERNAME"));
    assertEquals("Clear", transform(codedRow("1", "2", "6"), "2010").get("WEATHERNAME"));
    assertEquals("Front-to-Side/Angle, Direction Not Specified",
        transform(codedRow("1", "2", "6"), "2009").get("MAN_COLLNAME"));
    assertEquals("Sleet, Hail (Freezing Rain or Drizzle)",
        transform(codedRow("3", "1", "0"), "2012").get("WEATHERNAME"));
    assertEquals("Sleet or Hail",
        transform(codedRow("3", "1", "0"), "2013").get("WEATHERNAME"));
  }

  @Test void keepsPublishedNamesAndFillsOnlyAbsentOnes() {
    Map<String, Object> row = codedRow("1", "1", "0");
    row.put("STATENAME", "published state");
    row.put("DAY_WEEKNAME", "published day");
    row.put("WEATHERNAME", "published weather");
    row.put("LGT_CONDNAME", "published light");
    row.put("HARM_EVNAME", "published event");
    row.put("MAN_COLLNAME", "published collision");
    row.put("FUNC_SYSNAME", "published function");
    row.remove("ROAD_FNC");
    Map<String, Object> out = transform(row, "2015");
    assertEquals("published weather", out.get("WEATHERNAME"));
    assertEquals("published function", out.get("FUNC_SYSNAME"));
    assertEquals("JEFFERSON (73)", out.get("COUNTYNAME"));
    assertEquals("BIRMINGHAM", out.get("CITYNAME"));
  }

  @Test void leavesLaterYearsAlone() {
    assertFalse(transform(codedRow("1", "1", "0"), "2016").containsKey("CITYNAME"));
  }

  @Test void unpublishedCityCodeHasNoName() {
    Map<String, Object> row = codedRow("1", "1", "0");
    row.put("CITY", "9996");
    assertNull(transform(row, "2012").get("CITYNAME"));
  }

  @Test void sentinelPlaceCodesAreNamed() {
    Map<String, Object> row = codedRow("1", "1", "0");
    row.put("CITY", "0");
    row.put("COUNTY", "999");
    Map<String, Object> out = transform(row, "2012");
    assertEquals("NOT APPLICABLE", out.get("CITYNAME"));
    assertEquals("UNKNOWN (999)", out.get("COUNTYNAME"));
  }

  @Test void failsOnUnknownConditionCode() {
    assertThrows(IllegalStateException.class,
        () -> transform(codedRow("55", "1", "0"), "2012"));
  }

  @Test void failsWhenTheCodeColumnIsMissing() {
    Map<String, Object> row = codedRow("1", "1", "0");
    row.remove("ROAD_FNC");
    assertThrows(IllegalStateException.class, () -> transform(row, "2012"));
  }

  private static Map<String, Object> earlyRow(String state, String county) {
    Map<String, Object> row = codedRow("1", "2", "5");
    row.put("STATE", state);
    row.put("COUNTY", county);
    row.put("CITY", "0");
    row.put("HARM_EV", "17");
    row.put("ROAD_FNC", "");
    row.put("VE_FORMS", "3");
    return row;
  }

  @Test void normalizesPreRoadFunctionYear() {
    Map<String, Object> row = earlyRow("1", "73");
    row.put("YEAR", "75");
    Map<String, Object> out = transform(row, "1975");
    assertEquals("1975", out.get("YEAR"));
    assertEquals("3", out.get("VE_TOTAL"));
    assertNull(out.get("PEDS"));
    assertNull(out.get("LATITUDE"));
    assertNull(out.get("LONGITUD"));
    assertNull(out.get("FUNC_SYSNAME"));
    assertEquals("Bridge or Overpass", out.get("HARM_EVNAME"));
    assertEquals("Dark", out.get("LGT_CONDNAME"));
    assertEquals("Sideswipe - Same Direction", out.get("MAN_COLLNAME"));
  }

  @Test void dropsNotAvailableCoordinatesAndKeepsCountedPedestrians() {
    Map<String, Object> row = earlyRow("1", "73");
    row.put("ROAD_FNC", "1");
    row.put("HARM_EV", "1");
    row.put("PEDS", "1");
    row.put("LATITUDE", "88888888");
    row.put("LONGITUD", "888888888");
    Map<String, Object> out = transform(row, "2000");
    assertEquals("1", out.get("PEDS"));
    assertNull(out.get("LATITUDE"));
    assertNull(out.get("LONGITUD"));
  }

  @Test void recordsDadeCountyAsMiamiDade() {
    Map<String, Object> out = transform(earlyRow("12", "25"), "1975");
    assertEquals("86", out.get("COUNTY"));
    assertEquals("MIAMI-DADE (86)", out.get("COUNTYNAME"));
  }
}
