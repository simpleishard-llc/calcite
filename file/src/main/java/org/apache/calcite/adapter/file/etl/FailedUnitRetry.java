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
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Fetches again, at the end of a run, the units that failed with a transient error, for a table
 * whose commit a failed unit blocks (see {@link PartialPartitionGuard}).
 *
 * <p>Nothing is retried unless every blocking failure can be: one permanent failure refuses the
 * commit whatever the others do. Nor when more units failed than {@link #limit} allows, which
 * means the source is down. A unit whose rows the writer had already accepted is never run again,
 * since that would write them twice.
 *
 * <p>{@link #add} is thread safe; {@link #run} is called once the dispatch threads have finished.
 */
final class FailedUnitRetry {

  private static final Logger LOGGER = LoggerFactory.getLogger(FailedUnitRetry.class);

  /** Share of the dispatched units, in percent, above which the source counts as down. */
  private static final int MAX_FAILED_PERCENT = 5;
  /** Failed units always worth retrying, however few units the run dispatched. */
  private static final int MIN_LIMIT = 3;
  /** Units in a row that fail again before a pass gives up on the source. */
  private static final int PASS_FAILURE_LIMIT = 3;

  /** Materializes one unit, as the dispatch did. */
  interface Attempt {
    long run(EtlPipeline.FetchUnit unit, int batch) throws IOException;
  }

  /** What the retries changed in the run's counts. */
  static final class Result {
    long rows;
    int succeeded;
    /** Units no longer counted as failed. */
    int unfailed;
    /** Units no longer counted as skipped. */
    int unskipped;
    /** Units the source now says to skip. */
    int skipped;
  }

  private static final class Failure {
    private final EtlPipeline.FetchUnit unit;
    private final int batch;
    private final String error;
    private final Exception cause;
    private final boolean countedSkipped;

    Failure(EtlPipeline.FetchUnit unit, int batch, String error, Exception cause,
        boolean countedSkipped) {
      this.unit = unit;
      this.batch = batch;
      this.error = error;
      this.cause = cause;
      this.countedSkipped = countedSkipped;
    }
  }

  private final List<Failure> failures = new ArrayList<Failure>();

  /**
   * Notes a unit that failed.
   *
   * @param unit           the unit
   * @param batch          its batch number in the log
   * @param error          the message recorded for it in the run's errors
   * @param cause          what it failed with
   * @param countedSkipped whether the run counted it as skipped rather than failed
   */
  synchronized void add(EtlPipeline.FetchUnit unit, int batch, String error, Exception cause,
      boolean countedSkipped) {
    failures.add(new Failure(unit, batch, error, cause, countedSkipped));
  }

  /** The most failed units that are retried out of {@code dispatched}. */
  static int limit(int dispatched) {
    return Math.max(MIN_LIMIT, dispatched * MAX_FAILED_PERCENT / 100);
  }

  /**
   * Runs one pass per delay over the units still failing, removing the error of each unit that is
   * resolved from {@code errors}.
   */
  Result run(String table, List<String> errors, int dispatched, long[] delaysMs,
      HttpSourceConfig.RateLimitConfig rateLimit, Attempt attempt) throws IOException {
    Result result = new Result();
    List<String> blocking = PartialPartitionGuard.commitBlockingErrors(errors);
    if (blocking.isEmpty()) {
      return result;
    }
    List<Failure> pending = new ArrayList<Failure>();
    for (Failure failure : failures) {
      if (blocking.contains(failure.error) && !failure.unit.isAccepted()
          && HttpSource.isTransientFailure(failure.cause, rateLimit)) {
        pending.add(failure);
      }
    }
    if (pending.size() < blocking.size()) {
      LOGGER.warn("Pipeline '{}': not retrying failed units — {} of {} failure(s) are not "
          + "transient, so the commit is refused either way",
          table, blocking.size() - pending.size(), blocking.size());
      return result;
    }
    if (pending.size() > limit(dispatched)) {
      LOGGER.warn("Pipeline '{}': not retrying failed units — {} of {} failed, above the limit of "
          + "{}; the source is down", table, pending.size(), dispatched, limit(dispatched));
      return result;
    }
    int failed = pending.size();
    for (int pass = 0; pass < delaysMs.length && !pending.isEmpty(); pass++) {
      LOGGER.info("Pipeline '{}': retry pass {}/{} for {} failed unit(s) in {}s",
          table, pass + 1, delaysMs.length, pending.size(), delaysMs[pass] / 1000);
      pause(delaysMs[pass]);
      int failedInARow = 0;
      for (Iterator<Failure> it = pending.iterator();
          it.hasNext() && failedInARow < PASS_FAILURE_LIMIT;) {
        Failure failure = it.next();
        try {
          result.rows += attempt.run(failure.unit, failure.batch);
          result.succeeded++;
          resolve(failure, errors, result);
          it.remove();
          failedInARow = 0;
        } catch (SkippedBatchException e) {
          if (e instanceof CircuitOpenSkipException) {
            LOGGER.warn("Pipeline '{}': batch {} still failing: {}",
                table, failure.batch, e.getMessage());
            failedInARow++;
          } else {
            result.skipped++;
            resolve(failure, errors, result);
            it.remove();
            failedInARow = 0;
          }
        } catch (IOException | RuntimeException e) {
          LOGGER.warn("Pipeline '{}': batch {} failed again: {}",
              table, failure.batch, SecretRedaction.redact(e.getMessage()), e);
          if (failure.unit.isAccepted() || !HttpSource.isTransientFailure(e, rateLimit)) {
            return report(table, failed, result);
          }
          failedInARow++;
        }
      }
    }
    return report(table, failed, result);
  }

  private static Result report(String table, int failed, Result result) {
    LOGGER.info("Pipeline '{}': retries recovered {} of {} failed unit(s)",
        table, result.succeeded + result.skipped, failed);
    return result;
  }

  private static void resolve(Failure failure, List<String> errors, Result result) {
    errors.remove(failure.error);
    if (failure.countedSkipped) {
      result.unskipped++;
    } else {
      result.unfailed++;
    }
  }

  private static void pause(long millis) throws IOException {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("Interrupted while waiting to retry failed units", e);
    }
  }
}
