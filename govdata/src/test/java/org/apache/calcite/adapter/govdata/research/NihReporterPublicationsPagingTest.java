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
package org.apache.calcite.adapter.govdata.research;

import org.apache.calcite.adapter.file.etl.RawCache;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests complete reads of a publications result whose tied rows reorder on every request. */
@Tag("unit")
class NihReporterPublicationsPagingTest {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** (applid, pmid) links the stub serves. */
  private final List<long[]> links = new ArrayList<long[]>();
  private final Random random = new Random(7);
  private volatile int totalSkew;
  private HttpServer server;

  @BeforeEach void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/pubs", ex -> {
      JsonNode body = MAPPER.readTree(ex.getRequestBody());
      Set<Long> ids = longs(body.path("criteria").path("appl_ids"));
      Set<Long> pmids = longs(body.path("criteria").path("pmids"));
      List<long[]> match = new ArrayList<long[]>();
      for (long[] l : links) {
        if (ids.contains(l[0]) && (pmids.isEmpty() || pmids.contains(l[1]))) {
          match.add(l);
        }
      }
      Collections.shuffle(match, random);
      if ("pmid".equals(body.path("sort_field").asText())) {
        match.sort(Comparator.comparingLong((long[] l) -> l[1]));
      }
      int offset = body.path("offset").asInt();
      int end = Math.min(match.size(), offset + body.path("limit").asInt());
      StringBuilder results = new StringBuilder();
      for (int i = offset; i < end; i++) {
        results.append(results.length() > 0 ? "," : "").append("{\"applid\":")
            .append(match.get(i)[0]).append(",\"coreproject\":\"C\",\"pmid\":")
            .append(match.get(i)[1]).append('}');
      }
      byte[] out = ("{\"meta\":{\"total\":" + (match.size() + totalSkew) + "},\"results\":["
          + results + "]}").getBytes(StandardCharsets.UTF_8);
      ex.sendResponseHeaders(200, out.length);
      ex.getResponseBody().write(out);
      ex.close();
    });
    server.start();
  }

  @AfterEach void stop() {
    server.stop(0);
  }

  private static Set<Long> longs(JsonNode array) {
    Set<Long> out = new HashSet<Long>();
    for (JsonNode n : array) {
      out.add(n.asLong());
    }
    return out;
  }

  private List<Map<String, Object>> fetch(List<Long> ids) throws IOException {
    return new NihReporterPublicationsProvider(
        "http://127.0.0.1:" + server.getAddress().getPort() + "/pubs", 1L)
        .fetchPublicationsForBatch(ids, "2026", RawCache.passthrough(), 0,
            new LinkedHashMap<Long, String>(), new NihReporterPublicationsProvider.Limits(1, 0));
  }

  private static Set<String> keys(List<Map<String, Object>> rows) {
    Set<String> out = new HashSet<String>();
    for (Map<String, Object> row : rows) {
      out.add(row.get("appl_id") + ":" + row.get("pmid"));
    }
    return out;
  }

  private List<Long> ids(int n) {
    List<Long> ids = new ArrayList<Long>();
    for (long i = 1; i <= n; i++) {
      ids.add(i);
    }
    return ids;
  }

  @Test void tiesAcrossPageBoundariesAreAllReturned() throws IOException {
    for (long applId = 1; applId <= 40; applId++) {
      for (long pmid = 100; pmid < 160; pmid++) {
        links.add(new long[] {applId, pmid});
      }
    }
    List<Map<String, Object>> rows = fetch(ids(40));
    assertEquals(2400, rows.size());
    assertEquals(2400, keys(rows).size());
  }

  /** One pmid with more links than a page: the appl_id list is narrowed until each part fits. */
  @Test void pmidWiderThanOnePageIsReadByNarrowingApplIds() throws IOException {
    for (long applId = 1; applId <= 1300; applId++) {
      links.add(new long[] {applId, 100});
    }
    links.add(new long[] {1, 99});
    List<Map<String, Object>> rows = fetch(ids(1300));
    assertEquals(1301, keys(rows).size());
  }

  @Test void resultShortOfMetaTotalThrows() {
    links.add(new long[] {1, 100});
    links.add(new long[] {2, 100});
    totalSkew = 1;
    IOException e = assertThrows(IOException.class, () -> fetch(ids(2)));
    assertTrue(e.getMessage().contains("2 distinct links, meta.total 3"), e.getMessage());
  }
}
