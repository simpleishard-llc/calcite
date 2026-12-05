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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A reader of the cool-down marker sees a whole timestamp while the marker is rewritten. */
@Tag("unit")
// The methods write and delete the same marker file
@Execution(ExecutionMode.SAME_THREAD)
class CrossProcessRateLimiterMarkerWriteTest {
  private static final String KEY = "marker-write-test";

  @AfterEach void tearDown() throws IOException {
    Files.deleteIfExists(CrossProcessRateLimiter.blockFile(KEY));
  }

  @Test void readerNeverSeesAPartialMarker() throws Exception {
    long first = CrossProcessRateLimiter.block(KEY, 60_000L);
    final AtomicBoolean done = new AtomicBoolean();
    final AtomicReference<Throwable> failure = new AtomicReference<Throwable>();
    Thread reader = new Thread(() -> {
      try {
        while (!done.get()) {
          long seen = CrossProcessRateLimiter.blockedUntil(KEY);
          assertTrue(seen >= first, "reader saw " + seen + ", first write was " + first);
        }
      } catch (Throwable t) {
        failure.set(t);
      }
    });
    reader.start();
    try {
      for (int i = 0; i < 5000 && failure.get() == null; i++) {
        CrossProcessRateLimiter.block(KEY, 60_000L);
      }
    } finally {
      done.set(true);
      reader.join();
    }
    assertNull(failure.get());
  }

  /** A rewrite can hide the marker from a reader, which then waits for the writer's lock. */
  @Test void markerMissingDuringARewriteIsNotReadAsAbsent() throws Exception {
    final long first = CrossProcessRateLimiter.block(KEY, 60_000L);
    final Path marker = CrossProcessRateLimiter.blockFile(KEY);
    final Path aside = marker.resolveSibling(marker.getFileName() + ".aside");
    final AtomicLong seen = new AtomicLong(-1L);
    final Thread reader = new Thread(() -> seen.set(CrossProcessRateLimiter.blockedUntil(KEY)));
    CrossProcessRateLimiter.withKeyLock(KEY, () -> {
      Files.move(marker, aside);
      reader.start();
      while (reader.getState() != Thread.State.BLOCKED
          && reader.getState() != Thread.State.TERMINATED) {
        Thread.yield();
      }
      Files.move(aside, marker);
      return null;
    });
    reader.join();
    assertEquals(first, seen.get());
  }

  @Test void unrecordedCooldownReadsAsZero() throws IOException {
    Files.deleteIfExists(CrossProcessRateLimiter.blockFile(KEY));
    assertEquals(0L, CrossProcessRateLimiter.blockedUntil(KEY));
  }

  @Test void noTemporaryFileRemains() throws IOException {
    CrossProcessRateLimiter.block(KEY, 60_000L);
    Path marker = CrossProcessRateLimiter.blockFile(KEY);
    try (DirectoryStream<Path> left = Files.newDirectoryStream(marker.getParent(),
        marker.getFileName() + ".*")) {
      assertFalse(left.iterator().hasNext());
    }
  }
}
