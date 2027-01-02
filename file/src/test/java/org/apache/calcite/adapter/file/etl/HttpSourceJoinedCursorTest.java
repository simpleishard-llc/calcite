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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A CURSOR source with {@code cursorJoin} pages by the last record's sort tuple, as an
 * OpenSearch {@code search_after} API does.
 */
@Tag("unit")
class HttpSourceJoinedCursorTest {

  private HttpServer server;
  private final List<String> queries = new CopyOnWriteArrayList<String>();

  @BeforeEach void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress(0), 0);
    server.start();
  }

  @AfterEach void stopServer() {
    server.stop(0);
  }

  private void answer(final String... bodies) {
    server.createContext("/data", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        int n = queries.size();
        queries.add(String.valueOf(exchange.getRequestURI().getQuery()));
        byte[] bytes = bodies[Math.min(n, bodies.length - 1)].getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
          out.write(bytes);
        }
      }
    });
  }

  private HttpSource source() {
    Map<String, Object> pagination = new LinkedHashMap<String, Object>();
    pagination.put("type", "CURSOR");
    pagination.put("pageSize", 2);
    pagination.put("limitParam", "size");
    pagination.put("cursorParam", "search_after");
    pagination.put("cursorPath", "hits.hits[-1].sort");
    pagination.put("cursorJoin", "_");
    Map<String, Object> response = new LinkedHashMap<String, Object>();
    response.put("format", "json");
    response.put("dataPath", "hits.hits");
    response.put("pagination", pagination);
    HttpSourceConfig config = HttpSourceConfig.builder()
        .url("http://localhost:" + server.getAddress().getPort() + "/data")
        .response(HttpSourceConfig.ResponseConfig.fromMap(response))
        .build();
    return new HttpSource(config);
  }

  private static String page(String... hits) {
    return "{\"hits\":{\"hits\":[" + String.join(",", Arrays.asList(hits)) + "]}}";
  }

  private static String hit(int id) {
    return "{\"id\":" + id + ",\"sort\":[" + (1000 + id) + ",\"" + id + "\"]}";
  }

  @Test void followsTheLastRecordsSortTupleUntilAnEmptyPage() throws IOException {
    answer(page(hit(5), hit(4)), page(hit(3)), page());

    List<Object> ids = new ArrayList<Object>();
    Iterator<Map<String, Object>> rows =
        source().fetch(new LinkedHashMap<String, String>());
    while (rows.hasNext()) {
      ids.add(rows.next().get("id"));
    }

    assertEquals("[5, 4, 3]", ids.toString());
    assertEquals(3, queries.size());
    assertTrue(!queries.get(0).contains("search_after"), queries.get(0));
    assertTrue(queries.get(1).contains("search_after=1004_4"), queries.get(1));
    assertTrue(queries.get(2).contains("search_after=1003_3"), queries.get(2));
  }

  @Test void recordsWithoutASortTupleFail() throws IOException {
    answer(page("{\"id\":1}"));

    RuntimeException e = assertThrows(RuntimeException.class, () -> {
      Iterator<Map<String, Object>> rows =
          source().fetch(new LinkedHashMap<String, String>());
      while (rows.hasNext()) {
        rows.next();
      }
    });

    assertTrue(e.getMessage().contains("No cursor array"), e.getMessage());
  }
}
