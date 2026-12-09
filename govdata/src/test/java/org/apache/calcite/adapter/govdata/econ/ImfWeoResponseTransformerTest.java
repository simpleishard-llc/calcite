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

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link ImfWeoResponseTransformer}. */
@Tag("unit")
class ImfWeoResponseTransformerTest {

  private static final String COUNTRIES =
      "{\"countries\":{\"IRN\":{\"label\":\"Iran\"},\"USA\":{\"label\":\"United States\"}}}";

  private static String transform(String response) throws Exception {
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/external/datamapper/api/v1/countries", ex -> {
      byte[] body = COUNTRIES.getBytes(StandardCharsets.UTF_8);
      ex.sendResponseHeaders(200, body.length);
      ex.getResponseBody().write(body);
      ex.close();
    });
    server.start();
    try {
      RequestContext context = RequestContext.builder()
          .url("http://127.0.0.1:" + server.getAddress().getPort()
              + "/external/datamapper/api/v1/NGDP_RPCH")
          .dimensionValues(Collections.singletonMap("indicator", "NGDP_RPCH"))
          .build();
      return new ImfWeoResponseTransformer().transform(response, context);
    } finally {
      server.stop(0);
    }
  }

  @Test void flattensAreasAndYearsAndFlagsAggregates() throws Exception {
    JsonNode rows = new ObjectMapper().readTree(transform(
        "{\"values\":{\"NGDP_RPCH\":{\"IRN\":{\"2025\":1.0,\"2026\":-7.6},"
            + "\"WEOWORLD\":{\"2026\":3.1}}}}"));
    assertEquals(3, rows.size());
    JsonNode iran2026 = null;
    for (JsonNode row : rows) {
      if ("IRN".equals(row.path("country_code").asText()) && row.path("year").asInt() == 2026) {
        iran2026 = row;
      }
      if ("WEOWORLD".equals(row.path("country_code").asText())) {
        assertTrue(row.path("is_aggregate").asBoolean());
      }
    }
    assertEquals(-7.6, iran2026.path("value").asDouble(), 0.0);
    assertEquals(false, iran2026.path("is_aggregate").asBoolean());
  }

  @Test void emptyIndicatorFails() {
    assertThrows(IllegalStateException.class,
        () -> transform("{\"values\":{\"NGDP_RPCH\":{}}}"));
    assertThrows(IllegalStateException.class, () -> transform("{\"values\":{}}"));
  }

  @Test void nonJsonFails() {
    assertThrows(IllegalStateException.class, () -> transform("<html>Access Denied</html>"));
  }
}
