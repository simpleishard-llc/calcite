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
package org.apache.calcite.adapter.govdata.edu;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Mapping of CRDC public-use files onto the Urban-shaped crdc_schools columns. */
@Tag("unit")
class CrdcSchoolsProviderTest {

  private static final String STAFF_HEADER = "LEAID,COMBOKEY,SCH_FTETEACH_TOT,SCH_FTETEACH_CERT,"
      + "SCH_FTETEACH_NOTCERT,SCH_FTECOUNSELORS,SCH_FTESERVICES_PSY,SCH_FTESERVICES_SOC,"
      + "SCH_FTESERVICES_NUR,SCH_FTESECURITY_GUA,SCH_FTESECURITY_LEO\n";

  private static List<Map<String, Object>> rows(String topic, String csv) throws IOException {
    return CrdcSchoolsProvider.rows(2023, topic, csv.getBytes(StandardCharsets.UTF_8), "test");
  }

  @Test void staffKeepsDecimalsAndTranslatesReserveCodes() throws IOException {
    Map<String, Object> row = rows("teachers-staff",
        STAFF_HEADER + "0100002,010000201705,73.839996,25.129999,-9,-3,-5,-6,-11,0,\n").get(0);
    assertEquals(73.84, row.get("teachers_fte_crdc"));
    assertEquals(25.13, row.get("teachers_certified_fte"));
    assertEquals(-2.0, row.get("teachers_uncertified_fte"));
    assertEquals(-1.0, row.get("counselors_fte"));
    assertEquals(-1.0, row.get("nurses_fte"));
    assertNull(row.get("law_enforcement_fte"));
    assertEquals(1, row.get("fips"));
    assertEquals("010000201705", row.get("ncessch"));
    assertEquals("010000201705", row.get("crdc_id"));
  }

  @Test void yesNoBecomeFlagsAndPlaceholderIdsHaveNoNcesId() throws IOException {
    Map<String, Object> row = rows("directory", "LEAID,COMBOKEY,SCH_STATUS_CHARTER,"
        + "SCH_STATUS_MAGNET,SCH_STATUS_ALT,SCH_STATUS_SPED\n"
        + "0100003,010000399998,Yes,No,No,Yes\n").get(0);
    assertEquals(1, row.get("charter_crdc"));
    assertEquals(0, row.get("magnet_crdc"));
    assertEquals(1, row.get("primarily_serve_students_w_dis"));
    assertNull(row.get("ncessch"));
    assertEquals("010000399998", row.get("crdc_id"));
  }

  @Test void unknownReserveCodeFails() {
    assertThrows(IOException.class, () -> rows("teachers-staff",
        STAFF_HEADER + "0100002,010000201705,-77,1,1,1,1,1,1,1,1\n"));
  }

  @Test void missingColumnFails() {
    assertThrows(IOException.class,
        () -> rows("offenses", "LEAID,COMBOKEY,SCH_FIREARM_IND\n0100002,010000201705,No\n"));
  }

  @Test void urbanYearsAreLeftToTheHttpSource() throws IOException {
    Map<String, String> variables = new LinkedHashMap<String, String>();
    variables.put("year", "2021");
    variables.put("crdc_topic", "offenses");
    assertNull(new CrdcSchoolsProvider().fetch(null, variables));
  }
}
