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

import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A successful status with an empty body is a failed fetch for a JSON source: it is retried, it
 * fails the request when it persists, and it never becomes a raw cache entry. A 204 is the
 * source's "nothing here" and yields no records.
 *
 * <p>Uses a local {@link HttpServer} on a random port — no network access required.
 */
@Tag("unit")
class HttpSourceEmptyResponseTest {

  @TempDir Path tempDir;

  private HttpServer server;
  private final AtomicInteger hits = new AtomicInteger();

  @BeforeEach void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress(0), 0);
    server.start();
  }

  @AfterEach void stopServer() {
    server.stop(0);
  }

  /** Answers the n-th request with the n-th body; the last body repeats. */
  private void answer(final int status, final String... bodies) {
    server.createContext("/data", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        int n = hits.getAndIncrement();
        byte[] bytes = bodies[Math.min(n, bodies.length - 1)].getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
          out.write(bytes);
        }
      }
    });
  }

  private HttpSource source() {
    Map<String, Object> rateLimit = new LinkedHashMap<String, Object>();
    rateLimit.put("requestsPerSecond", 1000.0);
    rateLimit.put("maxRetries", 2);
    rateLimit.put("retryBackoffMs", 1);
    HttpSourceConfig config = HttpSourceConfig.builder()
        .url("http://localhost:" + server.getAddress().getPort() + "/data")
        .rateLimit(HttpSourceConfig.RateLimitConfig.fromMap(rateLimit))
        .rawCache(
            HttpSourceConfig.RawCacheConfig.fromMap(
                Collections.<String, Object>singletonMap("enabled", true)))
        .build();
    return new HttpSource(config, (HooksConfig) null, new LocalFileStorageProvider(),
        tempDir.resolve("raw").toString(), tempDir.toString());
  }

  private static Map<String, String> variables() {
    Map<String, String> variables = new LinkedHashMap<String, String>();
    variables.put("year", "2018");
    return variables;
  }

  private File cacheFile() {
    return new File(
        HttpSource.buildRawCachePath(tempDir.resolve("raw").toString(), variables(),
            null, 0, false));
  }

  @Test void persistentEmptyBodyFailsAndIsNotCached() {
    answer(200, "");

    IOException e = assertThrows(IOException.class, () -> source().fetch(variables()));

    assertTrue(e.getMessage().startsWith("Empty response body (status 200, not cached)"),
        e.getMessage());
    assertFalse(e.getMessage().contains("HTTP "), e.getMessage());
    assertEquals(3, hits.get());
    assertFalse(cacheFile().exists());
  }

  @Test void emptyBodyIsRetriedUntilTheSourceAnswers() throws IOException {
    answer(200, "", "[{\"a\":1}]");

    assertTrue(source().fetch(variables()).hasNext());

    assertEquals(2, hits.get());
    assertTrue(cacheFile().length() > 0);
  }

  @Test void zeroByteCacheEntryIsRefetched() throws IOException {
    answer(200, "[{\"a\":1}]");
    File cache = cacheFile();
    Files.createDirectories(cache.getParentFile().toPath());
    Files.createFile(cache.toPath());

    assertTrue(source().fetch(variables()).hasNext());

    assertEquals(1, hits.get());
    assertTrue(cache.length() > 0);
  }

  @Test void noContentYieldsNoRecordsAndNoCacheEntry() throws IOException {
    answer(204, "");

    assertFalse(source().fetch(variables()).hasNext());

    assertEquals(1, hits.get());
    assertFalse(cacheFile().exists());
  }
}
