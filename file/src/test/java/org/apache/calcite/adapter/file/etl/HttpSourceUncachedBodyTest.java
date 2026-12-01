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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An unpaginated delimited or fixed-width source with the raw cache disabled parses the response
 * body it received.
 */
@Tag("unit")
class HttpSourceUncachedBodyTest {

  private HttpServer server;
  private volatile byte[] body;

  @BeforeEach void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/data", exchange -> {
      exchange.sendResponseHeaders(200, 0);
      try (OutputStream out = exchange.getResponseBody()) {
        out.write(body);
      }
    });
    server.start();
  }

  @AfterEach void stopServer() {
    server.stop(0);
  }

  private HttpSourceConfig.Builder config(Map<String, Object> response) {
    return HttpSourceConfig.builder()
        .url("http://127.0.0.1:" + server.getAddress().getPort() + "/data")
        .response(HttpSourceConfig.ResponseConfig.fromMap(response));
  }

  private static Map<String, Object> format(String format) {
    Map<String, Object> response = new HashMap<String, Object>();
    response.put("format", format);
    return response;
  }

  private static List<Map<String, Object>> readAll(HttpSource source) throws IOException {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    Iterator<Map<String, Object>> it = source.fetch(Collections.<String, String>emptyMap());
    while (it.hasNext()) {
      rows.add(it.next());
    }
    return rows;
  }

  @Test void csvBodyIsParsed() throws IOException {
    body = "﻿facilityID,name\r\n1,\"Boston, MA\"\r\n2,\"two\r\nlines\"\r\n"
        .getBytes(StandardCharsets.UTF_8);
    List<Map<String, Object>> rows = readAll(new HttpSource(config(format("csv")).build()));
    assertEquals(2, rows.size());
    assertEquals("Boston, MA", rows.get(0).get("name"));
    assertEquals("two\nlines", rows.get(1).get("name"));
    assertTrue(rows.get(0).containsKey("facilityID"), rows.get(0).keySet().toString());
  }

  @Test void tsvBodyIsParsed() throws IOException {
    body = "id\tname\n1\ta\n".getBytes(StandardCharsets.UTF_8);
    List<Map<String, Object>> rows = readAll(new HttpSource(config(format("tsv")).build()));
    assertEquals(1, rows.size());
    assertEquals("a", rows.get(0).get("name"));
  }

  @Test void emptyCsvBodyYieldsNoRows() throws IOException {
    body = new byte[0];
    assertTrue(readAll(new HttpSource(config(format("csv")).build())).isEmpty());
  }

  @Test void perRecordTransformerSeesEachRow() throws IOException {
    body = "id,name\n1,a\n2,b\n".getBytes(StandardCharsets.UTF_8);
    PerRecordResponseTransformer upper = new PerRecordResponseTransformer() {
      @Override public String transform(String response, RequestContext context) {
        throw new AssertionError("a delimited body is transformed per record");
      }

      @Override public void transformRecord(Map<String, Object> record, RequestContext context) {
        record.put("name", String.valueOf(record.get("name")).toUpperCase(java.util.Locale.ROOT));
      }
    };
    List<Map<String, Object>> rows =
        readAll(new HttpSource(config(format("csv")).build(), upper));
    assertEquals(2, rows.size());
    assertEquals("A", rows.get(0).get("name"));
    assertEquals("B", rows.get(1).get("name"));
  }

  @Test void truncatedStrictBodyIsRejected() {
    body = "id,name,value\n1,a,10\n2,b\n".getBytes(StandardCharsets.UTF_8);
    Map<String, Object> response = format("csv");
    response.put("strictRecords", true);
    HttpSource source = new HttpSource(config(response).build());
    IllegalStateException e =
        assertThrows(IllegalStateException.class, () -> readAll(source));
    assertTrue(e.getMessage().startsWith("Incomplete CSV body response from http://127.0.0.1"),
        e.getMessage());
    assertTrue(e.getMessage().contains("no cached body was removed"), e.getMessage());
  }

  @Test void fixedWidthBodyIsDecodedWithConfiguredEncoding() throws IOException {
    body = "001José \n002Anne \n".getBytes(StandardCharsets.ISO_8859_1);
    Map<String, Object> id = new LinkedHashMap<String, Object>();
    id.put("name", "id");
    id.put("start", 0);
    id.put("length", 3);
    Map<String, Object> name = new LinkedHashMap<String, Object>();
    name.put("name", "name");
    name.put("start", 3);
    name.put("length", 5);
    Map<String, Object> fixedWidth = new LinkedHashMap<String, Object>();
    fixedWidth.put("encoding", "ISO-8859-1");
    fixedWidth.put("columns", Arrays.asList(id, name));
    HttpSourceConfig config = config(format("fixed_width"))
        .fixedWidth(HttpSourceConfig.FixedWidthConfig.fromMap(fixedWidth))
        .build();
    List<Map<String, Object>> rows = readAll(new HttpSource(config));
    assertEquals(2, rows.size());
    assertEquals("001", rows.get(0).get("id"));
    assertEquals("José", rows.get(0).get("name"));
    assertEquals("Anne", rows.get(1).get("name"));
  }
}
