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
package org.apache.calcite.adapter.file;

import org.junit.platform.engine.ConfigurationParameters;
import org.junit.platform.engine.support.hierarchical.ParallelExecutionConfiguration;
import org.junit.platform.engine.support.hierarchical.ParallelExecutionConfigurationStrategy;

/**
 * A fixed parallelism whose fork-join pool may hold as many threads as there are tests waiting
 * on a resource lock.
 *
 * <p>Each worker that blocks on a {@code @ResourceLock} or {@code @Isolated} lock makes the pool
 * start a replacement, which takes the next queued test class and can block in turn. The built-in
 * {@code fixed} strategy caps the pool at {@code parallelism + 256} and fails the run with
 * {@code RejectedExecutionException} beyond that.
 */
public class LockTolerantParallelStrategy implements ParallelExecutionConfigurationStrategy {
  static final String PARALLELISM = "custom.parallelism";

  /** The largest pool size {@link java.util.concurrent.ForkJoinPool} accepts. */
  private static final int MAX_POOL_SIZE = 0x7fff;

  private static final int KEEP_ALIVE_SECONDS = 30;

  @Override public ParallelExecutionConfiguration createConfiguration(
      ConfigurationParameters parameters) {
    final int parallelism = parameters.get(PARALLELISM, Integer::valueOf)
        .orElseThrow(() ->
            new IllegalStateException("Configuration parameter " + PARALLELISM + " must be set"));
    return new ParallelExecutionConfiguration() {
      @Override public int getParallelism() {
        return parallelism;
      }

      @Override public int getMinimumRunnable() {
        return parallelism;
      }

      @Override public int getMaxPoolSize() {
        return MAX_POOL_SIZE;
      }

      @Override public int getCorePoolSize() {
        return parallelism;
      }

      @Override public int getKeepAliveSeconds() {
        return KEEP_ALIVE_SECONDS;
      }
    };
  }
}
