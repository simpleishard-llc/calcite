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

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A 503 is retried up to the circuit-breaker threshold even when the source declares fewer
 * retries, so a short run of 503s does not fail the request.
 *
 * <p>Uses a local {@link HttpServer} on a random port — no network access required.
 */
class HttpSource503RetryTest {

  private HttpServer server;
  private String baseUrl;
  private final AtomicInteger hits = new AtomicInteger();

  @BeforeEach void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress(0), 0);
    baseUrl = "http://localhost:" + server.getAddress().getPort();
    server.start();
  }

  @AfterEach void stopServer() {
    server.stop(0);
  }

  @Test @Tag("unit") void aRunOf503sAsLongAsTheThresholdLessOneIsSurvived() throws IOException {
    server.createContext("/blip", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        int status = hits.incrementAndGet() < OriginCircuitBreaker.THRESHOLD ? 503 : 200;
        byte[] bytes = "[{\"a\":1}]".getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
          out.write(bytes);
        }
      }
    });
    Map<String, Object> responseMap = new LinkedHashMap<String, Object>();
    responseMap.put("format", "JSON");
    Map<String, Object> rateLimit = new LinkedHashMap<String, Object>();
    rateLimit.put("requestsPerSecond", 1000.0);
    rateLimit.put("maxRetries", 3);
    rateLimit.put("retryBackoffMs", 1);
    HttpSource source = new HttpSource(HttpSourceConfig.builder()
        .url(baseUrl + "/blip")
        .response(HttpSourceConfig.ResponseConfig.fromMap(responseMap))
        .rateLimit(HttpSourceConfig.RateLimitConfig.fromMap(rateLimit))
        .build());

    assertTrue(source.fetch(Collections.<String, String>emptyMap()).hasNext());
    assertEquals(OriginCircuitBreaker.THRESHOLD, hits.get());
  }

  @Test @Tag("unit") void theRetryBudgetIsRaisedOnlyForA503WithRetriesEnabled() {
    assertEquals(OriginCircuitBreaker.THRESHOLD, HttpSource.retryBudget(true, 3));
    assertEquals(8, HttpSource.retryBudget(true, 8));
    assertEquals(0, HttpSource.retryBudget(true, 0));
    assertEquals(3, HttpSource.retryBudget(false, 3));
  }
}
