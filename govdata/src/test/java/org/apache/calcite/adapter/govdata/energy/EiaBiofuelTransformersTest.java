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

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for the EIA biofuel supply, feedstock and capacity transformers. */
@Tag("unit")
class EiaBiofuelTransformersTest {

  private static final ObjectMapper M = new ObjectMapper();
  private static final RequestContext CTX = RequestContext.builder()
      .url("https://api.eia.gov/v2/petroleum/pnp/test/data/")
      .build();

  private static List<Map<String, Object>> supply(String id, String data) throws Exception {
    return new EiaBiofuelSupplyBulkTransformer().rowsForSeries(M.readTree(
        "{\"series_id\":\"" + id + "\",\"name\":\"n\",\"units\":\"Thousand Barrels\","
            + "\"data\":" + data + "}"));
  }

  @Test void supplyExplodesMonthsAndSkipsUnpublishedOnes() throws Exception {
    List<Map<String, Object>> rows = supply("TOTAL.B1TCPUS.M",
        "[[\"202608\",5000.5],[\"201102\",\"NA\"],[\"201101\",\"-\"]]");
    assertEquals(1, rows.size());
    Map<String, Object> row = rows.get(0);
    assertEquals("B1TCPUS", row.get("msn"));
    assertEquals("renewable_diesel", row.get("fuel"));
    assertEquals("consumption", row.get("measure"));
    assertEquals("2026-08", row.get("period"));
    assertEquals(2026, row.get("year"));
    assertEquals(8, row.get("month"));
    assertEquals(5000.5, row.get("value"));
  }

  @Test void supplyNamesDistillateAndEmissionMeasures() {
    assertEquals("product_supplied", EiaBiofuelSupplyBulkTransformer.measureOf("DFTCPUS"));
    assertEquals("co2_emissions", EiaBiofuelSupplyBulkTransformer.measureOf("BDTCEUS"));
    assertEquals("stocks", EiaBiofuelSupplyBulkTransformer.measureOf("BDPSPUS"));
    assertThrows(IllegalStateException.class,
        () -> EiaBiofuelSupplyBulkTransformer.measureOf("BDZZPUS"));
  }

  @Test void supplyIgnoresOtherSeriesAndAnnualFrequency() throws Exception {
    assertTrue(supply("TOTAL.BDTCPUS.A", "[[\"2025\",1]]").isEmpty());
    assertTrue(supply("TOTAL.BFPRBUS.M", "[[\"202601\",1]]").isEmpty());
  }

  @Test void supplyRejectsUnknownValueMarker() {
    assertThrows(IllegalStateException.class,
        () -> supply("TOTAL.BDTCPUS.M", "[[\"202601\",\"W\"]]"));
  }

  @Test void feedstockRowsCarryPlantTypeAndNullValue() throws Exception {
    String response = "{\"response\":{\"data\":[{\"period\":\"2026-08\","
        + "\"product\":\"EPOOBDSOR\",\"product-name\":\"Soybean Oil Renewable Diesel Plants \","
        + "\"series\":\"S1\",\"series-description\":\"d\",\"value\":\"625\",\"units\":\"MMLB\"},"
        + "{\"period\":\"2026-08\",\"product\":\"EPOOBDAL\",\"product-name\":\"Algae\","
        + "\"series\":\"S2\",\"series-description\":\"d\",\"value\":null,\"units\":\"MMLB\"}]}}";
    JsonNode out = M.readTree(new EiaBiofuelFeedstockTransformer().transform(response, CTX));
    assertEquals(2, out.size());
    assertEquals("renewable_diesel", out.get(0).get("plant_type").asText());
    assertEquals("Soybean Oil Renewable Diesel Plants",
        out.get(0).get("feedstock_name").asText());
    assertEquals(625.0, out.get(0).get("input_million_pounds").asDouble());
    assertEquals(8, out.get(0).get("month").asInt());
    assertEquals("all", out.get(1).get("plant_type").asText());
    assertTrue(out.get(1).get("input_million_pounds").isNull());
  }

  @Test void capacityRowsTakeFuelFromProduct() throws Exception {
    String response = "{\"response\":{\"data\":[{\"period\":\"2026-09\","
        + "\"product\":\"EPOORDB\",\"product-name\":\"Biodiesel\",\"series\":\"S1\","
        + "\"value\":\"1895\",\"units\":\"MMGL\"}]}}";
    JsonNode row =
        M.readTree(new EiaBiofuelCapacityTransformer().transform(response, CTX)).get(0);
    assertEquals("EPOORDB", row.get("fuel_code").asText());
    assertEquals("Biodiesel", row.get("fuel_name").asText());
    assertEquals(1895.0, row.get("capacity_million_gallons_per_year").asDouble());
    assertEquals(2026, row.get("year").asInt());
  }
}
