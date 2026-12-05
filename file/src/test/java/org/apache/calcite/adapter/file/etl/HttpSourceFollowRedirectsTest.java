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
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * With {@code followRedirects: false} a redirected request fails, so the body of the redirect
 * target is never taken for the requested object.
 */
@Tag("unit")
class HttpSourceFollowRedirectsTest {

  private static final int MAX_RETRIES = 2;

  private HttpServer server;
  private String base;
  private final AtomicInteger requested = new AtomicInteger();
  private final AtomicInteger redirectTarget = new AtomicInteger();

  @BeforeEach void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress(0), 0);
    base = "http://localhost:" + server.getAddress().getPort();
    server.createContext("/requested", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        requested.incrementAndGet();
        exchange.getResponseHeaders().add("Location", base + "/other");
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
      }
    });
    server.createContext("/other", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        redirectTarget.incrementAndGet();
        byte[] bytes = "[{\"id\":1}]".getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, bytes.length);
        OutputStream out = exchange.getResponseBody();
        out.write(bytes);
        out.close();
      }
    });
    server.start();
  }

  @AfterEach void stopServer() {
    server.stop(0);
  }

  private HttpSourceConfig config(Boolean followRedirects) {
    Map<String, Object> response = new LinkedHashMap<String, Object>();
    response.put("format", "JSON");
    Map<String, Object> rateLimit = new LinkedHashMap<String, Object>();
    rateLimit.put("maxRetries", MAX_RETRIES);
    rateLimit.put("retryBackoffMs", 1);
    rateLimit.put("retryOn", Collections.singletonList(302));
    Map<String, Object> map = new LinkedHashMap<String, Object>();
    map.put("url", base + "/requested");
    map.put("response", response);
    map.put("rateLimit", rateLimit);
    if (followRedirects != null) {
      map.put("followRedirects", followRedirects);
    }
    return HttpSourceConfig.fromMap(map);
  }

  @Test void redirectIsFollowedByDefault() throws IOException {
    Iterator<Map<String, Object>> rows =
        new HttpSource(config(null)).fetch(Collections.<String, String>emptyMap());

    assertEquals(1, ((Number) rows.next().get("id")).intValue());
    assertEquals(1, redirectTarget.get());
  }

  @Test void redirectFailsAfterRetriesWhenNotFollowed() {
    HttpSource source = new HttpSource(config(Boolean.FALSE));

    Exception e = assertThrows(Exception.class, () -> {
      Iterator<Map<String, Object>> rows = source.fetch(Collections.<String, String>emptyMap());
      rows.hasNext();
    });

    assertTrue(e.getMessage().contains("302"), e.getMessage());
    assertEquals(1 + MAX_RETRIES, requested.get());
    assertEquals(0, redirectTarget.get());
  }

  @Test void nonBooleanValueIsRejected() {
    Map<String, Object> map = new LinkedHashMap<String, Object>();
    map.put("url", base + "/requested");
    map.put("followRedirects", "no");

    assertThrows(IllegalArgumentException.class, () -> HttpSourceConfig.fromMap(map));
  }
}
