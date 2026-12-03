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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link ConsumerExpenditureProvider}. */
@Tag("unit")
class ConsumerExpenditureProviderTest {

  private static final String ID = "CXUTOTALEXPLB0102M";

  private static String response(String status, String message, String value) {
    return "{\"status\":\"" + status + "\",\"message\":[" + message + "],\"Results\":{\"series\":["
        + "{\"seriesID\":\"" + ID + "\",\"catalog\":{\"item\":\"Average annual expenditures\","
        + "\"measure_data_type\":\"Expenditures\",\"series_title\":\"Average annual expenditures"
        + " by Income Quintiles: Lowest 20 percent income quintile\"},\"data\":["
        + "{\"year\":\"2025\",\"period\":\"A01\",\"value\":\"" + value + "\","
        + "\"footnotes\":[{\"code\":\"6\"}]}]}]}}";
  }

  @Test void parsesSeriesIntoRow() throws IOException {
    List<Map<String, Object>> rows = ConsumerExpenditureProvider.parse(
        response("REQUEST_SUCCEEDED", "", "37935"), Collections.singletonList(ID));
    Map<String, Object> row = rows.get(0);
    assertEquals("TOTALEXP", row.get("item_code"));
    assertEquals("LB01", row.get("demographic_code"));
    assertEquals("02", row.get("characteristic_code"));
    assertEquals("Lowest 20 percent income quintile", row.get("characteristic_name"));
    assertEquals(2025, row.get("year"));
    assertEquals(37935.0, row.get("value"));
    assertEquals("6", row.get("footnotes"));
  }

  @Test void unpublishedEstimateIsNull() throws IOException {
    assertNull(ConsumerExpenditureProvider.parse(response("REQUEST_SUCCEEDED", "", "-"),
        Collections.singletonList(ID)).get(0).get("value"));
  }

  @Test void refusedRequestFails() {
    assertThrows(IOException.class, () -> ConsumerExpenditureProvider.parse(
        response("REQUEST_NOT_PROCESSED", "\"daily threshold\"", "1"),
        Collections.singletonList(ID)));
  }

  @Test void unknownSeriesMessageFails() {
    assertThrows(IOException.class, () -> ConsumerExpenditureProvider.parse(
        response("REQUEST_SUCCEEDED", "\"Series does not exist for Series CXUXLB0101M\"", "1"),
        Collections.singletonList(ID)));
  }

  @Test void omittedSeriesFails() {
    assertThrows(IOException.class, () -> ConsumerExpenditureProvider.parse(
        response("REQUEST_SUCCEEDED", "", "1"), Arrays.asList(ID, "CXUFOODTOTLLB0102M")));
  }

  @Test void seriesListIsCrossProductOfItemsAndCharacteristics() throws IOException {
    List<String> ids = ConsumerExpenditureProvider.seriesIds(
        ConsumerExpenditureProvider.readSeriesResource());
    assertEquals(34 * 28 - 13, ids.size());
    assertFalse(ids.contains("CXUGASFUELLB0202M"));
    assertTrue(ids.contains("CXUGASFUELLB0218M"));
    assertEquals("CXUTOTALEXPLB0101M", ids.get(0));
  }
}
