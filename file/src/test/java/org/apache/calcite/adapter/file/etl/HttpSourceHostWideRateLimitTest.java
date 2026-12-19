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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A host-wide rate limit applies to a source whose configured URL is a {@code {var}} template. */
@Tag("unit")
class HttpSourceHostWideRateLimitTest {

  @Test void templatedUrlIsPacedByItsHost() throws Exception {
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/data/RI", ex -> {
      byte[] b = "[{\"id\":\"RI\"}]".getBytes(StandardCharsets.UTF_8);
      ex.sendResponseHeaders(200, b.length);
      OutputStream out = ex.getResponseBody();
      out.write(b);
      ex.close();
    });
    server.start();
    try {
      Map<String, Object> rateLimit = new HashMap<String, Object>();
      rateLimit.put("requestsPerSecond", 20.0);
      rateLimit.put("hostWide", Boolean.TRUE);
      Map<String, Object> config = new HashMap<String, Object>();
      config.put("url", "http://127.0.0.1:" + server.getAddress().getPort() + "/data/{state}");
      config.put("rateLimit", rateLimit);
      Map<String, String> variables = new HashMap<String, String>();
      variables.put("state", "RI");

      Iterator<Map<String, Object>> rows =
          new HttpSource(HttpSourceConfig.fromMap(config)).fetch(variables);

      assertTrue(rows.hasNext());
      assertEquals("RI", rows.next().get("id"));
    } finally {
      server.stop(0);
    }
  }
}
