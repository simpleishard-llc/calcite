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
package org.apache.calcite.adapter.govdata.cyber.vuln;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link OsvResponseTransformer}: the context contract, and streaming of an
 * ecosystem archive served from a local HTTP server.
 */
@Tag("unit")
class OsvResponseTransformerTest {

  private OsvResponseTransformer transformer;
  private HttpServer server;

  @BeforeEach
  void setUp() {
    transformer = new OsvResponseTransformer();
  }

  @AfterEach
  void tearDown() {
    if (server != null) {
      server.stop(0);
    }
  }

  @Test void testMissingEcosystemDimensionThrows() {
    // No dimension values at all -> must fail loudly (no silent fallback).
    RequestContext context = RequestContext.builder()
        .url("https://osv-vulnerabilities.storage.googleapis.com")
        .build();

    IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
        transformer.fetchAndTransform(context));

    assertTrue(ex.getMessage().contains("ecosystem"));
  }

  @Test void testBlankEcosystemDimensionThrows() {
    Map<String, String> dimensions = new HashMap<>();
    dimensions.put("ecosystem", "   ");

    RequestContext context = RequestContext.builder()
        .url("https://osv-vulnerabilities.storage.googleapis.com")
        .dimensionValues(dimensions)
        .build();

    IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
        transformer.fetchAndTransform(context));

    assertTrue(ex.getMessage().contains("ecosystem"));
  }

  @Test void testStreamsOneRowPerJsonEntry() throws Exception {
    Iterator<Map<String, Object>> rows = rowsFor(archive(
        "A-1.json", "{\"id\":\"A-1\",\"modified\":\"2024-01-01T00:00:00Z\","
            + "\"aliases\":[\"CVE-2024-1\",\"GHSA-x\"],"
            + "\"affected\":[{\"package\":{\"name\":\"left-pad\",\"ecosystem\":\"npm\"}}],"
            + "\"database_specific\":{\"k\":1}}",
        "README.txt", "not a record",
        "A-2.json", "{\"id\":\"A-2\"}"));

    Map<String, Object> first = rows.next();
    assertEquals("A-1", first.get("osv_id"));
    assertEquals("npm", first.get("ecosystem"));
    assertEquals("CVE-2024-1|GHSA-x", first.get("aliases"));
    assertEquals("pkg:npm/left-pad", first.get("package_purl"));
    assertEquals("{\"k\":1}", first.get("database_specific"));
    assertNull(first.get("withdrawn"));

    assertEquals("A-2", rows.next().get("osv_id"));
    assertFalse(rows.hasNext());
    assertThrows(NoSuchElementException.class, rows::next);
  }

  @Test void testClosingEarlyEndsIteration() throws Exception {
    Iterator<Map<String, Object>> rows = rowsFor(archive(
        "A-1.json", "{\"id\":\"A-1\"}", "A-2.json", "{\"id\":\"A-2\"}"));
    rows.next();

    ((Closeable) rows).close();

    assertFalse(rows.hasNext());
  }

  @Test void testMalformedEntryFails() throws Exception {
    Iterator<Map<String, Object>> rows = rowsFor(archive("bad.json", "{\"id\":"));

    UncheckedIOException ex = assertThrows(UncheckedIOException.class, rows::next);

    assertTrue(ex.getMessage().contains("bad.json"));
  }

  @Test void testRecordWithoutIdFails() throws Exception {
    Iterator<Map<String, Object>> rows = rowsFor(archive("x.json", "{}"));

    assertThrows(IllegalStateException.class, rows::next);
  }

  private Iterator<Map<String, Object>> rowsFor(final byte[] zip) throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/npm/all.zip", exchange -> {
      exchange.sendResponseHeaders(200, zip.length);
      try (OutputStream out = exchange.getResponseBody()) {
        out.write(zip);
      }
    });
    server.start();
    RequestContext context = RequestContext.builder()
        .url("http://127.0.0.1:" + server.getAddress().getPort())
        .dimensionValues(Collections.singletonMap("ecosystem", "npm"))
        .build();
    return transformer.fetchAndTransform(context);
  }

  /** Builds a ZIP from alternating entry names and contents. */
  private static byte[] archive(String... nameThenContent) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
      for (int i = 0; i < nameThenContent.length; i += 2) {
        zip.putNextEntry(new ZipEntry(nameThenContent[i]));
        zip.write(nameThenContent[i + 1].getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
      }
    }
    return bytes.toByteArray();
  }
}
