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
package org.apache.calcite.adapter.govdata.fiscal;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Completing a bulk download the server cuts off, with and without {@code Range} support. */
@Tag("unit")
class BulkCsvResumeTest {

  private static final byte[] FILE = new byte[600_000];

  static {
    new Random(1).nextBytes(FILE);
  }

  /** How the server answers a request carrying a {@code Range} header. */
  private enum Ranges { HONOURED, REFUSED_416, IGNORED }

  private final List<String> ranges = new ArrayList<String>();
  private HttpServer server;

  @AfterEach void stop() {
    server.stop(0);
  }

  /**
   * Serves {@link #FILE}; response {@code i} ends after {@code cuts[i]} bytes of its body (all of
   * it once the list is used up) and carries {@code etags[min(i, last)]}.
   */
  private String serve(final Ranges mode, final int[] cuts, final String... etags)
      throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/f.zip", new HttpHandler() {
      private int served;

      @Override public void handle(HttpExchange x) throws IOException {
        String range = x.getRequestHeaders().getFirst("Range");
        ranges.add(range);
        if (range != null && mode == Ranges.REFUSED_416) {
          x.getResponseHeaders().add("Accept-Ranges", "none");
          x.sendResponseHeaders(416, -1);
          x.close();
          return;
        }
        int from = range != null && mode == Ranges.HONOURED
            ? Integer.parseInt(range.substring("bytes=".length(), range.length() - 1)) : 0;
        int i = served++;
        x.getResponseHeaders().add("ETag", etags[Math.min(i, etags.length - 1)]);
        x.sendResponseHeaders(from > 0 ? 206 : 200, FILE.length - from);
        int send = i < cuts.length ? Math.min(cuts[i], FILE.length - from) : FILE.length - from;
        OutputStream out = x.getResponseBody();
        out.write(FILE, from, send);
        out.flush();
        x.close();
      }
    });
    server.start();
    return "http://127.0.0.1:" + server.getAddress().getPort() + "/f.zip";
  }

  private static byte[] readAll(String url) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    try (InputStream in = AbstractBulkCsvProvider.openUrl(url)) {
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) != -1) {
        out.write(buf, 0, n);
      }
    }
    return out.toByteArray();
  }

  @Test void resumesWithRangeWhenHonoured() throws IOException {
    String url = serve(Ranges.HONOURED, new int[] {200_000}, "\"a\"");
    assertArrayEquals(FILE, readAll(url));
    assertEquals(2, ranges.size());
  }

  @Test void rereadsFromTheStartWhenRangeIsRefused() throws IOException {
    // The second whole-file response is cut before it reaches the bytes already delivered.
    String url = serve(Ranges.REFUSED_416, new int[] {200_000, 100_000, 400_000}, "\"a\"");
    assertArrayEquals(FILE, readAll(url));
    long ranged = ranges.stream().filter(r -> r != null).count();
    assertEquals(1, ranged, "a refused range is not asked for again");
  }

  @Test void rereadsFromTheStartWhenRangeIsIgnored() throws IOException {
    String url = serve(Ranges.IGNORED, new int[] {200_000}, "\"a\"");
    assertArrayEquals(FILE, readAll(url));
  }

  @Test void refusesToSpliceADifferentBuildOfTheFile() throws IOException {
    String url = serve(Ranges.REFUSED_416, new int[] {200_000}, "\"a\"", "\"b\"");
    IOException e = assertThrows(IOException.class, () -> readAll(url));
    assertTrue(e.getMessage().contains("ETag"), e.getMessage());
  }

  @Test void abandonsADownloadThatNeverGetsFurther() throws IOException {
    int[] cuts = new int[40];
    java.util.Arrays.fill(cuts, 100_000);
    cuts[0] = 200_000;
    String url = serve(Ranges.REFUSED_416, cuts, "\"a\"");
    IOException e = assertThrows(IOException.class, () -> readAll(url));
    assertTrue(e.getMessage().contains("made no progress"), e.getMessage());
  }
}
