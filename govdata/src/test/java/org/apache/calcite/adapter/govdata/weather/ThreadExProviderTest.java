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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link ThreadExProvider}, on responses in the shape ACIS returns. */
@Tag("unit")
class ThreadExProviderTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static JsonNode json(String text) throws IOException {
    return MAPPER.readTree(text.replace('\'', '"'));
  }

  private static List<Map<String, Object>> rows(String data, int days) throws IOException {
    Iterator<Map<String, Object>> it =
        new ThreadExProvider.RowIterator(json(data), LocalDate.of(1874, 11, 29), days);
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    while (it.hasNext()) {
      out.add(it.next());
    }
    return out;
  }

  private static String station(String days) {
    return "[{'meta':{'state':'PA','sids':['PHLthr 9'],'name':'Philadelphia Area'},"
        + "'data':" + days + "}]";
  }

  @Test void datesFollowRangeStartAndEmptyDaysAreDropped() throws IOException {
    List<Map<String, Object>> rows = rows(
        station("[['48','35','41.5','0.00','0.0','0'],"
            + "['M','M','M','M','M','M'],"
            + "['M','-3','M','T','M','M']]"), 3);
    assertEquals(2, rows.size());
    assertEquals("1874-11-29", rows.get(0).get("date"));
    assertEquals("1874-12-01", rows.get(1).get("date"));
    assertEquals(12, rows.get(1).get("month"));
    assertEquals(1, rows.get(1).get("day"));
    assertEquals("42", rows.get(0).get("state_fips"));
    assertEquals("PHLthr", rows.get(0).get("station_id"));
    assertEquals(41.5, rows.get(0).get("tavg_f"));
    assertNull(rows.get(1).get("tmax_f"));
    assertEquals(-3.0, rows.get(1).get("tmin_f"));
    assertEquals(0.0, rows.get(1).get("pcpn_in"));
    assertTrue((Boolean) rows.get(1).get("pcpn_trace"));
    assertNull(rows.get(1).get("snow_in"));
    assertFalse((Boolean) rows.get(1).get("snow_trace"));
  }

  @Test void accumulationCodes() throws IOException {
    List<Map<String, Object>> rows = rows(
        station("[['M','M','M','S','TA','M'],['M','M','M','1.23A','M','M']]"), 2);
    assertNull(rows.get(0).get("pcpn_in"));
    assertTrue((Boolean) rows.get(0).get("pcpn_accumulated"));
    assertEquals(0.0, rows.get(0).get("snow_in"));
    assertTrue((Boolean) rows.get(0).get("snow_trace"));
    assertTrue((Boolean) rows.get(0).get("snow_accumulated"));
    assertEquals(1.23, rows.get(1).get("pcpn_in"));
    assertTrue((Boolean) rows.get(1).get("pcpn_accumulated"));
  }

  @Test void shortStationArrayFails() {
    assertThrows(IllegalStateException.class,
        () -> rows(station("[['1','1','1','0','0','0']]"), 2));
  }

  @Test void unknownValueFails() {
    assertThrows(IllegalStateException.class,
        () -> rows(station("[['1','1','1','Q','0','0']]"), 1));
  }

  @Test void stationRowsKeepOnlyThreadsAndTheirPeriods() throws IOException {
    List<Map<String, Object>> rows = ThreadExProvider.stationRows(json(
        "[{'state':'PA','sids':['PHLthr 9'],'name':'Philadelphia Area','valid_daterange':"
            + "[['1873-12-04','2026-12-02'],['1872-03-05','2026-12-02'],"
            + "['1873-12-04','2026-12-02'],['1871-11-01','2026-12-02'],"
            + "['1884-07-01','2026-12-01'],[]]},"
            + "{'state':'PA','sids':['13739 1'],'name':'PHILADELPHIA INTL AP'}]"));
    assertEquals(1, rows.size());
    assertEquals("1873-12-04", rows.get(0).get("tmax_first_date"));
    assertEquals("1871-11-01", rows.get(0).get("pcpn_first_date"));
    assertNull(rows.get(0).get("snwd_first_date"));
  }

  @Test void recentYearsGetADatedCacheKey() {
    LocalDate today = LocalDate.of(2026, 12, 3);
    assertEquals("", ThreadExProvider.cacheStamp(2024, today));
    assertEquals("&asof=2026-12-03", ThreadExProvider.cacheStamp(2025, today));
    assertEquals("&asof=2026-12-03", ThreadExProvider.cacheStamp(2026, today));
  }
}
