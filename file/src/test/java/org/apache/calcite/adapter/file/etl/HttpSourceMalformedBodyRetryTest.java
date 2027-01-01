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
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A 2xx JSON body that does not parse is requested again on a GET, so a page damaged once costs no
 * rows, and a page that stays damaged fails the crawl.
 */
@Tag("unit")
class HttpSourceMalformedBodyRetryTest {

  private static final int PAGE_SIZE = 3;
  private static final int MAX_RETRIES = 3;
  /** A record cut inside a field name by a line break. */
  private static final String MALFORMED = "[{\"id\":3}\n,{\"i\nd\":4}]";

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

  /**
   * Serves a full first page (ids 0-2) and a short second page (ids 3-4); the second page's first
   * {@code damaged} responses are malformed.
   */
  private void serveDamagedSecondPage(final int damaged) {
    server.createContext("/data", new HttpHandler() {
      private int secondPageRequests;

      @Override public void handle(HttpExchange exchange) throws IOException {
        String query = String.valueOf(exchange.getRequestURI().getQuery());
        queries.add(query);
        String body;
        if (!query.contains("offset=" + PAGE_SIZE)) {
          body = "[{\"id\":0},{\"id\":1},{\"id\":2}]";
        } else if (secondPageRequests++ < damaged) {
          body = MALFORMED;
        } else {
          body = "[{\"id\":3},{\"id\":4}]";
        }
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, bytes.length);
        OutputStream out = exchange.getResponseBody();
        out.write(bytes);
        out.close();
      }
    });
  }

  /** The second page answers {@code errors} times with HTTP 500, then once damaged, then whole. */
  private void serveErrorsThenDamagedSecondPage(final int errors) {
    server.createContext("/data", new HttpHandler() {
      private int secondPageRequests;

      @Override public void handle(HttpExchange exchange) throws IOException {
        String query = String.valueOf(exchange.getRequestURI().getQuery());
        queries.add(query);
        int status = 200;
        String body;
        if (!query.contains("offset=" + PAGE_SIZE)) {
          body = "[{\"id\":0},{\"id\":1},{\"id\":2}]";
        } else {
          int request = secondPageRequests++;
          if (request < errors) {
            status = 500;
            body = "{\"errorCode\":\"internal-error\"}";
          } else {
            body = request == errors ? MALFORMED : "[{\"id\":3},{\"id\":4}]";
          }
        }
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        OutputStream out = exchange.getResponseBody();
        out.write(bytes);
        out.close();
      }
    });
  }

  private HttpSourceConfig config(String method) {
    Map<String, Object> pagination = new LinkedHashMap<String, Object>();
    pagination.put("type", "OFFSET");
    pagination.put("limitParam", "limit");
    pagination.put("offsetParam", "offset");
    pagination.put("pageSize", PAGE_SIZE);
    Map<String, Object> response = new LinkedHashMap<String, Object>();
    response.put("format", "JSON");
    response.put("pagination", pagination);
    Map<String, Object> rateLimit = new LinkedHashMap<String, Object>();
    rateLimit.put("maxRetries", MAX_RETRIES);
    rateLimit.put("retryBackoffMs", 1);
    return HttpSourceConfig.builder()
        .url(url)
        .method(HttpSourceConfig.HttpMethod.valueOf(method))
        .response(HttpSourceConfig.ResponseConfig.fromMap(response))
        .rateLimit(HttpSourceConfig.RateLimitConfig.fromMap(rateLimit))
        .build();
  }

  private static List<Integer> drain(Iterator<Map<String, Object>> rows) {
    List<Integer> ids = new ArrayList<Integer>();
    while (rows.hasNext()) {
      ids.add(((Number) rows.next().get("id")).intValue());
    }
    return ids;
  }

  @Test void pageDamagedWithinTheRetryBudgetYieldsEveryRowOnce() throws IOException {
    serveDamagedSecondPage(MAX_RETRIES);
    HttpSource source = new HttpSource(config("GET"));

    List<Integer> ids = drain(source.fetch(Collections.<String, String>emptyMap()));

    assertEquals(java.util.Arrays.asList(0, 1, 2, 3, 4), ids);
    assertEquals(1 + MAX_RETRIES + 1, queries.size(), queries.toString());
  }

  @Test void pageThatStaysDamagedFailsTheCrawl() throws IOException {
    serveDamagedSecondPage(Integer.MAX_VALUE);
    HttpSource source = new HttpSource(config("GET"));
    Iterator<Map<String, Object>> rows = source.fetch(Collections.<String, String>emptyMap());

    RuntimeException e = assertThrows(RuntimeException.class, () -> drain(rows));

    assertTrue(e.getMessage().contains("offset=" + PAGE_SIZE), e.getMessage());
    assertTrue(e.getMessage().contains("Failed to check for API error"), e.getMessage());
    assertEquals(1 + MAX_RETRIES + 1, queries.size(), queries.toString());
  }

  @Test void serverErrorsAndADamagedBodyShareOnePageBudget() {
    serveErrorsThenDamagedSecondPage(MAX_RETRIES);
    HttpSource source = new HttpSource(config("GET"));

    RuntimeException e = assertThrows(RuntimeException.class,
        () -> drain(source.fetch(Collections.<String, String>emptyMap())));

    assertTrue(e.getMessage().contains("Failed to check for API error"), e.getMessage());
    assertEquals(1 + MAX_RETRIES + 1, queries.size(), queries.toString());
  }

  @Test void damagedBodyAfterServerErrorsIsRequestedAgainWithinTheBudget() throws IOException {
    serveErrorsThenDamagedSecondPage(MAX_RETRIES - 1);
    HttpSource source = new HttpSource(config("GET"));

    List<Integer> ids = drain(source.fetch(Collections.<String, String>emptyMap()));

    assertEquals(java.util.Arrays.asList(0, 1, 2, 3, 4), ids);
    assertEquals(1 + MAX_RETRIES + 1, queries.size(), queries.toString());
  }

  @Test void malformedBodyOfAPostIsNotResent() throws IOException {
    serveDamagedSecondPage(Integer.MAX_VALUE);
    HttpSource source = new HttpSource(config("POST"));
    Iterator<Map<String, Object>> rows = source.fetch(Collections.<String, String>emptyMap());

    assertThrows(RuntimeException.class, () -> drain(rows));

    assertEquals(2, queries.size(), queries.toString());
  }
}
