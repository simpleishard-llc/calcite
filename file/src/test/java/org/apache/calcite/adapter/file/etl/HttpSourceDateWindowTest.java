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
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A {@code dateWindows} source requests a year in windows and concatenates the arrays. */
@Tag("unit")
class HttpSourceDateWindowTest {

  private final List<String> queries = Collections.synchronizedList(new ArrayList<String>());
  private HttpServer server;
  private String body;
  private int failuresLeft;

  @BeforeEach void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/data", exchange -> {
      String query = exchange.getRequestURI().getQuery();
      queries.add(query);
      int status = 200;
      String response = body != null ? body : "[{\"q\":\"" + query + "\"}]";
      if (failuresLeft > 0 && query.contains("begin=2024-04-01")) {
        failuresLeft--;
        status = 500;
        response = "";
      }
      byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
      try (OutputStream out = exchange.getResponseBody()) {
        out.write(bytes);
      }
    });
    server.start();
  }

  @AfterEach void stop() {
    server.stop(0);
  }

  private HttpSource source(int months) {
    Map<String, Object> windows = new HashMap<String, Object>();
    windows.put("months", months);
    Map<String, Object> rateLimit = new HashMap<String, Object>();
    rateLimit.put("requestsPerSecond", 1000);
    rateLimit.put("retryBackoffMs", 1);
    Map<String, Object> map = new HashMap<String, Object>();
    map.put("url", "http://127.0.0.1:" + server.getAddress().getPort()
        + "/data?begin={windowStart}&end={windowEnd}");
    map.put("dateWindows", windows);
    map.put("rateLimit", rateLimit);
    return new HttpSource(HttpSourceConfig.fromMap(map));
  }

  private static List<Object> fetch(HttpSource source) throws IOException {
    Iterator<Map<String, Object>> rows =
        source.fetch(Collections.singletonMap("year", "2024"));
    List<Object> out = new ArrayList<Object>();
    while (rows.hasNext()) {
      out.add(rows.next().get("q"));
    }
    return out;
  }

  @Test void yearIsRequestedInWindowsAndConcatenated() throws Exception {
    List<Object> rows = fetch(source(3));
    List<String> expected = new ArrayList<String>();
    Collections.addAll(expected,
        "begin=2024-01-01&end=2024-03-31", "begin=2024-04-01&end=2024-06-30",
        "begin=2024-07-01&end=2024-09-30", "begin=2024-10-01&end=2024-12-31");
    assertEquals(expected, queries);
    assertEquals(expected, rows);
  }

  @Test void failedWindowIsRetriedAlone() throws Exception {
    failuresLeft = 1;
    assertEquals(4, fetch(source(3)).size());
    assertEquals(5, queries.size());
  }

  @Test void nonArrayResponseFails() {
    body = "{\"message\":\"nope\"}";
    assertThrows(IOException.class, () -> fetch(source(6)));
  }

  @Test void windowsMustDivideTheYear() {
    assertThrows(IllegalArgumentException.class, () -> source(5));
  }
}
