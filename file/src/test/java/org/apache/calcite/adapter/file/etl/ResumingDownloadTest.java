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
package org.apache.calcite.adapter.file.etl;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A body that the server cuts part-way is continued from the byte where it stopped when the
 * server supports ranges and identifies the file with a strong ETag.
 */
@Tag("unit")
class ResumingDownloadTest {

  private static final byte[] PAYLOAD = payload(100_000);

  private static byte[] payload(int n) {
    byte[] b = new byte[n];
    for (int i = 0; i < n; i++) {
      b[i] = (byte) (i * 31 + 7);
    }
    return b;
  }

  /** Serves PAYLOAD; each full (non-Range) response is cut after {@code cutAt} bytes. */
  private static final class CuttingServer implements AutoCloseable {
    final ServerSocket socket;
    final List<String> ranges = Collections.synchronizedList(new ArrayList<String>());
    final AtomicBoolean honourRange;
    final String etag;
    final int cutAt;
    final Thread thread;

    CuttingServer(String etag, boolean honourRange, int cutAt) throws IOException {
      this.socket = new ServerSocket(0, 50, InetAddress.getByName("localhost"));
      this.etag = etag;
      this.honourRange = new AtomicBoolean(honourRange);
      this.cutAt = cutAt;
      this.thread = new Thread(this::serve);
      this.thread.setDaemon(true);
      this.thread.start();
    }

    String url() {
      return "http://localhost:" + socket.getLocalPort() + "/file.csv";
    }

    private void serve() {
      try {
        while (true) {
          try (Socket s = socket.accept()) {
            handle(s);
          }
        }
      } catch (IOException e) {
        // socket closed by close()
      }
    }

    private void handle(Socket s) throws IOException {
      byte[] buf = new byte[8192];
      int n = s.getInputStream().read(buf);
      String request = new String(buf, 0, Math.max(n, 0), StandardCharsets.ISO_8859_1);
      String range = null;
      for (String line : request.split("\r\n")) {
        if (line.toLowerCase().startsWith("range:")) {
          range = line.substring(6).trim();
        }
      }
      OutputStream out = s.getOutputStream();
      if (range != null && honourRange.get()) {
        ranges.add(range);
        int from = Integer.parseInt(range.substring("bytes=".length(), range.length() - 1));
        int len = PAYLOAD.length - from;
        out.write(("HTTP/1.1 206 Partial Content\r\nContent-Length: " + len
            + "\r\nContent-Range: bytes " + from + "-" + (PAYLOAD.length - 1) + "/"
            + PAYLOAD.length + "\r\nETag: " + etag + "\r\nConnection: close\r\n\r\n")
            .getBytes(StandardCharsets.ISO_8859_1));
        out.write(PAYLOAD, from, len);
      } else {
        out.write(("HTTP/1.1 200 OK\r\nContent-Length: " + PAYLOAD.length
            + "\r\nAccept-Ranges: bytes\r\nETag: " + etag + "\r\nConnection: close\r\n\r\n")
            .getBytes(StandardCharsets.ISO_8859_1));
        out.write(PAYLOAD, 0, cutAt);
      }
      out.flush();
    }

    @Override public void close() throws IOException {
      socket.close();
    }
  }

  private static byte[] readAll(InputStream in) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[4096];
    int n;
    while ((n = in.read(buf)) != -1) {
      out.write(buf, 0, n);
    }
    return out.toByteArray();
  }

  @Test void cutBodyContinuesFromTheByteWhereItStopped() throws Exception {
    try (CuttingServer server = new CuttingServer("\"abc-1\"", true, 40_000)) {
      SharedHttpClient.Response r = SharedHttpClient.execute(
          new SharedHttpClient.Request("GET", server.url()));
      assertArrayEquals(PAYLOAD, readAll(r.getInputStream()));
      assertEquals(1, server.ranges.size());
      assertEquals("bytes=40000-", server.ranges.get(0));
    }
  }

  @Test void serverThatIgnoresRangeSurfacesTheOriginalTruncation() throws Exception {
    try (CuttingServer server = new CuttingServer("\"abc-1\"", false, 40_000)) {
      SharedHttpClient.Response r = SharedHttpClient.execute(
          new SharedHttpClient.Request("GET", server.url()));
      IOException e = assertThrows(IOException.class, () -> readAll(r.getInputStream()));
      assertTrue(e.getMessage().contains("bytes received"), e.toString());
    }
  }

  @Test void weakEtagIsNeverResumed() throws Exception {
    try (CuttingServer server = new CuttingServer("W/\"abc-1\"", true, 40_000)) {
      SharedHttpClient.Response r = SharedHttpClient.execute(
          new SharedHttpClient.Request("GET", server.url()));
      assertThrows(IOException.class, () -> readAll(r.getInputStream()));
      assertTrue(server.ranges.isEmpty());
    }
  }
}
