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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for {@link TitleXiiAdvancesTransformer}. */
@Tag("unit")
class TitleXiiAdvancesTransformerTest {

  private static String line(String date, String state, String nbr, String auth, String balance,
      String accrued) {
    return "{\"record_date\":\"" + date + "\",\"state_nm\":\"" + state
        + "\",\"src_line_nbr\":\"" + nbr + "\",\"advance_auth_month_amt\":\"" + auth
        + "\",\"outstanding_advance_bal\":\"" + balance
        + "\",\"interest_accrued_fytd_amt\":\"" + accrued + "\"}";
  }

  private static JsonNode transform(String... lines) throws IOException {
    String response = "{\"data\":[" + String.join(",", lines) + "]}";
    return new ObjectMapper()
        .readTree(new TitleXiiAdvancesTransformer().transform(response, null));
  }

  @Test void repeatIsDropped() throws IOException {
    JsonNode out =
        transform(line("2024-11-21", "Virgin Islands", "4", "0.00", "1.00", "2.00"),
            line("2024-11-21", "Virgin Islands", "5", "0.00", "1.00", "2.00"));
    assertEquals(1, out.size());
    assertFalse(out.get(0).has("src_line_nbr"));
  }

  @Test void indianaLineSixInApril2020IsIllinois() throws IOException {
    JsonNode out =
        transform(line("2020-04-03", "Indiana", "7", "0.00", "0.00", "0.00"),
            line("2020-04-03", "Indiana", "6", "1200000000.00", "0.00", "0.00"));
    assertEquals(2, out.size());
    assertEquals("Indiana", out.get(0).get("state_nm").asText());
    assertEquals("Illinois", out.get(1).get("state_nm").asText());
    assertEquals("1200000000.00", out.get(1).get("advance_auth_month_amt").asText());
  }

  @Test void virginIslandsKeepsTheLowerLine() throws IOException {
    JsonNode out =
        transform(line("2023-10-02", "Virgin Islands", "6", "0.00", "1.00", "12523.57"),
            line("2023-10-02", "Virgin Islands", "5", "0.00", "1.00", "8100.33"));
    assertEquals(1, out.size());
    assertEquals("8100.33", out.get(0).get("interest_accrued_fytd_amt").asText());
  }

  @Test void balanceOnMay18ComesFromTheHigherLine() throws IOException {
    JsonNode out =
        transform(
            line("2022-05-18", "Virgin Islands", "11", "0.00", "99336877.29", "1134682.13"),
            line("2022-05-18", "Virgin Islands", "12", "0.00", "99952145.50", "1134729.07"));
    assertEquals("99952145.50", out.get(0).get("outstanding_advance_bal").asText());
    assertEquals("1134682.13", out.get(0).get("interest_accrued_fytd_amt").asText());
  }

  @Test void unknownDifferingLinesFail() {
    assertThrows(IllegalStateException.class, () ->
        transform(line("2025-03-10", "Virgin Islands", "4", "0.00", "1.00", "2.00"),
            line("2025-03-10", "Virgin Islands", "6", "0.00", "1.00", "3.00")));
    assertThrows(IllegalStateException.class, () ->
        transform(line("2022-06-01", "California", "4", "0.00", "1.00", "2.00"),
            line("2022-06-01", "California", "5", "0.00", "1.00", "3.00")));
  }
}
