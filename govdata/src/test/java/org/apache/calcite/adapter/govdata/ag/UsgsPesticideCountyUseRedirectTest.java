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
package org.apache.calcite.adapter.govdata.ag;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("unit")
class UsgsPesticideCountyUseRedirectTest {

  /** Plain HTTP gets a 403 from ScienceBase, so the item URL must be returned unrequested. */
  @Test void scienceBaseUrlEndsTheRedirectChain() throws IOException {
    String item = "https://www.sciencebase.gov/catalog/item/5e95c12282ce172707f2524e";
    assertEquals(item, UsgsPesticideCountyUseProvider.followRedirect(item, "test"));
  }

  /** A transient 503 is retried, so one maintenance blip does not fail the fetch. */
  @Test void transient503IsRetried() throws IOException {
    AtomicInteger hits = new AtomicInteger();
    HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext("/", ex -> {
      ex.sendResponseHeaders(hits.incrementAndGet() == 1 ? 503 : 200, -1);
      ex.close();
    });
    server.start();
    try {
      String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/";
      assertEquals(url, UsgsPesticideCountyUseProvider.followRedirect(url, "test"));
      assertEquals(2, hits.get());
    } finally {
      server.stop(0);
    }
  }

  /** A non-transient status is reported at once, without retries. */
  @Test void notFoundIsNotRetried() throws IOException {
    AtomicInteger hits = new AtomicInteger();
    HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext("/", ex -> {
      hits.incrementAndGet();
      ex.sendResponseHeaders(404, -1);
      ex.close();
    });
    server.start();
    try {
      String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/";
      assertThrows(IOException.class, () -> UsgsPesticideCountyUseProvider.followRedirect(url, "test"));
      assertEquals(1, hits.get());
    } finally {
      server.stop(0);
    }
  }
}
