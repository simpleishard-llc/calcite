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

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link UsitcHtsDownload}: the client it presents and how it treats HTTP statuses. */
@Tag("unit")
public class UsitcHtsDownloadTest {

  @TempDir Path dir;

  private HttpServer server;
  private final List<String> userAgents = new ArrayList<String>();

  @AfterEach void stop() {
    if (server != null) {
      server.stop(0);
    }
  }

  @Test public void writesTheBodyAndSendsCurlsOwnUserAgent() throws IOException {
    Path dest = dir.resolve("body");
    UsitcHtsDownload.download(serve(200), Collections.<String, String>emptyMap(), dest);

    assertEquals("payload", new String(Files.readAllBytes(dest), StandardCharsets.UTF_8));
    assertEquals(1, userAgents.size());
    assertTrue(userAgents.get(0).startsWith("curl/"), userAgents.get(0));
  }

  @Test public void accessDeniedFailsWithoutRetrying() throws IOException {
    String url = serve(403);

    IOException e = assertThrows(IOException.class,
        () -> UsitcHtsDownload.download(url, null, dir.resolve("body")));

    assertEquals("HTTP 403 from " + url, e.getMessage());
    assertEquals(1, userAgents.size());
  }

  @Test public void serviceUnavailableIsRetriedThenFails() throws IOException {
    String url = serve(503);

    IOException e = assertThrows(IOException.class,
        () -> UsitcHtsDownload.download(url, null, dir.resolve("body")));

    assertTrue(e.getMessage().contains("retries exhausted"), e.getMessage());
    assertTrue(e.getMessage().contains("HTTP 503"), e.getMessage());
    assertEquals(4, userAgents.size());
  }

  private String serve(final int status) throws IOException {
    final byte[] bytes = "payload".getBytes(StandardCharsets.UTF_8);
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext("/doc", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        userAgents.add(exchange.getRequestHeaders().getFirst("User-Agent"));
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
          out.write(bytes);
        }
      }
    });
    server.start();
    return "http://" + server.getAddress().getHostString() + ":"
        + server.getAddress().getPort() + "/doc";
  }
}
