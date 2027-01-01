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
package org.apache.calcite.adapter.govdata.officials;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.PipelineClock;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.housing.HmdaLoanLevelAggregateProvider.ResumableHttpStream;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.time.LocalDate;

/**
 * The current data file of one Harvard Dataverse dataset, read through the raw cache.
 *
 * <p>These datasets change after an election, so the dataset API is asked for the latest version
 * only every {@link #CHECK_INTERVAL_DAYS} days; in between the stored file is served with no
 * request at all. When a due check is refused or the host cannot be reached, the stored file is
 * served and the version is reported as unchecked since the last successful check; after
 * {@link #MAX_UNCHECKED_DAYS} days without one the fetch fails. A refused request is never
 * repeated in the same run, and not before the next day (or the server's {@code Retry-After},
 * when that is longer).
 */
final class DataverseVersionedFile {

  private static final Logger LOGGER = LoggerFactory.getLogger(DataverseVersionedFile.class);

  static final int CHECK_INTERVAL_DAYS = 21;
  static final int MAX_UNCHECKED_DAYS = 90;
  /** Raw cache key of the record of the last successful version check. */
  static final String STATE_KEY = "dataverse-version-check";

  private static final String USER_AGENT = "Apache-Calcite-GovData/1.0";
  private static final long BACKOFF_MS = 5_000L;
  private static final int SECONDS_PER_DAY = 86_400;
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Set once the host refuses a request; the other tables of this run then leave it alone. */
  private static volatile boolean hostRefused;

  /** The request was refused or the host could not be reached. */
  static final class Unavailable extends IOException {
    private static final long serialVersionUID = 1L;
    /** The server's {@code Retry-After} in seconds, 0 when it named none. */
    final long retryAfterSeconds;

    Unavailable(String message, long retryAfterSeconds, Throwable cause) {
      super(message, cause);
      this.retryAfterSeconds = retryAfterSeconds;
    }
  }

  /** The requests made to the host. */
  interface Transport {
    /** The dataset API response body. */
    byte[] metadata(String url) throws IOException;

    /** The data file body. */
    InputStream file(String url) throws IOException;
  }

  /** Picks the file to download and the source note from the dataset response. */
  interface Selector {
    String fileUrl(String datasetJson) throws IOException;

    String release(String datasetJson) throws IOException;
  }

  /** The file's bytes and the note naming the dataset version they came from. */
  static final class Content {
    final byte[] bytes;
    final String release;

    Content(byte[] bytes, String release) {
      this.bytes = bytes;
      this.release = release;
    }
  }

  private DataverseVersionedFile() {
  }

  static Content read(String table, String datasetUrl, Selector selector, RawCache rawCache,
      String label) throws IOException {
    return read(table, datasetUrl, selector, rawCache, http(label));
  }

  static Content read(String table, String datasetUrl, Selector selector, RawCache rawCache,
      Transport transport) throws IOException {
    ObjectNode state = readState(table, rawCache);
    LocalDate today = PipelineClock.today();
    if (state != null) {
      LocalDate checkedOn = LocalDate.parse(state.get("checkedOn").asText());
      if (today.isBefore(checkedOn.plusDays(CHECK_INTERVAL_DAYS))) {
        LOGGER.info("{}: dataset version checked {}; next check due {}", table, checkedOn,
            checkedOn.plusDays(CHECK_INTERVAL_DAYS));
        return stored(state, rawCache, transport);
      }
      JsonNode notBefore = state.get("notBefore");
      if (notBefore != null && today.isBefore(LocalDate.parse(notBefore.asText()))) {
        return unchecked(table, state, rawCache, transport,
            new Unavailable("no request before " + notBefore.asText(), 0, null));
      }
    }
    try {
      if (hostRefused) {
        throw new Unavailable("the host already refused a request in this run", 0, null);
      }
      String json = new String(transport.metadata(datasetUrl), "UTF-8");
      String url = selector.fileUrl(json);
      String release = selector.release(json);
      byte[] bytes = readFile(url, rawCache, transport);
      ObjectNode next = MAPPER.createObjectNode();
      next.put("fileUrl", url);
      next.put("release", release);
      next.put("checkedOn", today.toString());
      rawCache.store(STATE_KEY, MAPPER.writeValueAsBytes(next));
      return new Content(bytes, release);
    } catch (Unavailable e) {
      hostRefused = true;
      if (state == null) {
        throw e;
      }
      long days = Math.max(1L,
          (e.retryAfterSeconds + SECONDS_PER_DAY - 1) / SECONDS_PER_DAY);
      state.put("notBefore", today.plusDays(days).toString());
      rawCache.store(STATE_KEY, MAPPER.writeValueAsBytes(state));
      return unchecked(table, state, rawCache, transport, e);
    }
  }

