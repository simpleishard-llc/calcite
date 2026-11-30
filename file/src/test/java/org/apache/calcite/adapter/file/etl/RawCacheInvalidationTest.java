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

import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that a raw cache entry can be invalidated, which is what lets a freshness gate see past
 * it, without removing the entry from under another process that shares it.
 *
 * <p>An entry is validated by existence alone — these are immutable and staleness is decided by the
 * tracker rather than a TTL — and nothing used to remove one short of a force-download or a full
 * reprocess. Two gates need to:
 *
 * <ul>
 *   <li>A probe gate (etag / last_modified) reaches the network on its own, so it can tell the
 *       content changed. Without invalidating the entry, the fetch that follows is then handed the very
 *       bytes the probe just called out of date.</li>
 *   <li>A hash gate has no probe at all — it is computed from the fetched body. Served a cached
 *       body it hashes what it already had, matches its own stored token, and reports "unchanged"
 *       every run while the source moves.</li>
 * </ul>
 *
 * <p>Either way the revision is written off as seen and no later run looks again, so the failure is
 * silent and permanent rather than loud.
 */
@Tag("unit")
public class RawCacheInvalidationTest {

  private final AtomicInteger requests = new AtomicInteger();
  private volatile String body;
  private HttpServer server;

  @BeforeEach void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
    server.createContext("/data", exchange -> {
      requests.incrementAndGet();
      byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(200, bytes.length);
      try (OutputStream out = exchange.getResponseBody()) {
        out.write(bytes);
      }
    });
    server.start();
    body = "[{\"id\":\"old\"}]";
  }

  @AfterEach void stopServer() {
    server.stop(0);
  }

  private HttpSource sourceWithCache(Path cacheRoot, StorageProvider storage) {
    Map<String, Object> rawCache = new LinkedHashMap<String, Object>();
    rawCache.put("enabled", true);
    Map<String, Object> source = new LinkedHashMap<String, Object>();
    source.put("url", "http://localhost:" + server.getAddress().getPort() + "/data");
    source.put("rawCache", rawCache);
    HttpSourceConfig config = HttpSourceConfig.fromMap(source);
    return new HttpSource(config, (HooksConfig) null, storage,
        cacheRoot.toString() + "/tbl", cacheRoot.toString());
  }

  private HttpSource sourceWithCache(Path cacheRoot) {
    return sourceWithCache(cacheRoot, new LocalFileStorageProvider());
  }

  private static Map<String, String> batch(String year) {
    Map<String, String> v = new LinkedHashMap<String, String>();
    v.put("year", year);
    return v;
  }

  private static String entryPath(Path cacheRoot, Map<String, String> variables) {
    return HttpSource.buildRawCachePath(cacheRoot.toString() + "/tbl", variables, null, 0, false);
  }

  private static String fetchId(HttpSource source, Map<String, String> variables)
      throws IOException {
    Iterator<Map<String, Object>> rows =
        source.fetch(new LinkedHashMap<String, String>(variables));
    String id = String.valueOf(rows.next().get("id"));
    assertFalse(rows.hasNext(), "one record expected");
    return id;
  }

  @Test void refetchesAnInvalidatedEntryAndThenReusesIt(@TempDir Path tmp) throws Exception {
    HttpSource source = sourceWithCache(tmp);
    assertEquals("old", fetchId(source, batch("2024")));
    body = "[{\"id\":\"new\"}]";
    assertEquals("old", fetchId(source, batch("2024")), "a current entry is served from cache");

    source.invalidateRawCache(batch("2024"));
    assertTrue(new LocalFileStorageProvider().exists(entryPath(tmp, batch("2024"))),
        "the entry stays in storage for processes sharing it");

    assertEquals("new", fetchId(source, batch("2024")));
    assertEquals("new", fetchId(source, batch("2024")));
    assertEquals(2, requests.get(), "the rewritten entry is current again");
  }

  /** Another process invalidates between this one's existence check and its read. */
  @Test void aSharedEntryStaysReadableWhileAnotherSourceInvalidatesIt(@TempDir Path tmp)
      throws Exception {
    HttpSource other = sourceWithCache(tmp);
    assertEquals("old", fetchId(other, batch("2024")));

    LocalFileStorageProvider storage = new LocalFileStorageProvider() {
      @Override public InputStream openInputStream(String path) throws IOException {
        other.invalidateRawCache(batch("2024"));
        return super.openInputStream(path);
      }
    };

    assertEquals("old", fetchId(sourceWithCache(tmp, storage), batch("2024")));
  }

  /** Only the named batch is invalidated; a sibling period keeps being served from cache. */
  @Test void leavesOtherBatchesAlone(@TempDir Path tmp) throws Exception {
    HttpSource source = sourceWithCache(tmp);
    fetchId(source, batch("2023"));
    fetchId(source, batch("2024"));
    body = "[{\"id\":\"new\"}]";

    source.invalidateRawCache(batch("2024"));

    assertEquals("old", fetchId(source, batch("2023")),
        "an unrelated period must keep its entry — dropping it would force a needless re-download");
    assertEquals("new", fetchId(source, batch("2024")));
  }

  /** Nothing cached is not a failure — it is the ordinary first-sighting case. */
  @Test void invalidatingAnAbsentEntryLeavesTheFetchToTheSource(@TempDir Path tmp)
      throws Exception {
    HttpSource source = sourceWithCache(tmp);

    source.invalidateRawCache(batch("2024"));

    assertEquals("old", fetchId(source, batch("2024")));
    assertEquals("old", fetchId(source, batch("2024")));
    assertEquals(1, requests.get(), "the fetched body is cached and current");
  }

  /** A table with no raw cache has nothing to invalidate and must not fail trying. */
  @Test void isANoOpWhenTheTableDoesNotCache(@TempDir Path tmp) {
    Map<String, Object> rawCache = new LinkedHashMap<String, Object>();
    rawCache.put("enabled", false);
    Map<String, Object> source = new LinkedHashMap<String, Object>();
    source.put("url", "https://example.invalid/data.csv");
    source.put("rawCache", rawCache);
    HttpSource noCache = new HttpSource(HttpSourceConfig.fromMap(source), (HooksConfig) null,
        new LocalFileStorageProvider(), null, tmp.toString());

    assertDoesNotThrow(() -> noCache.invalidateRawCache(batch("2024")));
  }
}
