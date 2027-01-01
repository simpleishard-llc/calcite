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

import java.io.IOException;

/**
 * Counts the consecutive batches of one table that gave up on the same server's open circuit.
 * Each request path has its own {@link OriginCircuitBreaker}, so without this count every file of
 * a table on a server that is down waits out its own probes. An answered batch restarts the count,
 * as does a skip on a different server. Thread safe.
 */
final class HostOutageLimit {

  /** Consecutive circuit-open skips on one server after which the table stops asking it. */
  static final int LIMIT = 3;

  private String origin;
  private int skips;

  /** Records a circuit-open skip; returns whether the limit is reached. */
  synchronized boolean record(CircuitOpenSkipException skip) {
    if (!skip.getOrigin().equals(origin)) {
      origin = skip.getOrigin();
      skips = 0;
    }
    return ++skips >= LIMIT;
  }

  /** The server answered, or a batch did: the count starts over. */
  synchronized void reset() {
    origin = null;
    skips = 0;
  }

  static IOException failure(CircuitOpenSkipException lastSkip, int notAttempted) {
    return new IOException("Aborting after " + LIMIT + " consecutive batches with an open circuit"
        + " on " + lastSkip.getOrigin() + "; " + notAttempted + " batches not attempted", lastSkip);
  }
}
