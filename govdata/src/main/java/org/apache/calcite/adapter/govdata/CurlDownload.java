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
// storage-provider-guard:ignore-file — downloads into a transient local temp artifact
package org.apache.calcite.adapter.govdata;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Downloads a document with the system {@code curl}, for sites whose edge filter refuses the
 * JVM's HTTP client.
 *
 * <p>Observed: {@code hts.usitc.gov} and {@code www.usitc.gov} answer {@code HTTP 403} to the JVM
 * client under its own or a project User-Agent (2026-12-04); {@code www.kansascityfed.org}
 * resets or never answers a document request from it (2026-12-18). Both serve {@code curl}.
 * {@code curl} runs unmodified and identifies itself; {@code -q} keeps a local {@code .curlrc}
 * from changing the request. A host without {@code curl} fails with the launch error.
 */
public final class CurlDownload {

  private static final Logger LOGGER = LoggerFactory.getLogger(CurlDownload.class);

  private static final String CONNECT_TIMEOUT_SECONDS = "60";
  private static final String MAX_TIME_SECONDS = "900";
  private static final int MAX_ATTEMPTS = 4;
  private static final int EXIT_COULD_NOT_RESOLVE_HOST = 6;
  private static final int EXIT_COULD_NOT_CONNECT = 7;

  private CurlDownload() {
  }

  /**
   * Writes the body of {@code url} to {@code dest}. HTTP 429, 500 and 503 and failed transfers
   * are retried; any other non-200 status fails at once.
   */
  public static void download(String url, Map<String, String> headers, Path dest) throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      int status;
      try {
        status = NetworkOutageWait.call("GET " + url, () -> curl(url, headers, dest));
      } catch (IOException e) {
        LOGGER.warn("curl download failed (attempt {}/{}): {}", attempt, MAX_ATTEMPTS,
            e.getMessage());
        last = e;
        sleep(attempt);
        continue;
      }
      if (status == 200) {
        return;
      }
      last = new IOException("HTTP " + status + " from " + url);
      if (status != 429 && status != 500 && status != 503) {
        throw last;
      }
      LOGGER.warn("curl download: HTTP {} (attempt {}/{}) for {}", status, attempt,
          MAX_ATTEMPTS, url);
      sleep(attempt);
    }
    throw new IOException("curl download: retries exhausted for " + url + ": "
        + last.getMessage(), last);
  }

  /** Runs one transfer and returns the HTTP status. */
  private static int curl(String url, Map<String, String> headers, Path dest) throws IOException {
    List<String> command = new ArrayList<String>();
    command.add("curl");
    command.add("-q");
    command.add("--silent");
    command.add("--show-error");
    command.add("--location");
    command.add("--connect-timeout");
    command.add(CONNECT_TIMEOUT_SECONDS);
    command.add("--max-time");
    command.add(MAX_TIME_SECONDS);
    if (headers != null) {
      for (Map.Entry<String, String> h : headers.entrySet()) {
        command.add("--header");
        command.add(h.getKey() + ": " + h.getValue());
      }
    }
    command.add("--output");
    command.add(dest.toString());
    command.add("--write-out");
    command.add("\n%{http_code}");
    command.add("--url");
    command.add(url);

    Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
    try {
      String output = readAll(process.getInputStream()).trim();
      int exit = process.waitFor();
      if (exit == EXIT_COULD_NOT_RESOLVE_HOST) {
        throw new UnknownHostException(output);
      }
      if (exit == EXIT_COULD_NOT_CONNECT) {
        throw new ConnectException(output);
      }
      if (exit != 0) {
        throw new IOException("curl exited " + exit + " for " + url + ": " + output);
      }
      return Integer.parseInt(output.substring(output.lastIndexOf('\n') + 1));
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("interrupted while downloading " + url, e);
    } finally {
      process.destroy();
    }
  }

  private static String readAll(InputStream in) throws IOException {
    try (InputStream stream = in) {
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      stream.transferTo(bytes);
      return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
    }
  }

  private static void sleep(int attempt) throws IOException {
    try {
      Thread.sleep(1000L * attempt);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("interrupted while waiting to retry", e);
    }
  }
}
