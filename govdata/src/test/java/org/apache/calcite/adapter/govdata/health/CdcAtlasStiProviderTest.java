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

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Request planning and row mapping for the CDC AtlasPlus STI provider. */
@Tag("unit")
class CdcAtlasStiProviderTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static String variable(int id, int type, String name, String fips, int level) {
    return "{\"id\":" + id + ",\"vtid\":" + type + ",\"name\":\"" + name + "\",\"fips\":\""
        + fips + "\",\"geoLevel\":" + level + "}";
  }

  /** Acquired diseases cover 2023-2024 at all three levels; congenital 2024, no county. */
  private static CdcAtlasStiProvider.CodeBook book() throws IOException {
    List<String> vars = new ArrayList<>();
    for (int id : new int[] {206, 207, 208, 213, 290}) {
      vars.add(variable(id, 1, "Disease " + id, "", 0));
    }
    vars.add(variable(214, 1, "Congenital  Syphilis", "", 0));
    vars.add(variable(545, 2, "2023", "", 0));
    vars.add(variable(546, 2, "2024", "", 0));
    vars.add(variable(5000, 3, "United States", "", 1001));
    vars.add(variable(5044, 3, "Texas", "48", 1002));
    vars.add(variable(7805, 3, "Tarrant County, TX", "48439", 1003));
    vars.add(variable(8000, 3, "Guam", "66000", 1003));
    vars.add(variable(400, 4, "Not Suppressed", "", 0));
    vars.add(variable(408, 4, "Data not available", "", 0));
    vars.add(variable(551, 5, "All races/ethnicities", "", 0));
    vars.add(variable(601, 6, "Both sexes", "", 0));
    vars.add(variable(651, 7, "All age groups", "", 0));

    List<String> combos = new ArrayList<>();
    for (int id : new int[] {206, 207, 208, 213, 290}) {
      for (int level : new int[] {1001, 1002, 1003}) {
        combos.add("[" + id + ",545,546,551,601,651,801," + level + "]");
      }
    }
    combos.add("[214,546,546,551,601,651,801,1001]");
    combos.add("[214,546,546,551,601,651,801,1002]");
    return CdcAtlasStiProvider.CodeBook.parse(
        MAPPER.readTree("{\"varvals\":[" + String.join(",", vars) + "],\"combo\":{\"diseases\":"
            + "[{\"id\":303,\"combinations\":[" + String.join(",", combos) + "]}]}}"));
  }

  @Test void plansNewestYearFirstWithOneCountyRequestPerDisease() throws IOException {
    List<CdcAtlasStiProvider.Request> requests = CdcAtlasStiProvider.plan(book());
    // 2 years x (total, sex, age, race + 5 county)
    assertEquals(18, requests.size());
    assertEquals("2024-total", requests.get(0).label);
    assertEquals("206,207,208,213,290,214,5000,5044,546,651,551,601,801",
        requests.get(0).variableIds);
    // Congenital starts in 2024 here, so 2023 totals omit it.
    assertEquals("206,207,208,213,290,5000,5044,545,651,551,601,801",
        requests.get(9).variableIds);
    // Counties: the territory placeholder (FIPS ending 000) is not requested.
    assertEquals("206,7805,546,651,551,601,801", requests.get(4).variableIds);
  }

  @Test void mapsCountyRow() throws IOException {
    Map<String, Object> row = CdcAtlasStiProvider.toRow(
        MAPPER.readTree("[208,545,7805,400,551,601,651,801,15.1,330,2182947,null]"), book());
    assertEquals(2023, row.get("year"));
    assertEquals("county", row.get("geo_level"));
    assertEquals("48", row.get("state_fips"));
    assertEquals("48439", row.get("county_fips"));
    assertEquals(330L, row.get("cases"));
    assertEquals(15.1, row.get("rate_per_100k"));
    assertEquals("population", row.get("rate_denominator"));
    assertEquals(2182947L, row.get("denominator_count"));
    assertEquals("Not Suppressed", row.get("data_status"));
  }

  @Test void keepsUnavailableCongenitalRowWithNullValues() throws IOException {
    Map<String, Object> row = CdcAtlasStiProvider.toRow(
        MAPPER.readTree("[214,546,5044,408,551,601,651,801,null,null,null]"), book());
    assertEquals("Congenital Syphilis", row.get("disease"));
    assertEquals("live births", row.get("rate_denominator"));
    assertEquals("state", row.get("geo_level"));
    assertNull(row.get("county_fips"));
    assertNull(row.get("cases"));
    assertNull(row.get("rate_per_100k"));
    assertEquals("Data not available", row.get("data_status"));
  }

  @Test void rejectsCodeTheCodeBookDoesNotDefine() throws IOException {
    CdcAtlasStiProvider.CodeBook book = book();
    assertThrows(IOException.class, () -> CdcAtlasStiProvider.toRow(
        MAPPER.readTree("[208,545,7805,999,551,601,651,801,15.1,330,2182947]"), book));
  }
}
