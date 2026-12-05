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

import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class MedicarePartBPremiumsProviderTest {

  private static final String T26 = "Medicare Program; Medicare Part B Monthly Actuarial Rates, "
      + "Premium Rates, and Annual Deductible Beginning January 1, 2026";

  @Test void parsesStandardWording() {
    Map<String, Object> r = MedicarePartBPremiumsProvider.parseNotice(T26, "2025-20251",
        "2025-11-19",
        "The Part B standard monthly premium rate for all enrollees for\n2026 is\n$202.90. "
            + "The Part B annual deductible for 2026 is $283.00 for all");
    assertEquals(2026, r.get("year"));
    assertEquals(202.90, (Double) r.get("standard_premium"), 0.0);
    assertEquals(283.00, (Double) r.get("annual_deductible"), 0.0);
  }

  @Test void parsesOlderWordings() {
    String t05 = "Medicare Part B Monthly Actuarial Rates, Premium Rate, and Annual Deductible "
        + "Beginning January 1, 2005";
    Map<String, Object> r05 = MedicarePartBPremiumsProvider.parseNotice(t05, "04-20412", "x",
        "The monthly Part B premium rate for 2005 is $78.20. The Part B deductible for 2005 is "
            + "$110.00.");
    assertEquals(78.20, (Double) r05.get("standard_premium"), 0.0);
    assertEquals(110.00, (Double) r05.get("annual_deductible"), 0.0);
    String t07 = "Medicare Part B Monthly Actuarial Rates, Premium Rates, and Annual Deductible "
        + "for Calendar Year 2007";
    Map<String, Object> r07 = MedicarePartBPremiumsProvider.parseNotice(t07, "06-7709", "x",
        "The monthly Part B premium rates to be paid in 2007, including the income-related "
            + "monthly adjustment amounts, are $93.50 (the standard premium), $106.00. The "
            + "annual deductible for 2007 is $131.00");
    assertEquals(93.50, (Double) r07.get("standard_premium"), 0.0);
  }

  @Test void ignoresFiguresForOtherYears() {
    // The 2026 notice also states the 2025 premium; only the notice's own year counts.
    Map<String, Object> r = MedicarePartBPremiumsProvider.parseNotice(T26, "d", "x",
        "than the 2025 standard monthly premium rate for 2025 is $185.00. The Part B standard "
            + "monthly premium rate for all enrollees for 2026 is $202.90. deductible for 2026 is "
            + "$283.00");
    assertEquals(202.90, (Double) r.get("standard_premium"), 0.0);
  }

  @Test void failsWhenPremiumMissing() {
    assertThrows(IllegalStateException.class,
        () -> MedicarePartBPremiumsProvider.parseNotice(T26, "d", "x",
            "deductible for 2026 is $283.00"));
  }

  @Test void filtersNotices() {
    assertTrue(MedicarePartBPremiumsProvider.isAnnualNotice(T26));
    assertFalse(MedicarePartBPremiumsProvider.isAnnualNotice(T26 + "; Correction"));
    assertFalse(MedicarePartBPremiumsProvider.isAnnualNotice(
        "Medicare and Medicaid Programs; Quarterly Listing of Program Issuances"));
    assertFalse(MedicarePartBPremiumsProvider.isAnnualNotice(
        "Hospice Wage Index; Medicare Part B Monthly Actuarial Rates, Corrections"));
  }

  private static final String GOOD_TEXT = "The Part B standard monthly premium rate for all "
      + "enrollees for 2026 is $202.90. The Part B annual deductible for 2026 is $283.00";

  @Test void retriesRateLimitAndReadsCachedNoticeOnce() throws Exception {
    AtomicInteger noticeRequests = new AtomicInteger();
    HttpServer server = server(noticeRequests, 429, GOOD_TEXT);
    try {
      MapCache cache = new MapCache();
      assertEquals(202.90, (Double) fetch(server, cache).next().get("standard_premium"), 0.0);
      assertEquals(2, noticeRequests.get());
      assertEquals(202.90, (Double) fetch(server, cache).next().get("standard_premium"), 0.0);
      assertEquals(2, noticeRequests.get());
    } finally {
      server.stop(0);
    }
  }

  @Test void doesNotCacheTextWithoutTheFigures() throws Exception {
    HttpServer server = server(new AtomicInteger(), 200, "<html>Request Access</html>");
    try {
      MapCache cache = new MapCache();
      assertThrows(IllegalStateException.class, () -> fetch(server, cache));
      assertTrue(cache.entries.isEmpty());
    } finally {
      server.stop(0);
    }
  }

  /** Serves the search and one notice; the first notice request answers {@code firstStatus}. */
  private static HttpServer server(AtomicInteger noticeRequests, int firstStatus, String text)
      throws IOException {
    HttpServer server =
        HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    String base = "http://" + server.getAddress().getHostString() + ":"
        + server.getAddress().getPort();
    server.createContext("/search", exchange -> {
      byte[] body = ("{\"results\":[{\"title\":\"" + T26 + "\",\"document_number\":\"d\","
          + "\"publication_date\":\"2025-11-19\",\"raw_text_url\":\"" + base + "/notice\"}]}")
          .getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(200, body.length);
      exchange.getResponseBody().write(body);
      exchange.close();
    });
    server.createContext("/notice", exchange -> {
      int status = noticeRequests.incrementAndGet() == 1 ? firstStatus : 200;
      byte[] body = text.getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(status, body.length);
      exchange.getResponseBody().write(body);
      exchange.close();
    });
    server.start();
    return server;
  }

  private static Iterator<Map<String, Object>> fetch(HttpServer server, RawCache cache)
      throws IOException {
    Map<String, Object> rateLimit = new LinkedHashMap<String, Object>();
    rateLimit.put("maxRetries", 2);
    rateLimit.put("retryBackoffMs", 10);
    Map<String, Object> source = new LinkedHashMap<String, Object>();
    source.put("type", "http");
    source.put("url", "http://" + server.getAddress().getHostString() + ":"
        + server.getAddress().getPort() + "/search");
    source.put("rateLimit", rateLimit);
    Map<String, Object> table = new LinkedHashMap<String, Object>();
    table.put("name", "medicare_part_b_premiums");
    table.put("source", source);
    Map<String, Object> output = new LinkedHashMap<String, Object>();
    output.put("pattern", "type=medicare_part_b_premiums/");
    Map<String, Object> materialize = new LinkedHashMap<String, Object>();
    materialize.put("output", output);
    table.put("materialize", materialize);
    return new MedicarePartBPremiumsProvider()
        .fetch(EtlPipelineConfig.fromMap(table), new HashMap<String, String>(), cache);
  }

  /** Keeps what the supplier produced, and nothing when it throws. */
  private static final class MapCache implements RawCache {
    private final Map<String, byte[]> entries = new HashMap<String, byte[]>();

    @Override public InputStream openStream(String url) {
      throw new UnsupportedOperationException();
    }

    @Override public InputStream openStream(String key, ContentSupplier onMiss)
        throws IOException {
      byte[] body = entries.get(key);
      if (body == null) {
        try (InputStream in = onMiss.open()) {
          ByteArrayOutputStream out = new ByteArrayOutputStream();
          byte[] buf = new byte[1024];
          int n;
          while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
          }
          body = out.toByteArray();
        }
        entries.put(key, body);
      }
      return new ByteArrayInputStream(body);
    }

    @Override public boolean isEnabled() {
      return true;
    }
  }
}
