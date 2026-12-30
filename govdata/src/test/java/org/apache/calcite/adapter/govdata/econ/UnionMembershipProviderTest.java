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
package org.apache.calcite.adapter.govdata.econ;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link UnionMembershipProvider}. */
@Tag("unit")
class UnionMembershipProviderTest {

  private static final String NATIONAL = "LUU0204899600";
  private static final String ALABAMA = "LUU0204899601";

  private static Map<String, Map<String, String>> attributes() throws IOException {
    return UnionMembershipProvider.seriesAttributes(UnionMembershipProvider.readSeriesResource());
  }

  private static String response(String message, String period, String value) {
    return "{\"status\":\"REQUEST_SUCCEEDED\",\"message\":[" + message + "],\"Results\":{\"series\":["
        + "{\"seriesID\":\"" + ALABAMA + "\",\"data\":[{\"year\":\"2024\",\"period\":\"" + period
        + "\",\"value\":\"" + value + "\",\"footnotes\":[{}]}]}]}}";
  }

  @Test void resourceHasNoDuplicateSeries() throws IOException {
    assertEquals(805, attributes().size());
  }

  @Test void classifiesGrouping() throws IOException {
    Map<String, Map<String, String>> a = attributes();
    assertEquals("national", a.get(NATIONAL).get("grouping"));
    assertEquals("state", a.get(ALABAMA).get("grouping"));
    assertEquals("Alabama", a.get(ALABAMA).get("stateName"));
    assertEquals("member", a.get(ALABAMA).get("union_status"));
    assertEquals("percent", a.get(ALABAMA).get("unit"));
  }

  @Test void parsesSeriesIntoRow() throws IOException {
    List<Map<String, Object>> rows = UnionMembershipProvider.parse(
        response("", "A01", "6.6"), Collections.singletonList(ALABAMA), attributes());
    Map<String, Object> row = rows.get(0);
    assertEquals(2024, row.get("year"));
    assertEquals("state", row.get("grouping"));
    assertEquals("01", row.get("state_fips"));
    assertEquals(6.6, row.get("value"));
    assertEquals("percent", row.get("unit"));
    assertEquals("member", row.get("union_status"));
    assertEquals(false, row.get("hispanic"));
    assertNull(row.get("footnotes"));
  }

  @Test void unpublishedEstimateIsNull() throws IOException {
    assertNull(UnionMembershipProvider.parse(response("", "A01", "-"),
        Collections.singletonList(ALABAMA), attributes()).get(0).get("value"));
  }

  @Test void noDataMessageIsNotAnError() throws IOException {
    assertTrue(UnionMembershipProvider.parse(
        response("\"No Data Available for Series " + ALABAMA + " Year: 1983\"", "A01", "6.6"),
        Collections.singletonList(ALABAMA), attributes()).size() == 1);
  }

  @Test void otherMessageFails() {
    assertThrows(IOException.class, () -> UnionMembershipProvider.parse(
        response("\"Series does not exist for Series " + ALABAMA + "\"", "A01", "6.6"),
        Collections.singletonList(ALABAMA), attributes()));
  }

  @Test void nonAnnualPeriodFails() {
    assertThrows(IOException.class, () -> UnionMembershipProvider.parse(
        response("", "M01", "6.6"), Collections.singletonList(ALABAMA), attributes()));
  }

  @Test void unansweredSeriesFails() {
    assertThrows(IOException.class, () -> UnionMembershipProvider.parse(
        response("", "A01", "6.6"), java.util.Arrays.asList(ALABAMA, NATIONAL), attributes()));
  }

  @Test void everySeriesIsPercentOrThousands() throws IOException {
    for (Map<String, String> a : attributes().values()) {
      assertFalse(a.get("grouping").isEmpty());
      assertTrue("percent".equals(a.get("unit")) || "thousands".equals(a.get("unit")));
    }
  }
}