  private static Content unchecked(String table, ObjectNode state, RawCache rawCache,
      Transport transport, Unavailable cause) throws IOException {
    LocalDate checkedOn = LocalDate.parse(state.get("checkedOn").asText());
    if (PipelineClock.today().isAfter(checkedOn.plusDays(MAX_UNCHECKED_DAYS))) {
      throw new IOException(table + ": dataset version unchecked since " + checkedOn
          + ", more than " + MAX_UNCHECKED_DAYS + " days: " + cause.getMessage(), cause);
    }
    LOGGER.warn("{}: dataset version unchecked since {}; keeping the stored copy ({}): {}",
        table, checkedOn, state.get("release").asText(), cause.getMessage());
    return stored(state, rawCache, transport);
  }

  private static Content stored(ObjectNode state, RawCache rawCache, Transport transport)
      throws IOException {
    return new Content(readFile(state.get("fileUrl").asText(), rawCache, transport),
        state.get("release").asText());
  }

  private static byte[] readFile(final String url, RawCache rawCache, final Transport transport)
      throws IOException {
    try (InputStream in = rawCache.openStream(url, () -> transport.file(url))) {
      return drain(in);
    }
  }

  private static ObjectNode readState(String table, RawCache rawCache) throws IOException {
    InputStream in = rawCache.openStored(STATE_KEY);
    if (in == null) {
      return null;
    }
    JsonNode root;
    try (InputStream stored = in) {
      root = MAPPER.readTree(stored);
    }
    if (!root.hasNonNull("fileUrl") || !root.hasNonNull("release")
        || !root.hasNonNull("checkedOn")) {
      throw new IOException(table + ": stored version-check entry is incomplete");
    }
    return (ObjectNode) root;
  }

  private static byte[] drain(InputStream in) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[1 << 16];
    int n;
    while ((n = in.read(buf)) != -1) {
      out.write(buf, 0, n);
    }
    return out.toByteArray();
  }

  /** Whether the status means "not now" rather than that the request is wrong. */
  static boolean isRefusal(int status) {
    return status == 403 || status == 429 || status == 500 || status == 502
        || status == 503 || status == 504;
  }

  private static Transport http(final String label) {
    return new Transport() {
      @Override public byte[] metadata(String url) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        conn.setConnectTimeout(60_000);
        conn.setReadTimeout(60_000);
        conn.setRequestProperty("User-Agent", USER_AGENT);
        int status;
        try {
          NetworkOutageWait.connect(conn);
          status = conn.getResponseCode();
          if (status == HttpURLConnection.HTTP_OK) {
            try (InputStream in = conn.getInputStream()) {
              return drain(in);
            }
          }
        } catch (IOException e) {
          throw new Unavailable(label + " dataset request failed: " + e.getMessage(), 0, e);
        }
        String message = label + " dataset request to " + url + " returned HTTP " + status;
        if (isRefusal(status)) {
          throw new Unavailable(message, retryAfter(conn.getHeaderField("Retry-After")), null);
        }
        throw new IOException(message);
      }

      @Override public InputStream file(String url) throws IOException {
        try {
          return ResumableHttpStream.open(label, USER_AGENT, url, BACKOFF_MS);
        } catch (IOException e) {
          throw new Unavailable(label + " download failed: " + e.getMessage(), 0, e);
        }
      }
    };
  }

  /** The delay-seconds form of {@code Retry-After}; 0 when absent or given as a date. */
  static long retryAfter(String header) {
    if (header == null || !header.trim().matches("\\d{1,9}")) {
      return 0;
    }
    return Long.parseLong(header.trim());
  }

  static void resetRefusalForTest() {
    hostRefused = false;
  }
}
