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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The 503 circuit breaker pauses callers while open, releases probes on a doubling cool-down,
 * skips callers once the origin is treated as down, and closes on a success.
 */
@Tag("unit")
class OriginCircuitBreakerTest {

  /** A clock whose waits complete at once by advancing the time. */
  private static final class FakeClock implements OriginCircuitBreaker.Clock {
    private long now = 1_000L;
    private final List<Long> waits = new ArrayList<Long>();

    @Override public long now() {
      return now;
    }

    @Override public void await(Object monitor, long ms) {
      waits.add(ms);
      now += ms;
    }
  }

  private final FakeClock clock = new FakeClock();
  private final OriginCircuitBreaker breaker =
      new OriginCircuitBreaker("https://origin/api", clock);

  private void fail(int times) {
    for (int i = 0; i < times; i++) {
      breaker.on503(-1L);
    }
  }

  @Test void staysClosedBelowTheThreshold() throws IOException {
    fail(OriginCircuitBreaker.THRESHOLD - 1);
    assertFalse(breaker.isOpen());
    breaker.awaitPermit();
    assertTrue(clock.waits.isEmpty());
  }

  @Test void anOpenCircuitMakesTheCallerWaitForAProbeInsteadOfSkipping() throws IOException {
    fail(OriginCircuitBreaker.THRESHOLD);
    breaker.awaitPermit();
    assertEquals(1, clock.waits.size());
    assertEquals(30_000L, clock.waits.get(0).longValue());
  }

  @Test void aSuccessfulProbeClosesTheCircuit() throws IOException {
    fail(OriginCircuitBreaker.THRESHOLD);
    breaker.awaitPermit();
    breaker.onSuccess();
    assertFalse(breaker.isOpen());
    breaker.awaitPermit();
    assertEquals(1, clock.waits.size());
  }

  @Test void failedProbesAreSpacedByADoublingCooldownThenCallersAreSkipped() throws IOException {
    fail(OriginCircuitBreaker.THRESHOLD);
    for (int i = 0; i < OriginCircuitBreaker.MAX_PROBES; i++) {
      breaker.awaitPermit();
      breaker.on503(-1L);
    }
    assertEquals("[30000, 60000, 120000, 240000]", clock.waits.toString());
    assertThrows(CircuitOpenSkipException.class, breaker::awaitPermit);
    assertEquals(OriginCircuitBreaker.MAX_PROBES, clock.waits.size(), "a skip does not wait");
  }

  @Test void aDownOriginIsProbedAgainAfterACooldownAndCanRecover() throws IOException {
    fail(OriginCircuitBreaker.THRESHOLD);
    for (int i = 0; i < OriginCircuitBreaker.MAX_PROBES; i++) {
      breaker.awaitPermit();
      breaker.on503(-1L);
    }
    clock.now += OriginCircuitBreaker.MAX_COOLDOWN_MS;
    breaker.awaitPermit();
    assertThrows(CircuitOpenSkipException.class, breaker::awaitPermit);
    breaker.onSuccess();
    breaker.awaitPermit();
    assertFalse(breaker.isOpen());
  }

  @Test void aLongerRetryAfterDelaysTheNextProbe() throws IOException {
    fail(OriginCircuitBreaker.THRESHOLD - 1);
    breaker.on503(90_000L);
    breaker.awaitPermit();
    assertEquals(90_000L, clock.waits.get(0).longValue());
  }
}
