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
package org.apache.calcite.adapter.govdata.environment;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link BorReservoirTransformer}. */
@Tag("unit")
class BorReservoirTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static RequestContext ctx(String type) {
    Map<String, String> dims = new HashMap<String, String>();
    dims.put("type", type);
    dims.put("state_abbr", "CO");
    return RequestContext.builder().url("https://wcc.sc.egov.usda.gov/awdbRestApi")
        .dimensionValues(dims).build();
  }

  private static String data(String element, String unit, String values) {
    return "[{\"stationTriplet\":\"09009010:CO:BOR\",\"data\":[{\"stationElement\":"
        + "{\"elementCode\":\"" + element + "\",\"storedUnitCode\":\"" + unit + "\"},"
        + "\"values\":" + values + "}]}]";
  }

  @Test void mapsStorageRows() throws Exception {
    String out = new BorReservoirTransformer().transform(
        data("RESC", "ac_ft",
            "[{\"date\":\"2025-01-01\",\"value\":524424},{\"date\":\"2025-01-02\"}]"),
        ctx("bor_reservoir_storage"));
    JsonNode rows = MAPPER.readTree(out);
    assertEquals(1, rows.size());
    assertEquals("09009010:CO:BOR", rows.get(0).get("station_id").asText());
    assertEquals("CO", rows.get(0).get("state_abbr").asText());
    assertEquals("2025-01-01", rows.get(0).get("date").asText());
    assertEquals(2025, rows.get(0).get("year").asInt());
    assertEquals(524424.0, rows.get(0).get("storage_af").asDouble(), 0.0);
  }

  @Test void unexpectedUnitThrows() {
    assertThrows(IllegalStateException.class, () -> new BorReservoirTransformer().transform(
        data("RESC", "m3", "[{\"date\":\"2025-01-01\",\"value\":1}]"),
        ctx("bor_reservoir_storage")));
  }

  @Test void unexpectedElementThrows() {
    assertThrows(IllegalStateException.class, () -> new BorReservoirTransformer().transform(
        data("WTEQ", "in", "[{\"date\":\"2025-01-01\",\"value\":1}]"),
        ctx("bor_reservoir_storage")));
  }

  @Test void mapsStation() throws Exception {
    String body = "[{\"stationTriplet\":\"09009010:CO:BOR\",\"stationId\":\"09009010\","
        + "\"stateCode\":\"CO\",\"name\":\"Blue Mesa Reservoir\",\"countyName\":\"Gunnison\","
        + "\"huc\":\"140200020103\",\"elevation\":7519.0,\"latitude\":38.45,"
        + "\"longitude\":-107.33,\"beginDate\":\"1965-10-01 00:00\","
        + "\"endDate\":\"2100-01-01 00:00\"}]";
    JsonNode rows = MAPPER.readTree(
        new BorReservoirTransformer().transform(body, ctx("bor_reservoir_station")));
    assertEquals(1, rows.size());
    assertEquals("Blue Mesa Reservoir", rows.get(0).get("station_name").asText());
    assertEquals("14020002", rows.get(0).get("huc8").asText());
    assertEquals("1965-10-01", rows.get(0).get("begin_date").asText());
    assertTrue(rows.get(0).get("end_date").isNull());
  }
}
