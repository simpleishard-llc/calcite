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

import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.RequestContext;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** A weight or quantity that Comtrade sends as 0 or null is not published, and is stored as null. */
@Tag("unit")
class ComtradeTransformerMeasureTest {

  @Test void aZeroOrMissingMeasureIsNullAndAPublishedOneIsKept() throws Exception {
    final byte[] body = ("{\"count\":3,\"data\":["
        + "{\"partnerCode\":0,\"cmdCode\":\"283620\",\"primaryValue\":341979415,"
        + "\"netWgt\":0.0,\"qty\":0.0},"
        + "{\"partnerCode\":0,\"cmdCode\":\"283630\",\"primaryValue\":195929741,"
        + "\"netWgt\":null,\"qty\":0},"
        + "{\"partnerCode\":0,\"cmdCode\":\"283640\",\"primaryValue\":254647578,"
        + "\"netWgt\":1378582010.921,\"qty\":12.5}"
        + "],\"error\":\"\"}").getBytes(StandardCharsets.UTF_8);
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/data", exchange -> {
      exchange.getResponseHeaders().add("Content-Type", "application/json");
      exchange.sendResponseHeaders(200, body.length);
      OutputStream out = exchange.getResponseBody();
      out.write(body);
      exchange.close();
    });
    server.start();
    try {
      Map<String, Object> rl = new HashMap<String, Object>();
      rl.put("requestsPerSecond", 1000);
      rl.put("maxRetries", 0);
      rl.put("retryBackoffMs", 1);
      ComtradeTransformer.resetCappedReporters();
      Iterator<Map<String, Object>> rows = new ComtradeTransformer().fetchAndTransform(
          RequestContext.builder()
              .url("http://127.0.0.1:" + server.getAddress().getPort()
                  + "/data?reporterCode=156&maxRecords=100")
              .rateLimit(HttpSourceConfig.RateLimitConfig.fromMap(rl))
              .build());

      Map<String, Object> zero = rows.next();
      assertNull(zero.get("net_weight_kg"));
      assertNull(zero.get("quantity"));
      assertEquals(341979415d, zero.get("trade_value_usd"));

      Map<String, Object> missing = rows.next();
      assertNull(missing.get("net_weight_kg"));
      assertNull(missing.get("quantity"));

      Map<String, Object> published = rows.next();
      assertEquals(1378582010.921d, published.get("net_weight_kg"));
      assertEquals(12.5d, published.get("quantity"));
    } finally {
      server.stop(0);
    }
  }
}
