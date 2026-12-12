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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for {@link UsbrRiseReservoirTransformer}. */
@Tag("unit")
class UsbrRiseReservoirTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static String body(int itemId, String dateTime, String result) {
    return "{\"data\":[{\"attributes\":{\"itemId\":" + itemId + ",\"locationId\":3514,"
        + "\"dateTime\":\"" + dateTime + "\",\"result\":" + result
        + ",\"resultAttributes\":{\"resultType\":\"observed\"}}}]}";
  }

  private static RequestContext ctx() {
    return RequestContext.builder().url("https://data.usbr.gov/rise/api/result").build();
  }

  @Test void mapsStorageRow() throws Exception {
    String out = new UsbrRiseReservoirTransformer()
        .transform(body(6124, "2026-12-10T07:00:00+00:00", "7086850"), ctx());
    JsonNode rows = MAPPER.readTree(out);
    assertEquals(1, rows.size());
    assertEquals("Lake Mead", rows.get(0).get("reservoir").asText());
    assertEquals("storage", rows.get(0).get("parameter").asText());
    assertEquals("af", rows.get(0).get("unit").asText());
    assertEquals("2026-12-10", rows.get(0).get("obs_date").asText());
    assertEquals(7086850.0, rows.get(0).get("value").asDouble(), 0.0);
  }

  @Test void skipsNullResults() throws Exception {
    String out = new UsbrRiseReservoirTransformer()
        .transform(body(508, "2024-01-01T07:00:00+00:00", "null"), ctx());
    assertEquals(0, MAPPER.readTree(out).size());
  }

  @Test void unmappedItemThrows() {
    assertThrows(IllegalStateException.class, () -> new UsbrRiseReservoirTransformer()
        .transform(body(1, "2024-01-01T07:00:00+00:00", "1"), ctx()));
  }
}
