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
package org.apache.calcite.adapter.govdata.transport;

import org.apache.calcite.adapter.file.etl.PipelineClock;
import org.apache.calcite.adapter.file.etl.RequestContext;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link TsaCheckpointTransformer} for years the current page does not list. */
@Tag("unit")
class TsaCheckpointTransformerTest {

  private final int currentYear = PipelineClock.currentYear();
  private HttpServer server;

  /** Serves 404 for every {@code /passenger-volumes/<year>} page. */
  @BeforeEach void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        exchange.sendResponseHeaders(404, -1);
        exchange.close();
      }
    });
    server.start();
  }

  @AfterEach void stopServer() {
    server.stop(0);
  }

  private String transform(String page, int year) {
    RequestContext context = RequestContext.builder()
        .url("http://127.0.0.1:" + server.getAddress().getPort() + "/passenger-volumes")
        .dimensionValues(Collections.singletonMap("year", String.valueOf(year)))
        .build();
    return new TsaCheckpointTransformer().transform(page, context);
  }

  private static String page(int year) {
    return "<table><tbody><tr><td>12/30/" + year + "</td><td>2,500,000</td></tr></tbody></table>";
  }

  @Test void currentYearWithNoPostedDayHasNoRows() {
    assertEquals("[]", transform(page(currentYear - 1), currentYear));
  }

  @Test void listedYearIsRead() {
    assertTrue(transform(page(currentYear), currentYear)
        .contains("\"travel_date\":\"" + currentYear + "-12-30\""));
  }

  @Test void finishedYearWithoutItsPageFails() {
    assertThrows(RuntimeException.class,
        () -> transform(page(currentYear), currentYear - 1));
  }

  @Test void pageWithoutRowsFails() {
    assertThrows(RuntimeException.class,
        () -> transform("<html><body></body></html>", currentYear));
  }
}
