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
package org.apache.calcite.adapter.govdata.fedregister;

import org.apache.calcite.adapter.govdata.GovDataException;

import java.util.Map;

/**
 * Spaces Regulations.gov requests across both Regulations.gov providers in this JVM. The key
 * allows 1,000 requests an hour; the ETL rate limiter's smallest setting is one request a second
 * (3,600 an hour), so the providers space their own requests by the YAML parameter
 * {@code min_request_interval_ms} (3,700 ms keeps under the hourly limit).
 */
final class RegulationsGovThrottle {

  private static final Object LOCK = new Object();
  private static long nextAllowedNanos;

  private RegulationsGovThrottle() {
  }

  /** The required {@code min_request_interval_ms} parameter, in milliseconds. */
  static long intervalMs(Map<String, String> parameters, String provider) {
    String v = parameters == null ? null : parameters.get("min_request_interval_ms");
    if (v == null) {
      throw new GovDataException(provider + ": source.parameters.min_request_interval_ms is "
          + "required");
    }
    return Long.parseLong(v.trim());
  }

  /** Blocks until {@code intervalMs} has passed since the previous request. */
  static void await(long intervalMs) {
    long waitNanos;
    synchronized (LOCK) {
      long now = System.nanoTime();
      long start = Math.max(now, nextAllowedNanos);
      nextAllowedNanos = start + intervalMs * 1_000_000L;
      waitNanos = start - now;
    }
    if (waitNanos > 0) {
      try {
        Thread.sleep(waitNanos / 1_000_000L, (int) (waitNanos % 1_000_000L));
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new GovDataException("Interrupted while waiting to call Regulations.gov", e);
      }
    }
  }
}
