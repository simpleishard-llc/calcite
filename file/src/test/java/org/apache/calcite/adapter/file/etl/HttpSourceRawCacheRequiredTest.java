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

import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A response that is read back from the raw cache file is refused without a raw cache. */
@Tag("unit")
public class HttpSourceRawCacheRequiredTest {

  @TempDir File tempDir;

  private static HttpSourceConfig.Builder source(String format, String pagination) {
    Map<String, Object> paginationMap = new HashMap<String, Object>();
    paginationMap.put("type", pagination);
    Map<String, Object> response = new HashMap<String, Object>();
    response.put("format", format);
    response.put("pagination", paginationMap);
    return HttpSourceConfig.builder()
        .url("https://example.invalid/data")
        .response(HttpSourceConfig.ResponseConfig.fromMap(response));
  }

  private static void assertRefused(HttpSourceConfig config) {
    IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
        () -> new HttpSource(config).fetch(Collections.<String, String>emptyMap()));
    assertTrue(e.getMessage().contains("rawCache"), e.getMessage());
  }

  @Test void extractPatternWithoutRawCacheIsRefused() {
    assertRefused(source("csv", "none").extractPattern("*.csv").build());
    assertRefused(source("json", "none").extractPattern("*.json").build());
  }

  @Test void rawCacheEnabledWithoutACachePathIsRefused() {
    assertRefused(source("csv", "none")
        .extractPattern("*.csv")
        .rawCache(HttpSourceConfig.RawCacheConfig.enabled())
        .build());
  }

  @Test void extractPatternWithPagedPaginationIsRefused() {
    HttpSourceConfig config = source("json", "offset")
        .extractPattern("*.json")
        .rawCache(HttpSourceConfig.RawCacheConfig.enabled())
        .build();
    HttpSource cached =
        new HttpSource(config, (HooksConfig) null, new LocalFileStorageProvider(),
            new File(tempDir, "raw").getAbsolutePath());
    IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
        () -> cached.fetch(Collections.<String, String>emptyMap()));
    assertTrue(e.getMessage().contains("rawCache"), e.getMessage());
  }

  @Test void rowStreamedFormatsWithoutRawCacheAreRefused() {
    assertRefused(source("csv", "none").build());
    assertRefused(source("tsv", "none").build());
    assertRefused(source("fixed_width", "none").build());
  }

  @Test void csvStreamNeedsNoRawCache() throws IOException {
    // The iterator connects on first read, so fetch() alone proves the configuration is accepted
    assertNotNull(
        new HttpSource(source("csv", "csv_stream").extractPattern("*.csv").build())
            .fetch(Collections.<String, String>emptyMap()));
  }
}
