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
package org.apache.calcite.adapter.govdata.energy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for {@link IaeaPrisReactorProvider} parsing. */
@Tag("unit")
class IaeaPrisReactorProviderTest {

  private static final String VOGTLE_3 = "{\"id\":1001,\"unitName\":\"VOGTLE-3\","
      + "\"alternateName\":null,\"countryCode\":\"US\",\"countryName\":\"United States\","
      + "\"regionName\":\"North America\",\"siteName\":\"VOGTLE\",\"statusCode\":\"1O\","
      + "\"statusName\":\"Operational\",\"typeCode\":\"PWR\",\"typeName\":\"PWR\","
      + "\"model\":\"AP-1000\",\"operatorName\":\"SNC\",\"ownerName\":\"GPC\","
      + "\"reactorSupplierName\":\"WH\",\"thermalPower\":3400,"
      + "\"grossElectricalCapacity\":1250,\"netElectricalCapacity\":1117,"
      + "\"designNetElectricalCapacity\":1117,\"constructionLicenseDate\":null,"
      + "\"constructionDate\":\"2013-03-02T00:00:00\","
      + "\"criticalityDate\":\"2023-03-06T00:00:00\",\"gridDate\":\"2023-03-31T00:00:00\","
      + "\"commercialDate\":\"2023-07-31T00:00:00\",\"latestSuspendedOperationsDate\":null,"
      + "\"latestRestartOperationsDate\":null,\"shutdownDate\":null,"
      + "\"decommissioningStartDate\":null,\"decommissioningEndDate\":null,"
      + "\"latestOperatingLicenseDate\":null}";

  private static byte[] items(String body) {
    return ("{\"items\":[" + body + "]}").getBytes(StandardCharsets.UTF_8);
  }

  @Test void parsesReactorDatesAndCapacity() throws IOException {
    Map<String, Object> row = IaeaPrisReactorProvider.parseReactors(items(VOGTLE_3), "u").get(0);
    assertEquals(1001, row.get("reactor_id"));
    assertEquals("2023-03-31", row.get("grid_connection_date"));
    assertEquals("2023-07-31", row.get("commercial_operation_date"));
    assertEquals(2023, row.get("grid_connection_year"));
    assertEquals(1117.0, row.get("net_capacity_mwe"));
    assertNull(row.get("permanent_shutdown_date"));
    assertNull(row.get("alternate_name"));
  }

  @Test void movesForecastDatesOfUnbuiltUnitsToExpectedColumns() throws IOException {
    String building = VOGTLE_3.replace("\"statusCode\":\"1O\"", "\"statusCode\":\"2C\"");
    Map<String, Object> row = IaeaPrisReactorProvider.parseReactors(items(building), "u").get(0);
    assertNull(row.get("grid_connection_date"));
    assertNull(row.get("grid_connection_year"));
    assertNull(row.get("commercial_operation_date"));
    assertEquals("2023-03-31", row.get("expected_grid_connection_date"));
    assertEquals("2023-07-31", row.get("expected_commercial_operation_date"));
    assertEquals("2013-03-02", row.get("construction_start_date"));
  }

  @Test void parsesCountryCodes() throws IOException {
    assertEquals(Arrays.asList("US", "CN"),
        IaeaPrisReactorProvider.parseCountryCodes(
            items("{\"countryCode\":\"US\"},{\"countryCode\":\"CN\"}"), "u"));
  }

  @Test void failsOnEmptyCountryList() {
    assertThrows(IOException.class,
        () -> IaeaPrisReactorProvider.parseCountryCodes(items(""), "u"));
  }

  @Test void failsWhenAFieldDisappears() {
    String renamed = VOGTLE_3.replace("\"gridDate\"", "\"gridConnection\"");
    assertThrows(IOException.class,
        () -> IaeaPrisReactorProvider.parseReactors(items(renamed), "u"));
  }

  @Test void failsOnUnparseableDate() {
    String bad = VOGTLE_3.replace("2023-03-31T00:00:00", "31/03/2023");
    assertThrows(IOException.class,
        () -> IaeaPrisReactorProvider.parseReactors(items(bad), "u"));
  }

  @Test void failsOnErrorBody() {
    assertThrows(IOException.class, () -> IaeaPrisReactorProvider.parseReactors(
        "{\"status\":404}".getBytes(StandardCharsets.UTF_8), "u"));
  }
}
