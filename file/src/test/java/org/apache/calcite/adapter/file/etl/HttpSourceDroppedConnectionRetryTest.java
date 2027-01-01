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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A stream or connection the server drops, and a CDN's 520-524 answers, are retried within the
 * configured limit.
 */
@Tag("unit")
class HttpSourceDroppedConnectionRetryTest {

  private static final int MAX_RETRIES = 2;

  private static HttpSource source(String url) {
    Map<String, Object> rateLimit = new HashMap<String, Object>();
    rateLimit.put("maxRetries", MAX_RETRIES);
    rateLimit.put("retryBackoffMs", 1);
    return new HttpSource(HttpSourceConfig.builder()
        .url(url)
        .rateLimit(HttpSourceConfig.RateLimitConfig.fromMap(rateLimit))
        .build());
  }

  private static boolean shouldRetry(IOException e) throws Exception {
    Method m = HttpSource.class.getDeclaredMethod("shouldRetry", IOException.class,
        HttpSourceConfig.RateLimitConfig.class);
    m.setAccessible(true);
    return (Boolean) m.invoke(source("https://api.example.com/data"), e,
        HttpSourceConfig.RateLimitConfig.defaults());
  }

  @Test void http2StreamResetAndGoAwayAreRetried() throws Exception {
    assertTrue(shouldRetry(new IOException("Received RST_STREAM: Internal error")));
    assertTrue(shouldRetry(new IOException("/10.0.0.1:443: GOAWAY received")));
    assertTrue(shouldRetry(new IOException("EOF reached while reading")));
  }

  @Test void cdnOriginFailuresAreRetried() throws Exception {
    for (int status = 520; status <= 524; status++) {
      assertTrue(shouldRetry(new IOException("HTTP " + status + ": error code: " + status)));
    }
    assertFalse(shouldRetry(new IOException("HTTP 525: handshake failed")));
    assertFalse(shouldRetry(new IOException("HTTP 400: bad request")));
  }

  @Test void status520OnceThenSuccessReturnsTheRows() throws Exception {
    AtomicInteger requests = new AtomicInteger();
    HttpServer server = server(requests, 1);
    try {
      assertTrue(source(url(server)).fetch(new HashMap<String, String>()).hasNext());
      assertEquals(2, requests.get());
    } finally {
      server.stop(0);
    }
  }

  @Test void status520OnEveryAttemptFailsAfterTheLimit() throws Exception {
    AtomicInteger requests = new AtomicInteger();
    HttpServer server = server(requests, Integer.MAX_VALUE);
    try {
      HttpSource source = source(url(server));
      assertThrows(IOException.class, () -> source.fetch(new HashMap<String, String>()));
      assertEquals(MAX_RETRIES + 1, requests.get());
    } finally {
      server.stop(0);
    }
  }

  @Test void connectionClosedOnEveryAttemptFailsAfterTheLimit() throws Exception {
    AtomicInteger connections = new AtomicInteger();
    try (ServerSocket server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
      Thread acceptor = new Thread(() -> {
        while (!server.isClosed()) {
          try (Socket socket = server.accept()) {
            connections.incrementAndGet();
            // Read the request, then close without answering.
            socket.getInputStream().read(new byte[8192]);
          } catch (IOException e) {
            if (!server.isClosed()) {
              throw new IllegalStateException(e);
            }
          }
        }
      });
      acceptor.setDaemon(true);
      acceptor.start();
      HttpSource source = source("http://127.0.0.1:" + server.getLocalPort() + "/data");
      IOException e = assertThrows(IOException.class,
          () -> source.fetch(new HashMap<String, String>()));
      assertTrue(shouldRetry(e), e.toString());
      assertTrue(connections.get() >= MAX_RETRIES + 1, "connections: " + connections.get());
    }
  }

  private static String url(HttpServer server) {
    return "http://127.0.0.1:" + server.getAddress().getPort() + "/data";
  }

  /** Answers 520 to the first {@code failures} requests, then one row. */
  private static HttpServer server(AtomicInteger requests, int failures) throws IOException {
    HttpServer server =
        HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext("/data", exchange -> {
      boolean fail = requests.incrementAndGet() <= failures;
      byte[] body = (fail ? "error code: 520" : "[{\"id\":1}]").getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(fail ? 520 : 200, body.length);
      try (OutputStream out = exchange.getResponseBody()) {
        out.write(body);
      }
    });
    server.start();
    return server;
  }
}
