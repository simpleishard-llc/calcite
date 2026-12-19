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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A raw cache that cannot be read to its end fails the fetch instead of yielding a prefix. */
@Tag("unit")
public class HttpSourceTruncatedRawCacheTest {

  @TempDir File tempDir;

  /** Leaves every record unchanged, which routes the fetch through the streaming cache reader. */
  public static class PassThroughTransformer implements PerRecordResponseTransformer {
    @Override public String transform(String response, RequestContext context) {
      return response;
    }

    @Override public void transformRecord(Map<String, Object> row, RequestContext context) {
    }
  }

  private Iterator<Map<String, Object>> fetchCached(String body) throws IOException {
    Map<String, Object> pagination = new HashMap<String, Object>();
    pagination.put("type", "page");
    Map<String, Object> response = new HashMap<String, Object>();
    response.put("format", "json");
    response.put("pagination", pagination);
    HttpSourceConfig config = HttpSourceConfig.builder()
        .url("https://example.invalid/data")
        .response(HttpSourceConfig.ResponseConfig.fromMap(response))
        .rawCache(HttpSourceConfig.RawCacheConfig.enabled())
        .build();
    Map<String, Object> hooks = new HashMap<String, Object>();
    hooks.put("responseTransformer", PassThroughTransformer.class.getName());

    String root = new File(tempDir, "raw").getAbsolutePath();
    Map<String, String> variables = Collections.singletonMap("year", "2021");
    File cache = new File(HttpSource.buildRawCachePath(root, variables, null, 0, false));
    Files.createDirectories(cache.getParentFile().toPath());
    Files.write(cache.toPath(), body.getBytes(StandardCharsets.UTF_8));

    return new HttpSource(config, HooksConfig.fromMap(hooks), new LocalFileStorageProvider(), root)
        .fetch(variables);
  }

  private static int drain(Iterator<Map<String, Object>> rows) {
    int n = 0;
    while (rows.hasNext()) {
      rows.next();
      n++;
    }
    return n;
  }

  @Test void completeCacheYieldsEveryRecord() throws IOException {
    assertEquals(2, drain(fetchCached("{\"results\":[{\"a\":1},{\"a\":2}]}")));
  }

  @Test void truncatedCacheFailsTheFetch() throws IOException {
    Iterator<Map<String, Object>> rows = fetchCached("{\"results\":[{\"a\":1},{\"a\":");
    assertThrows(RuntimeException.class, () -> drain(rows));
  }

  @Test void cacheCutBetweenRecordsFailsTheFetch() throws IOException {
    Iterator<Map<String, Object>> rows = fetchCached("{\"results\":[{\"a\":1},");
    assertThrows(RuntimeException.class, () -> drain(rows));
  }
}
