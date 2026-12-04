/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.adapter.govdata.sec;

import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** No failure raised by an Alpha Vantage request carries the API key. */
@Tag("unit")
class AlphaVantageKeyRedactionTest {

  private static final String KEY = "TESTKEY123456789";

  private HttpServer server;

  @BeforeEach void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.start();
  }

  @AfterEach void stopServer() {
    server.stop(0);
  }

  @Test void testKeyQuotedInInformationMessageIsMasked() {
    assertKeyMasked("{\"Information\": \"We have detected your API key as " + KEY + "\"}", 0);
  }

  @Test void testKeyQuotedInNoteMessageIsMasked() {
    assertKeyMasked("{\"Note\": \"Call frequency exceeded for " + KEY + "\"}", 0);
  }

  @Test void testKeyQuotedInErrorMessageIsMasked() {
    assertKeyMasked("{\"Error Message\": \"Invalid API call for " + KEY + "\"}", 0);
  }

  @Test void testKeyInTruncatedBodyFailureUrlIsMasked() {
    assertKeyMasked("{\"Time Series (Daily)\": ", 100);
  }

  /** Serves {@code body}, declaring {@code missing} more bytes than are sent. */
  private void assertKeyMasked(String body, int missing) {
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    server.createContext("/query", exchange -> {
      exchange.sendResponseHeaders(200, bytes.length + missing);
      OutputStream out = exchange.getResponseBody();
      out.write(bytes);
      out.flush();
      exchange.close();
    });
    AlphaVantageDownloader downloader =
        new AlphaVantageDownloader(KEY, new LocalFileStorageProvider(),
            "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort() + "/query");

    IOException e =
        assertThrows(IOException.class, () -> downloader.fetchCompact("AAPL", "2026-01-01"));
    for (Throwable t = e; t != null; t = t.getCause()) {
      assertFalse(String.valueOf(t.getMessage()).contains(KEY), "key leaked by " + t.getClass());
    }
    assertTrue(e.getMessage().contains("<redacted>"), e.getMessage());
  }
}
