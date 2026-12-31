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
package org.apache.calcite.adapter.file.iceberg;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers {@link IcebergSchemaCache#installBundled}: the cache a JAR ships is the one served,
 * whatever an earlier JAR or process left in the cache directory.
 */
// The cache directory is selected by a system property, so every method here mutates process-wide
// state that any concurrently-running test would read. Serialize on that resource and keep the
// methods on one thread; without this the suite interleaves and methods fail on each other's dirs.
@Tag("unit")
@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock(Resources.SYSTEM_PROPERTIES)
public class IcebergSchemaCacheInstallBundledTest {

  private static final String CACHE_DIR_PROPERTY = "iceberg.metadata.cache.directory";

  private String previousCacheDir;
  private File cacheDir;

  @BeforeEach void pinCacheDirectory(@TempDir Path tmpDir) {
    IcebergSchemaCache.invalidate();
    previousCacheDir = System.getProperty(CACHE_DIR_PROPERTY);
    cacheDir = tmpDir.toFile();
    System.setProperty(CACHE_DIR_PROPERTY, cacheDir.getAbsolutePath());
  }

  @AfterEach void restoreCacheDirectory() {
    IcebergSchemaCache.invalidate();
    if (previousCacheDir == null) {
      System.clearProperty(CACHE_DIR_PROPERTY);
    } else {
      System.setProperty(CACHE_DIR_PROPERTY, previousCacheDir);
    }
  }

  private File cacheFile() {
    return new File(cacheDir, IcebergSchemaCache.FILE_NAME);
  }

  private static final String TABLE = "s3://warehouse/econ/world_indicators";

  private String previousRebuild;

  private static byte[] cacheDocument(String marker) {
    return ("{\"tables\":{\"" + TABLE + "\":{\"path\":\"" + TABLE
        + "\",\"schemaJson\":\"" + marker + "\"}}}").getBytes(StandardCharsets.UTF_8);
  }

  private static boolean install(byte[] bundled) {
    return IcebergSchemaCache.installBundled(new ByteArrayInputStream(bundled));
  }

  @BeforeEach void clearRebuildProperty() {
    previousRebuild = System.clearProperty(IcebergSchemaCache.REBUILD_PROPERTY);
  }

  @AfterEach void restoreRebuildProperty() {
    if (previousRebuild != null) {
      System.setProperty(IcebergSchemaCache.REBUILD_PROPERTY, previousRebuild);
    } else {
      System.clearProperty(IcebergSchemaCache.REBUILD_PROPERTY);
    }
  }

  @Test void installsIntoAnEmptyCacheDirectory() throws Exception {
    byte[] bundled = cacheDocument("first");

    assertTrue(install(bundled));
    assertArrayEquals(bundled, Files.readAllBytes(cacheFile().toPath()));
    assertEquals("first", IcebergSchemaCache.lookup(TABLE).schemaJson);
  }

  @Test void replacesWhateverTheCacheDirectoryHolds() throws Exception {
    Files.write(cacheFile().toPath(), cacheDocument("stale-download"));

    assertTrue(install(cacheDocument("shipped")));
    assertEquals("shipped", IcebergSchemaCache.lookup(TABLE).schemaJson,
        "a file left by an earlier process must not override the cache the JAR ships");
  }

  @Test void servesNothingUntilABundledCacheIsInstalled() throws Exception {
    Files.write(cacheFile().toPath(), cacheDocument("left-behind"));

    assertNull(IcebergSchemaCache.lookup(TABLE));
  }

  @Test void aSeedRebuildIgnoresTheBundledCache() {
    System.setProperty(IcebergSchemaCache.REBUILD_PROPERTY, "true");

    assertFalse(install(cacheDocument("shipped")));
    assertFalse(cacheFile().exists());
    assertNull(IcebergSchemaCache.lookup(TABLE));
  }
}
