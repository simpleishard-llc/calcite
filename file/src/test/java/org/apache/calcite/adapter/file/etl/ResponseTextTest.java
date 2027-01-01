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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An error body is quoted as the text it encodes, never as its bytes. */
@Tag("unit")
class ResponseTextTest {

  private static final String PAGE = "<html>Service Unavailable</html>";

  private static byte[] gzip(String text) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (GZIPOutputStream out = new GZIPOutputStream(bytes)) {
      out.write(text.getBytes(StandardCharsets.UTF_8));
    }
    return bytes.toByteArray();
  }

  private static String read(byte[] body, String encoding) throws IOException {
    return ResponseText.read(new ByteArrayInputStream(body), encoding);
  }

  @Test void decodesByContentEncoding() throws IOException {
    assertEquals(PAGE, read(gzip(PAGE), "gzip"));
    assertEquals(PAGE, read(gzip(PAGE), "X-GZIP"));
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (DeflaterOutputStream out = new DeflaterOutputStream(bytes)) {
      out.write(PAGE.getBytes(StandardCharsets.UTF_8));
    }
    assertEquals(PAGE, read(bytes.toByteArray(), "deflate"));
    assertEquals(PAGE, read(PAGE.getBytes(StandardCharsets.UTF_8), null));
  }

  @Test void dropsNonPrintableCharacters() {
    assertEquals("a\tb\nc", ResponseText.printable("\u0000a\t\u001fb\r\nc\uFFFD\u007f"));
  }

  @Test void describesABodyItCannotDecode() throws IOException {
    byte[] cut = Arrays.copyOf(gzip(PAGE), 12);
    assertTrue(read(cut, "gzip").startsWith("[12 byte body that does not decode as gzip"));
    assertEquals("[3 byte body with unsupported Content-Encoding br]",
        read(new byte[] {0, 1, 2}, "br"));
  }

  @Test void aGzip503BodyReachesTheExceptionAsText() throws IOException {
    final byte[] body = gzip(PAGE);
    HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
    server.createContext("/down", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Content-Encoding", "gzip");
        exchange.sendResponseHeaders(503, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
          out.write(body);
        }
      }
    });
    server.start();
    try {
      Map<String, Object> rateLimit = new LinkedHashMap<String, Object>();
      rateLimit.put("requestsPerSecond", 1000.0);
      rateLimit.put("maxRetries", 0);
      rateLimit.put("retryBackoffMs", 1);
      final HttpSource source = new HttpSource(HttpSourceConfig.builder()
          .url("http://localhost:" + server.getAddress().getPort() + "/down")
          .rateLimit(HttpSourceConfig.RateLimitConfig.fromMap(rateLimit))
          .build());

      IOException e =
          assertThrows(IOException.class,
              () -> source.fetch(Collections.<String, String>emptyMap()));
      assertTrue(e.getMessage().contains("HTTP 503: " + PAGE), e.getMessage());
    } finally {
      server.stop(0);
    }
  }
}
