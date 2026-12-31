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
package org.apache.calcite.adapter.govdata.ref;

import org.apache.calcite.adapter.file.etl.HooksConfig;
import org.apache.calcite.adapter.file.etl.HttpSource;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.UnusableResponseException;
import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;
import org.apache.calcite.adapter.govdata.YamlUtils;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Downloads {@code ref.countries} through the source and hooks declared in {@code ref-schema.yaml}.
 */
@Tag("unit")
class CountriesReferenceSourceTest {

  private static final String CENSUS_BODY = "Code |Name |ISO Code\n"
      + "------------------------\n"
      + "1000 |Greenland |GL\n"
      + "1220 |Canada |CA\n";

  private static final Map<String, String> UNIT =
      Collections.singletonMap("type", "countries");

  @Test void pipeDelimitedBodyBecomesRows(@TempDir File dir) throws Exception {
    AtomicReference<String> body = new AtomicReference<String>(CENSUS_BODY);
    HttpServer server = serve(body);
    try {
      Iterator<Map<String, Object>> rows = source(server, dir).fetch(UNIT);

      assertEquals("1000", rows.next().get("census_cty_code"));
      assertEquals("CAN", rows.next().get("iso_alpha3"));
      assertFalse(rows.hasNext());
    } finally {
      server.stop(0);
    }
  }

  @Test void bodyWithoutCountryRowsFailsAndIsFetchedAgain(@TempDir File dir) throws Exception {
    AtomicReference<String> body =
        new AtomicReference<String>("<html><body>unavailable</body></html>");
    HttpServer server = serve(body);
    try {
      final HttpSource httpSource = source(server, dir);
      assertThrows(UnusableResponseException.class, () -> httpSource.fetch(UNIT));

      body.set(CENSUS_BODY);
      assertEquals("1000", httpSource.fetch(UNIT).next().get("census_cty_code"));
    } finally {
      server.stop(0);
    }
  }

  private static HttpServer serve(final AtomicReference<String> body) throws IOException {
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/country.txt", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        byte[] bytes = body.get().getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
          out.write(bytes);
        }
      }
    });
    server.start();
    return server;
  }

  /** The declared countries source, pointed at {@code server}. */
  @SuppressWarnings("unchecked")
  private static HttpSource source(HttpServer server, File cacheDir) throws IOException {
    Map<String, Object> table = countriesTable();
    Map<String, Object> source = (Map<String, Object>) table.get("source");
    source.put("url", "http://127.0.0.1:" + server.getAddress().getPort() + "/country.txt");
    return new HttpSource(HttpSourceConfig.fromMap(source),
        HooksConfig.fromMap((Map<String, Object>) table.get("hooks")),
        new LocalFileStorageProvider(), cacheDir.getAbsolutePath());
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> countriesTable() throws IOException {
    try (InputStream in =
        CountriesReferenceSourceTest.class.getResourceAsStream("/ref/ref-schema.yaml")) {
      Map<String, Object> schema =
          new ObjectMapper().convertValue(YamlUtils.parseYamlOrJson(in, "ref-schema.yaml"),
              Map.class);
      for (String key : new String[] {"partitionedTables", "tables"}) {
        List<Map<String, Object>> tables = (List<Map<String, Object>>) schema.get(key);
        if (tables != null) {
          for (Map<String, Object> table : tables) {
            if ("countries".equals(table.get("name"))) {
              return table;
            }
          }
        }
      }
      throw new IllegalStateException("ref-schema.yaml declares no countries table");
    }
  }
}
