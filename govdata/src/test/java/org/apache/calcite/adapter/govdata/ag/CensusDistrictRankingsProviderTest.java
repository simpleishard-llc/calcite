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
package org.apache.calcite.adapter.govdata.ag;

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

/** Parses the fixed-width CDRANK.txt layout. */
@Tag("unit")
class CensusDistrictRankingsProviderTest {

  private static final String RULE = "------------------------------------------------";

  private static String table(String body) {
    return "Table 19.  Cropland Harvested\n"
        + "           Ranking of Congressional Districts by Acres Harvested:  2022\n"
        + "[For meaning of abbreviations and symbols, see introductory text.]\n"
        + RULE + "\n"
        + "          :     Congressional     :        :        :        \n"
        + "   State  :       district        :  Rank 2/  :   Acres  :  Farms  \n"
        + RULE + "\n" + body;
  }

  private static List<Map<String, Object>> parse(String text) throws IOException {
    return CensusDistrictRankingsProvider.parse(new BufferedReader(new StringReader(text)), "t");
  }

  @Test void parsesNumberedAndAtLargeDistricts() throws IOException {
    List<Map<String, Object>> rows = parse(table(
        "North Dakota 1/ ..................................:   At Large     1     21,824,571    17,131\n"
        + "Nebraska .........................................:      3      3     14,721,439    23,630\n"));
    assertEquals(2, rows.size());
    Map<String, Object> nd = rows.get(0);
    assertEquals(2022, nd.get("year"));
    assertEquals(19, nd.get("table_no"));
    assertEquals("Acres Harvested", nd.get("ranking_basis"));
    assertEquals("Acres", nd.get("value_label"));
    assertEquals("acres", nd.get("value_unit"));
    assertEquals("At Large", nd.get("congressional_district"));
    assertEquals("3800", nd.get("cd_fips"));
    assertEquals(21824571.0, nd.get("value"));
    assertEquals(17131, nd.get("farms"));
    assertEquals("3103", rows.get(1).get("cd_fips"));
  }

  @Test void suppressedValuesBecomeFlags() throws IOException {
    List<Map<String, Object>> rows = parse(table(
        "Virginia .........................................:      6    (D)     (D)    646\n"
        + "Florida ..........................................:     27    365     (Z)    12\n"));
    assertNull(rows.get(0).get("value"));
    assertEquals("D", rows.get(0).get("value_flag"));
    assertNull(rows.get(0).get("rank"));
    assertEquals("Z", rows.get(1).get("value_flag"));
    assertEquals(646, rows.get(0).get("farms"));
  }

  @Test void continuationPagesAreRead() throws IOException {
    String page2 = table("Georgia ..........................................:      8     64   1,036,513   5\n")
        .replace("2022\n", "2022 (continued)\n");
    List<Map<String, Object>> rows = parse(
        table("Nebraska .........................................:      3      3     14,721,439    23,630\n")
        + "\r\n" + page2);
    assertEquals(2, rows.size());
    assertEquals(64, rows.get(1).get("rank"));
  }

  @Test void unknownStateFails() {
    assertThrows(IOException.class, () -> parse(table(
        "Atlantis .........................................:      1      1     5     5\n")));
  }
}
