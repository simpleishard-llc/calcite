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
package org.apache.calcite.adapter.govdata.housing;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link AcsPumsHomeownersInsuranceProvider}. */
@Tag("unit")
class AcsPumsHomeownersInsuranceProviderTest {

  private static final String HEADER =
      "[[\"INSP\",\"WGTP\",\"TEN\",\"SPORDER\",\"state\"]";

  private static String record(int cost, int weight, String state) {
    return ",\n[\"" + cost + "\",\"" + weight + "\",\"1\",\"1\",\"" + state + "\"]";
  }

  /** State "01" carries the records under test; fifty filler states complete the response. */
  private static String response(String firstState) {
    StringBuilder b = new StringBuilder(HEADER).append(firstState);
    for (int i = 2; i <= AcsPumsHomeownersInsuranceProvider.STATE_COUNT; i++) {
      b.append(record(500, 10, String.format(java.util.Locale.ROOT, "%02d", i)));
    }
    return b.append(']').toString();
  }

  private static InputStream stream(String json) {
    return new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
  }

  @Test void weightsCostsAndLeavesZeroPayersOutOfTheStatistics() throws IOException {
    String records = record(1000, 30, "01") + record(2000, 10, "01")
        + record(4000, 10, "01") + record(0, 50, "01");

    List<Map<String, Object>> rows =
        AcsPumsHomeownersInsuranceProvider.aggregate(stream(response(records)), 2023);

    assertEquals(51, rows.size());
    Map<String, Object> row = rows.get(0);
    assertEquals("01", row.get("state_fips"));
    assertEquals(2023, row.get("year"));
    assertEquals(100L, row.get("owner_households"));
    assertEquals(50L, row.get("households_with_premium"));
    assertEquals(3L, row.get("sample_households_with_premium"));
    assertEquals(1800.0, (Double) row.get("mean_annual_premium_usd"), 1e-9);
    assertEquals(1000, row.get("p25_annual_premium_usd"));
    assertEquals(1000, row.get("median_annual_premium_usd"));
    assertEquals(2000, row.get("p75_annual_premium_usd"));
  }

  @Test void padsStateCodesReturnedWithoutALeadingZero() throws IOException {
    List<Map<String, Object>> rows =
        AcsPumsHomeownersInsuranceProvider.aggregate(
            stream(response(record(500, 10, "1"))), 2010);

    assertEquals("01", rows.get(0).get("state_fips"));
    assertEquals("02", rows.get(1).get("state_fips"));
  }

  @Test void failsWhenAStateIsMissing() {
    String json = HEADER + record(500, 10, "01") + ']';

    IOException e =
        assertThrows(IOException.class,
            () -> AcsPumsHomeownersInsuranceProvider.aggregate(stream(json), 2023));

    assertTrue(e.getMessage().contains("expected 51 states"), e.getMessage());
  }

  @Test void failsOnATruncatedResponse() {
    String json = response(record(500, 10, "01"));

    assertThrows(IOException.class,
        () -> AcsPumsHomeownersInsuranceProvider.aggregate(
            stream(json.substring(0, json.length() - 1)), 2023));
  }

  @Test void failsOnANotApplicableCostForAnOwnerHousehold() {
    String json = response(record(-1, 10, "01"));

    IOException e =
        assertThrows(IOException.class,
            () -> AcsPumsHomeownersInsuranceProvider.aggregate(stream(json), 2023));

    assertTrue(e.getMessage().contains("insurance cost -1"), e.getMessage());
  }
}
