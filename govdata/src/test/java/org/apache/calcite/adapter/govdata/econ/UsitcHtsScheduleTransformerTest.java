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

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Row grain of {@link UsitcHtsScheduleTransformer}: one row per HTS-8 rate line, from export
 * excerpts served over a local HTTP server.
 */
@Tag("unit")
public class UsitcHtsScheduleTransformerTest {

  private HttpServer server;
  /** Titles served by successive currentRelease requests; the last one repeats. */
  private String[] releaseTitles = {"Revision 24 (2026)"};

  @AfterEach void stop() {
    if (server != null) {
      server.stop(0);
    }
  }

  @Test public void statisticalLinesFoldIntoTheirEightDigitRateLine() throws IOException {
    List<Map<String, Object>> rows =
        rows("["
            + line("0101", "Live horses:", "", "", "") + ","
            + line("", "Horses:", "", "", "") + ","
            + line("0101.21.00", "Purebred breeding animals", "", "Free", "Free") + ","
            + line("0101.21.00.10", "Males", "\"No.\"", "", "") + ","
            + line("0101.21.00.20", "Females", "\"No.\"", "", "") + ","
            + line("0101.30.00.00", "Asses", "\"No.\"", "6.8%", "15%") + ","
            + line("9006.59.15", "Valued over $10 each", "", "Free", "20%") + ","
            + line("9006.59.15.20", "With flash", "\"No.\"", "", "20%") + ","
            + line("9006.59.15.40", "Other", "\"kg\",\"\"", "", "")
            + "]");

    assertEquals(3, rows.size());
    assertEquals("01012100", rows.get(0).get("hts8"));
    assertEquals("010121", rows.get(0).get("hs6"));
    assertEquals("Purebred breeding animals", rows.get(0).get("description"));
    assertEquals("Free", rows.get(0).get("general_rate"));
    assertEquals("No.", rows.get(0).get("unit_of_quantity"));
    assertEquals("01013000", rows.get(1).get("hts8"));
    assertEquals("6.8%", rows.get(1).get("general_rate"));
    assertEquals("90065915", rows.get(2).get("hts8"));
    assertEquals("20%", rows.get(2).get("column2_rate"));
    assertEquals("No., kg", rows.get(2).get("unit_of_quantity"));
  }

  @Test public void rateLineWithoutRatesIsStillARow() throws IOException {
    List<Map<String, Object>> rows =
        rows("[" + line("9903.17.01", "First quota period", "", "", "") + "]");

    assertEquals(1, rows.size());
    assertNull(rows.get(0).get("general_rate"));
    assertNull(rows.get(0).get("unit_of_quantity"));
  }

  @Test public void statisticalLineWithItsOwnRateFails() {
    String body = "["
        + line("0101.21.00", "Purebred breeding animals", "", "Free", "Free") + ","
        + line("0101.21.00.10", "Males", "\"No.\"", "5%", "") + "]";

    assertThrows(IllegalStateException.class, () -> rows(body));
  }

  @Test public void secondLineUnderATenDigitRateLineFails() {
    String body = "["
        + line("0101.30.00.00", "Asses", "\"No.\"", "6.8%", "15%") + ","
        + line("0101.30.00.10", "Other asses", "\"No.\"", "", "") + "]";

    assertThrows(IllegalStateException.class, () -> rows(body));
  }

  @Test public void nonContiguousCodeFails() {
    String body = "["
        + line("0101.21.00", "Purebred", "", "Free", "Free") + ","
        + line("0101.29.00", "Other", "", "Free", "20%") + ","
        + line("0101.21.00.10", "Males", "\"No.\"", "", "") + "]";

    assertThrows(IllegalStateException.class, () -> rows(body));
  }

  @Test public void truncatedExportFails() {
    String body = "[" + line("0101.21.00", "Purebred", "", "Free", "Free") + ",";

    assertThrows(RuntimeException.class, () -> rows(body));
  }

  @Test public void rowsCarryTheEditionYearOfTheReleaseServed() throws IOException {
    releaseTitles = new String[] {"(2027)"};

    List<Map<String, Object>> rows =
        rows("[" + line("0101.21.00", "Purebred", "", "Free", "Free") + "]");

    assertEquals(2027, rows.get(0).get("year"));
  }

  @Test public void releaseTitleWithoutAYearFails() {
    releaseTitles = new String[] {"Basic Edition"};

    assertThrows(IOException.class,
        () -> rows("[" + line("0101.21.00", "Purebred", "", "Free", "Free") + "]"));
  }

  @Test public void releaseChangingDuringTheDownloadFails() {
    releaseTitles = new String[] {"Revision 24 (2026)", "(2027)"};

    assertThrows(IOException.class,
        () -> rows("[" + line("0101.21.00", "Purebred", "", "Free", "Free") + "]"));
  }

  private static String line(String htsno, String description, String units, String general,
      String other) {
    return "{\"htsno\":\"" + htsno + "\",\"description\":\"" + description + "\",\"units\":["
        + units + "],\"general\":\"" + general + "\",\"special\":\"\",\"other\":\"" + other
        + "\"}";
  }

  private List<Map<String, Object>> rows(String body) throws IOException {
    stop();
    final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext("/export", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
          out.write(bytes);
        }
      }
    });
    final AtomicInteger releaseRequests = new AtomicInteger();
    final String[] titles = releaseTitles;
    server.createContext("/currentRelease", new HttpHandler() {
      @Override public void handle(HttpExchange exchange) throws IOException {
        int n = Math.min(releaseRequests.getAndIncrement(), titles.length - 1);
        byte[] release =
            ("{\"title\":\"" + titles[n] + "\"}").getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, release.length);
        try (OutputStream out = exchange.getResponseBody()) {
          out.write(release);
        }
      }
    });
    server.start();
    String url = "http://" + server.getAddress().getHostString() + ":"
        + server.getAddress().getPort() + "/export";

    Iterator<Map<String, Object>> iterator =
        new UsitcHtsScheduleTransformer().fetchAndTransform(
            RequestContext.builder().url(url).build());
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    while (iterator.hasNext()) {
      rows.add(iterator.next());
    }
    return rows;
  }
}
