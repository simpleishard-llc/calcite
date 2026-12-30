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
package org.apache.calcite.adapter.file.etl;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A batched fetch with a failed batch fails as a whole. */
@Tag("unit")
class HttpSourceBatchFailureTest {

  private final AtomicInteger requests = new AtomicInteger();

  private HttpServer server;

  @BeforeEach void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/data", exchange -> {
      boolean first = requests.incrementAndGet() == 1;
      byte[] bytes = (first ? "[{\"id\":\"a\"}]" : "down").getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(first ? 200 : 500, bytes.length);
      try (OutputStream out = exchange.getResponseBody()) {
        out.write(bytes);
      }
    });
    server.start();
  }

  @AfterEach void stopServer() {
    server.stop(0);
  }

  @Test void failedBatchFailsTheFetch() {
    Map<String, Object> batching = new HashMap<String, Object>();
    batching.put("field", "ids");
    batching.put("source", "/etl/batched-fetch-ids.json");
    batching.put("path", "ids");
    batching.put("size", 2);
    Map<String, Object> rateLimit = new HashMap<String, Object>();
    rateLimit.put("maxRetries", 0);
    HttpSourceConfig config = HttpSourceConfig.builder()
        .url("http://127.0.0.1:" + server.getAddress().getPort() + "/data")
        .method(HttpSourceConfig.HttpMethod.POST)
        .body(new HashMap<String, Object>())
        .batching(HttpSourceConfig.BatchConfig.fromMap(batching))
        .rateLimit(HttpSourceConfig.RateLimitConfig.fromMap(rateLimit))
        .build();
    HttpSource source = new HttpSource(config);

    IOException e =
        assertThrows(IOException.class,
            () -> source.fetch(Collections.singletonMap("type", "t")));
    assertTrue(e.getMessage().startsWith("Batch 2/2 failed"), e.getMessage());
  }
}
