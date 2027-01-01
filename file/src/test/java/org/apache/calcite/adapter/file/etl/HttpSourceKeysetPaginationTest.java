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
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** KEYSET pagination asks for each page after the last row key of the one before it. */
@Tag("unit")
class HttpSourceKeysetPaginationTest {

  private HttpServer server;
  private String url;
  private final List<String> queries = Collections.synchronizedList(new ArrayList<String>());

  @BeforeEach void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress(0), 0);
    url = "http://localhost:" + server.getAddress().getPort() + "/data";
    server.start();
  }

  @AfterEach void stopServer() {
    server.stop(0);
  }

  /** Answers the first request with {@code first} and each later one with {@code rest}. */
  private void serve(final String first, final String rest) {
    server.createContext("/data", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        queries.add(URLDecoder.decode(exchange.getRequestURI().getRawQuery(), "UTF-8"));
        byte[] bytes = (queries.size() == 1 ? first : rest).getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, bytes.length);
        OutputStream out = exchange.getResponseBody();
        out.write(bytes);
        out.close();
      }
    });
  }

  @Test void rejectedRequestFailsTheCrawl() {
    server.createContext("/data", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        byte[] bytes = "{\"message\":\"malformed\"}".getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(400, bytes.length);
        OutputStream out = exchange.getResponseBody();
        out.write(bytes);
        out.close();
      }
    });

    RuntimeException e = assertThrows(RuntimeException.class,
        () -> drain(source().fetch(Collections.<String, String>emptyMap())));

    assertTrue(e.getMessage().contains("HTTP 400"), e.getMessage());
  }

  private HttpSource source() {
    Map<String, Object> pagination = new LinkedHashMap<String, Object>();
    pagination.put("type", "KEYSET");
    pagination.put("limitParam", "limit");
    pagination.put("cursorParam", "where");
    pagination.put("cursorPath", ":id");
    pagination.put("pageSize", 2);
    Map<String, Object> response = new LinkedHashMap<String, Object>();
    response.put("format", "JSON");
    response.put("pagination", pagination);
    return new HttpSource(HttpSourceConfig.builder()
        .url(url)
        .response(HttpSourceConfig.ResponseConfig.fromMap(response))
        .build());
  }

  private static List<Integer> drain(Iterator<Map<String, Object>> rows) {
    List<Integer> ids = new ArrayList<Integer>();
    while (rows.hasNext()) {
      ids.add(((Number) rows.next().get("id")).intValue());
    }
    return ids;
  }

  @Test void eachPageStartsAfterTheLastKeyOfThePreviousOne() throws IOException {
    serve("[{\":id\":\"row-b\",\"id\":0},{\":id\":\"row-a'x\",\"id\":1}]",
        "[{\":id\":\"row-c\",\"id\":2}]");

    List<Integer> ids = drain(source().fetch(Collections.<String, String>emptyMap()));

    assertEquals(Arrays.asList(0, 1, 2), ids);
    assertEquals(Arrays.asList("limit=2", "where=:id > 'row-a''x'&limit=2"), queries);
  }

  @Test void fullPageWithoutTheKeyFailsTheCrawl() {
    serve("[{\"id\":0},{\"id\":1}]", "[]");

    RuntimeException e = assertThrows(RuntimeException.class,
        () -> drain(source().fetch(Collections.<String, String>emptyMap())));

    assertTrue(e.getMessage().contains("has no ':id'"), e.getMessage());
  }
}
