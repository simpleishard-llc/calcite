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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.RequestContext;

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
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * How {@link UsitcTariffsTransformer} reacts to the statuses DataWeb fails with, against a local
 * HTTP server that counts what it is sent.
 */
@Tag("unit")
class UsitcTariffsTransformerRefusalTest {

  @TempDir Path dir;

  private final AtomicInteger requests = new AtomicInteger();
  private volatile int status;
  private HttpServer server;

  @BeforeEach void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", exchange -> {
      requests.incrementAndGet();
      byte[] body = "refused".getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().add("Retry-After", "1");
      exchange.sendResponseHeaders(status, body.length);
      try (OutputStream os = exchange.getResponseBody()) {
        os.write(body);
      }
    });
    server.start();
  }

  @AfterEach void stop() {
    server.stop(0);
  }

  private UsitcTariffsTransformer transformer() {
    return new UsitcTariffsTransformer() {
      @Override File slicePlanFile() {
        return dir.resolve("plan.json").toFile();
      }
    };
  }

  private String url() {
    return "http://127.0.0.1:" + server.getAddress().getPort() + "/runReport";
  }

  private IOException runYear() {
    RequestContext context = RequestContext.builder()
        .url(url())
        .headers(Collections.singletonMap("Authorization", "Bearer test"))
        .dimensionValues(Collections.singletonMap("effective_year", "2025"))
        .build();
    return assertThrows(IOException.class, () -> transformer().fetchAndTransform(context));
  }

  @Test void aForbiddenAnswerEndsTheYearAfterOneRequest() {
    status = 403;
    IOException e = runYear();
    assertEquals(1, requests.get());
    assertTrue(e.getMessage().contains("after 0 of 98 HTS chapters"), e.getMessage());
    assertTrue(e.getMessage().contains("HTTP 403"), e.getMessage());
  }

  @Test void aRateLimitThatOutlastsItsWaitsEndsTheYear() {
    status = 429;
    IOException e = runYear();
    assertEquals(10, requests.get());
    assertTrue(e.getMessage().contains("after 0 of 98 HTS chapters"), e.getMessage());
    assertTrue(e.getMessage().contains("HTTP 429"), e.getMessage());
  }

  @Test void aClientErrorIsNotRetriedAndDoesNotCountAsARefusal() {
    status = 404;
    IOException e = assertThrows(IOException.class,
        () -> transformer().fetchChapter(url(), Collections.<String, String>emptyMap(), "2025",
            "01", UsitcSlicePlan.empty(), UsitcSlicePlan.empty(), new HashMap<String, Object[]>()));
    assertEquals(1, requests.get());
    assertFalse(e instanceof UsitcTariffsTransformer.DataWebRefusedException);
    assertTrue(e.getMessage().contains("HTTP 404"), e.getMessage());
  }
}
