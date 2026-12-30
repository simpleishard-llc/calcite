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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.RequestContext;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Retry and streaming behaviour of the openFDA bulk partition download. */
@Tag("unit")
class OpenFdaBulkDownloadRetryTest {

  private static final String RECORDS = "\"results\":["
      + "{\"safetyreportid\":\"1\",\"receivedate\":\"20240105\"},"
      + "{\"safetyreportid\":\"2\",\"receivedate\":\"20231231\"}]}";

  private String json = "{\"meta\":{\"results\":{\"limit\":2,\"total\":2}}," + RECORDS;
  private final AtomicInteger requests = new AtomicInteger();
  private final AtomicInteger throttled = new AtomicInteger();
  private final AtomicInteger truncated = new AtomicInteger();
  private HttpServer server;
  private String url;
  private String indexUrl;

  @BeforeEach void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/download.json", exchange -> {
      byte[] index = ("{\"results\":{\"drug\":{\"event\":{\"partitions\":[{\"file\":\""
          + url + "drug-event-0001-of-0001.json.zip\"}]}}}}").getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(200, index.length);
      exchange.getResponseBody().write(index);
      exchange.close();
    });
    server.createContext("/drug/", exchange -> {
      int n = requests.incrementAndGet();
      if (n <= throttled.get()) {
        exchange.sendResponseHeaders(429, -1);
        exchange.close();
        return;
      }
      byte[] zip = zip(json);
      exchange.sendResponseHeaders(200, zip.length);
      OutputStream body = exchange.getResponseBody();
      body.write(zip, 0, n <= truncated.get() ? zip.length / 2 : zip.length);
      body.flush();
      exchange.close();
    });
    server.start();
    String host = "http://127.0.0.1:" + server.getAddress().getPort();
    indexUrl = host + "/download.json";
    url = host + "/drug/event/2024q1/";
  }

  @AfterEach void stop() {
    server.stop(0);
  }

  @Test void throttledDownloadIsRetriedAndRequestedOnceOnSuccess() throws Exception {
    throttled.set(3);
    assertEquals(List.of("1", "2"), ids(fetch(4)));
    assertEquals(4, requests.get());
  }

  @Test void truncatedBodyIsDownloadedAgain() throws Exception {
    truncated.set(1);
    assertEquals(List.of("1", "2"), ids(fetch(4)));
    assertEquals(2, requests.get());
  }

  @Test void throttleOutlastingTheRetriesFails() {
    throttled.set(100);
    assertThrows(IOException.class, () -> fetch(2));
    assertEquals(3, requests.get());
  }

  @Test void fileYieldingFewerRecordsThanItDeclaresFails() {
    json = "{\"meta\":{\"results\":{\"limit\":3}}," + RECORDS;
    IOException e = assertThrows(IOException.class, () -> fetch(0));
    assertTrue(e.getMessage().startsWith("Read 2 of the 3 records"), e.getMessage());
  }

  @Test void fileWithoutDeclaredRecordCountFails() {
    json = "{\"meta\":{}," + RECORDS;
    assertThrows(IOException.class, () -> fetch(0));
  }

  private Iterator<Map<String, Object>> fetch(int maxRetries) throws IOException {
    Map<String, Object> rateLimit = new HashMap<>();
    rateLimit.put("maxRetries", maxRetries);
    rateLimit.put("retryBackoffMs", 1);
    return new FdaAdverseEventsResponseTransformer(indexUrl).fetchAndTransform(
        RequestContext.builder()
        .url(url)
        .rateLimit(HttpSourceConfig.RateLimitConfig.fromMap(rateLimit))
        .build());
  }

  private static List<String> ids(Iterator<Map<String, Object>> rows) {
    List<String> ids = new ArrayList<>();
    while (rows.hasNext()) {
      ids.add((String) rows.next().get("safety_report_id"));
    }
    return ids;
  }

  private static byte[] zip(String json) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream out = new ZipOutputStream(bytes)) {
      out.putNextEntry(new ZipEntry("drug-event-0001-of-0001.json"));
      out.write(json.getBytes(StandardCharsets.UTF_8));
      out.closeEntry();
    }
    return bytes.toByteArray();
  }
}
