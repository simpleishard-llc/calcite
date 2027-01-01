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
package org.apache.calcite.adapter.govdata.fiscal;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link SoiStateMigrationProvider} and {@link SoiStateMigrationIncomeProvider}.
 */
@Tag("unit")
class SoiStateMigrationProviderTest {

  private static final String INFLOW_URL = "https://www.irs.gov/pub/irs-soi/stateinflow2324.csv";

  private static final String INFLOW_HEADER =
      "y2_statefips,y1_statefips,y1_state,y1_state_name,n1,n2,agi\n";

  private static List<Map<String, Object>> inflow(String url, String body) throws IOException {
    return SoiStateMigrationProvider.parse(
        new BufferedReader(new StringReader(INFLOW_HEADER + body)), "inflow", url);
  }

  @Test void bucketsAndPartnersOfAnInflowFile() throws IOException {
    List<Map<String, Object>> rows = inflow(INFLOW_URL,
        "01,96,AL,AL Total Migration-US and Foreign,55,104,390\n"
            + "01,97,AL,AL Total Migration-US,54,102,385\n"
            + "01,98,AL,AL Total Migration-Foreign,7,16,54\n"
            + "01,97,AL,AL Total Migration-Same State,63,117,375\n"
            + "01,01,AL,AL Non-migrants,170,353,14632\n"
            + "01,13,GA,Georgia,89,172,578\n"
            + "01,57,FR,Foreign,7,16,54\n"
            + "01,56,WY,Wyoming,-1,-1,-1\n"
            + "\n");
    assertEquals(6, rows.size());
    assertEquals("total_us_and_foreign", rows.get(0).get("bucket"));
    assertEquals("total_us", rows.get(1).get("bucket"));
    assertEquals("total_foreign", rows.get(2).get("bucket"));
    assertEquals("total_same_state", rows.get(3).get("bucket"));
    assertNull(rows.get(3).get("partner_state_fips"));
    assertEquals("state", rows.get(4).get("bucket"));
    assertEquals("13", rows.get(4).get("partner_state_fips"));
    assertEquals("01", rows.get(4).get("state_fips"));
    assertEquals(Boolean.TRUE, rows.get(5).get("suppressed"));
    assertNull(rows.get(5).get("num_returns"));
    assertNull(rows.get(5).get("agi"));
  }

  @Test void outflowKeepsTheNonMigrantRow() throws IOException {
    List<Map<String, Object>> rows = SoiStateMigrationProvider.parse(
        new BufferedReader(new StringReader(
            "y1_statefips,y2_statefips,y2_state,y2_state_name,n1,n2,AGI\n"
                + "1,1,AL,AL Non-migrants,170,353,14632\n")),
        "outflow", "stateoutflow1112.csv");
    assertEquals(1, rows.size());
    assertEquals("non_migrants", rows.get(0).get("bucket"));
    assertEquals("01", rows.get(0).get("state_fips"));
    assertEquals(Double.valueOf(14632), rows.get(0).get("agi"));
  }

  @Test void foreignRowThatDiffersFromTheForeignTotalFails() {
    assertThrows(IllegalStateException.class, () -> inflow(INFLOW_URL,
        "01,98,AL,AL Total Migration-Foreign,7,16,54\n01,57,FR,Foreign,8,16,54\n"));
  }

  @Test void unknownStateCodeFails() {
    assertThrows(IllegalStateException.class,
        () -> inflow(INFLOW_URL, "44,72,MA,72,1,1,35\n"));
  }

  @Test void strayRowOfThe1112InflowFileIsDropped() throws IOException {
    List<Map<String, Object>> rows = inflow("https://www.irs.gov/pub/irs-soi/stateinflow1112.csv",
        "44,72,MA,72,1,1,35\n44,25,MA,Massachusetts,20,30,40\n");
    assertEquals(1, rows.size());
  }

  @Test void incomeFileIsUnpivotedByFlowAndAge() throws IOException {
    StringBuilder header = new StringBuilder("statefips,state,state_name,agi_stub");
    StringBuilder line = new StringBuilder("53,WA,Washington,7");
    int value = 0;
    for (String flow : new String[] {"total", "nonmig", "outflow", "inflow", "samest"}) {
      for (int age = 0; age < 7; age++) {
        for (String measure : new String[] {"n1", "n2", "y1_agi", "y2_agi"}) {
          header.append(',').append(flow).append('_').append(measure).append('_').append(age);
          line.append(',').append(value++);
        }
      }
    }
    List<Map<String, Object>> rows = SoiStateMigrationIncomeProvider.parse(
        new BufferedReader(new StringReader(header + "\n" + line + "\n")), "t");
    assertEquals(35, rows.size());
    Map<String, Object> last = rows.get(34);
    assertEquals("same_state", last.get("flow"));
    assertEquals("$200,000 or more", last.get("agi_class"));
    assertEquals("65 and over", last.get("age_class"));
    assertEquals(Long.valueOf(136), last.get("num_returns"));
    assertEquals(Double.valueOf(139), last.get("agi_year2"));
  }

  @Test void incomeFileWithAMissingColumnFails() {
    assertThrows(IOException.class, () -> SoiStateMigrationIncomeProvider.parse(
        new BufferedReader(new StringReader("statefips,agi_stub\n53,0\n")), "t"));
  }
}
