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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.URI;

/**
 * Circuit breaker over consecutive HTTP 503 responses from one base URI.
 *
 * <p>The circuit opens after {@link #THRESHOLD} consecutive 503s. While it is open, callers wait
 * for the next probe slot; one request is released per slot, with the slots spaced by a doubling
 * cool-down. Any success closes the circuit. After {@link #MAX_PROBES} probes without a success
 * the origin is treated as down: callers are skipped without waiting, except that one request is
 * still released each time a cool-down elapses, so a recovered origin closes the circuit.
 */
class OriginCircuitBreaker {

  private static final Logger LOGGER = LoggerFactory.getLogger(OriginCircuitBreaker.class);

  static final int THRESHOLD = 5;
  static final int MAX_PROBES = 4;
  static final long BASE_COOLDOWN_MS = 30_000L;
  static final long MAX_COOLDOWN_MS = 240_000L;

  /** Time source and blocking wait; replaced in tests. */
  interface Clock {
    long now();

    /** Waits up to {@code ms} on {@code monitor}, which the caller holds. */
    void await(Object monitor, long ms) throws InterruptedException;
  }

  private static final Clock SYSTEM_CLOCK = new Clock() {
    @Override public long now() {
      return System.nanoTime() / 1_000_000L;
    }

    // The caller re-checks its condition in a loop around this wait.
    @SuppressWarnings("WaitNotInLoop")
    @Override public void await(Object monitor, long ms) throws InterruptedException {
      monitor.wait(ms);
    }
  };

  private final String uri;
  private final Clock clock;
  private int consecutive503s;
  private int probes;
  private long nextProbeAt;

  OriginCircuitBreaker(String uri) {
    this(uri, SYSTEM_CLOCK);
  }

  OriginCircuitBreaker(String uri, Clock clock) {
    this.uri = uri;
    this.clock = clock;
  }

  private static String originOf(String url) {
    URI parsed = URI.create(url);
    return parsed.getScheme() + "://" + parsed.getAuthority();
  }

  synchronized boolean isOpen() {
    return consecutive503s >= THRESHOLD;
  }

  /**
   * Returns when the caller may send a request: at once while the circuit is closed, otherwise
   * when it takes a probe slot or another request's success closes the circuit.
   *
   * @throws CircuitOpenSkipException if the origin is treated as down and no probe is due
   * @throws InterruptedIOException if interrupted while waiting for a probe slot
   */
  synchronized void awaitPermit() throws IOException {
    while (isOpen()) {
      long now = clock.now();
      long waitMs = nextProbeAt - now;
      if (waitMs <= 0L) {
        probes++;
        nextProbeAt = now + cooldownMs(probes);
        LOGGER.info("Circuit probe {} for {}", probes, uri);
        return;
      }
      if (probes >= MAX_PROBES) {
        throw new CircuitOpenSkipException("Circuit open — origin still returning 503 after "
            + probes + " probes, fast-skipping: " + uri, originOf(uri));
      }
      try {
        clock.await(this, waitMs);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new InterruptedIOException("Interrupted while waiting on open circuit: " + uri);
      }
    }
  }

  synchronized void onSuccess() {
    if (isOpen()) {
      LOGGER.info("Circuit closed for {}", uri);
    }
    consecutive503s = 0;
    probes = 0;
    notifyAll();
  }

  /**
   * Records a 503 response.
   *
   * @param retryAfterMs the response's Retry-After in milliseconds, or -1 when it sent none
   */
  synchronized void on503(long retryAfterMs) {
    consecutive503s++;
    long now = clock.now();
    if (consecutive503s == THRESHOLD) {
      probes = 0;
      nextProbeAt = now + cooldownMs(0);
      LOGGER.warn("Circuit OPEN: {} consecutive 503s for {} — pausing calls, next probe in {}ms",
          consecutive503s, uri, cooldownMs(0));
    }
    if (isOpen() && retryAfterMs > 0L) {
      nextProbeAt = Math.max(nextProbeAt, now + retryAfterMs);
    }
  }

  /** The cool-down following probe number {@code probe} (0 is the wait after opening). */
  static long cooldownMs(int probe) {
    long ms = BASE_COOLDOWN_MS;
    for (int i = 0; i < probe && ms < MAX_COOLDOWN_MS; i++) {
      ms *= 2;
    }
    return Math.min(ms, MAX_COOLDOWN_MS);
  }
}
