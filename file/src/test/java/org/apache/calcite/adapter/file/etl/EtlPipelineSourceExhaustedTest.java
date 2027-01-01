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

import org.apache.calcite.adapter.file.partition.IncrementalTracker;
import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A source that refuses every further call ({@link SourceExhaustedException}, e.g. a spent daily
 * quota) stops the table at the first refusal on every batch path, instead of failing each
 * remaining batch. Generic batch failures stop the table at the consecutive-failure limit on the
 * sequential, parallel and partitioned parallel paths; a success in between restarts the count.
 */
@Tag("unit")
class EtlPipelineSourceExhaustedTest {

  private static final int BATCHES = 60;
  private static final int OK_CALLS = 5;

  @TempDir
  File tempDir;

  /** Tracker with every combo unprocessed; everything else is inert. */
  static final class InertTracker implements IncrementalTracker {
    @Override public boolean isProcessed(String an, String st, Map<String, String> kv) {
      return false;
    }

    @Override public boolean isProcessedWithTtl(String an, String st,
        Map<String, String> kv, long ttl) {
      return false;
    }

    @Override public void markProcessed(String an, String st,
        Map<String, String> kv, String tp) { }

    @Override public Set<Map<String, String>> getProcessedKeyValues(String an) {
      return Collections.emptySet();
    }

    @Override public void invalidate(String an, Map<String, String> kv) { }

    @Override public void invalidateAll(String an) { }

    @Override public Set<Integer> filterUnprocessed(String an, String st,
        List<Map<String, String>> combos) {
      Set<Integer> all = new HashSet<Integer>();
      for (int i = 0; i < combos.size(); i++) {
        all.add(i);
      }
      return all;
    }

    @Override public boolean isTableComplete(String p, String sig) { return false; }

    @Override public void markTableComplete(String p, String sig) { }

    @Override public void invalidateTableCompletion(String p) { }

    @Override public void clearAllCompletions() { }
  }

  private EtlPipelineConfig config(int parallel) {
    return config(parallel, false);
  }

  /** Four values per year, so each partition holds fewer batches than the failure limit. */
  public static final class FourItemResolver implements DimensionResolver {
    @Override public List<String> resolve(String dimensionName, DimensionConfig config,
        Map<String, String> context, StorageProvider storageProvider) {
      return Arrays.asList("a", "b", "c", "d");
    }
  }

  private EtlPipelineConfig config(int parallel, boolean partitioned) {
    File warehouseDir = new File(tempDir, "warehouse" + parallel);
    warehouseDir.mkdirs();
    Map<String, DimensionConfig> dims = new LinkedHashMap<String, DimensionConfig>();
    dims.put("year", DimensionConfig.builder()
        .name("year")
        .type(DimensionType.YEAR_RANGE)
        .start(2000)
        .end(2000 + BATCHES - 1)
        .build());
    if (partitioned) {
      dims.put("item", DimensionConfig.builder()
          .name("item")
          .type(DimensionType.CUSTOM)
          .build());
    }
    List<ColumnConfig> columns = Arrays.asList(
        ColumnConfig.builder().name("id").type("INTEGER").build(),
        ColumnConfig.builder().name("year").type("INTEGER").build());
    return EtlPipelineConfig.builder()
        .name("source_exhausted_test")
        .source(HttpSourceConfig.builder()
            .url("https://example.invalid/api").parallel(parallel).build())
        .dimensions(dims)
        .hooks(partitioned
            ? HooksConfig.builder()
                .dimensionResolverClass(FourItemResolver.class.getName()).build()
            : null)
        .materialize(MaterializeConfig.builder()
            .enabled(true)
            .format(MaterializeConfig.Format.ICEBERG)
            .name("source_exhausted_test")
            .targetTableId("source_exhausted_test")
            .output(MaterializeOutputConfig.builder().build())
            .columns(columns)
            .iceberg(MaterializeConfig.IcebergConfig.builder()
                .catalogType(MaterializeConfig.IcebergConfig.CatalogType.HADOOP)
                .warehousePath(warehouseDir.getAbsolutePath())
                .namespace("default")
                .overwritePartitions(true)
                .build())
            .build())
        .build();
  }

  /** Returns a row for the first {@code okCalls} fetches, then throws {@code failure} each call. */
  private static DataProvider failingAfter(final int okCalls, final AtomicInteger calls,
      final IOException failure) {
    return new DataProvider() {
      @Override public Iterator<Map<String, Object>> fetch(
          EtlPipelineConfig config, Map<String, String> variables) throws IOException {
        if (calls.incrementAndGet() > okCalls) {
          throw failure;
        }
        Map<String, Object> row = new HashMap<String, Object>();
        row.put("id", 1);
        row.put("year", Integer.parseInt(variables.get("year")));
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        rows.add(row);
        return rows.iterator();
      }
    };
  }

  private EtlResult run(int parallel, DataProvider provider) throws IOException {
    return run(config(parallel), parallel, provider);
  }

  private EtlResult run(EtlPipelineConfig config, int parallel, DataProvider provider)
      throws IOException {
    File warehouseDir = new File(tempDir, "warehouse" + parallel);
    StorageProvider sp = new LocalFileStorageProvider();
    return new EtlPipeline(config, sp, warehouseDir.getAbsolutePath(), null,
        new InertTracker(), provider, null).execute();
  }

  private static void assertAbortedAsUnreachable(EtlResult result, AtomicInteger calls,
      int threads) {
    assertTrue(result.isFailed(), "the table must fail, not report a clean run");
    String message = result.getFailureMessage();
    assertNotNull(message);
    assertTrue(message.contains("Aborting after 10 consecutive failures"), message);
    assertTrue(message.contains("batches not attempted"), message);
    assertTrue(calls.get() <= 10 + threads - 1,
        "no batch may be issued after the limit beyond those already in flight; calls="
            + calls.get() + " of " + BATCHES);
  }

  private static void assertStoppedOnFirstRefusal(EtlResult result, AtomicInteger calls,
      int maxExtraInFlight) {
    assertTrue(result.isFailed(), "the table must fail, not report a clean run");
    String message = result.getFailureMessage();
    assertNotNull(message);
    assertTrue(message.contains("quota spent, resets 2026-11-03T00:00Z"),
        "the failure must carry the source's reset time: " + message);
    assertTrue(message.contains("batches not attempted"),
        "the failure must report the batches not attempted: " + message);
    assertTrue(calls.get() <= OK_CALLS + 1 + maxExtraInFlight,
        "no batch may be issued after the first refusal beyond those already in flight; calls="
            + calls.get() + " of " + BATCHES);
  }

  @Test void sequentialPathStopsOnFirstRefusal() throws IOException {
    AtomicInteger calls = new AtomicInteger();
    EtlResult result = run(1, failingAfter(OK_CALLS, calls,
        new SourceExhaustedException("quota spent, resets 2026-11-03T00:00Z", null)));
    assertEquals(OK_CALLS + 1, calls.get(), "sequential path stops at exactly the first refusal");
    assertStoppedOnFirstRefusal(result, calls, 0);
  }

  @Test void parallelPathStopsOnFirstRefusal() throws IOException {
    AtomicInteger calls = new AtomicInteger();
    EtlResult result = run(4, failingAfter(OK_CALLS, calls,
        new SourceExhaustedException("quota spent, resets 2026-11-03T00:00Z", null)));
    // At most (threads - 1) other batches can already be past the exhausted check.
    assertStoppedOnFirstRefusal(result, calls, 3);
  }

  @Test void sequentialGenericFailuresStillAbortAfterConsecutiveLimit() throws IOException {
    AtomicInteger calls = new AtomicInteger();
    EtlResult result = run(1, failingAfter(OK_CALLS, calls, new IOException("HTTP 500 upstream")));
    assertTrue(result.isFailed());
    assertTrue(result.getFailureMessage().contains("Aborting after 10 consecutive failures"),
        result.getFailureMessage());
    assertEquals(OK_CALLS + 10, calls.get());
  }

  @Test void parallelGenericFailuresAbortAfterConsecutiveLimit() throws IOException {
    AtomicInteger calls = new AtomicInteger();
    EtlResult result = run(4, failingAfter(0, calls,
        new SocketTimeoutException("Timed out waiting for response headers")));
    assertAbortedAsUnreachable(result, calls, 4);
  }

  @Test void partitionedParallelGenericFailuresAbortAcrossPartitions() throws IOException {
    AtomicInteger calls = new AtomicInteger();
    EtlResult result = run(config(4, true), 4, failingAfter(0, calls,
        new SocketTimeoutException("Timed out waiting for response headers")));
    assertAbortedAsUnreachable(result, calls, 4);
  }

  @Test void parallelSuccessesRestartTheConsecutiveCount() throws IOException {
    final AtomicInteger calls = new AtomicInteger();
    // Every fifth fetch answers: 80% of batches fail but no run of failures reaches the limit,
    // even with the other threads' results interleaved.
    DataProvider intermittent = new DataProvider() {
      @Override public synchronized Iterator<Map<String, Object>> fetch(
          EtlPipelineConfig config, Map<String, String> variables) throws IOException {
        if (calls.incrementAndGet() % 5 != 0) {
          throw new SocketTimeoutException("Timed out waiting for response headers");
        }
        Map<String, Object> row = new HashMap<String, Object>();
        row.put("id", 1);
        row.put("year", Integer.parseInt(variables.get("year")));
        return Collections.singletonList(row).iterator();
      }
    };
    EtlResult result = run(2, intermittent);
    String message = String.valueOf(result.getFailureMessage());
    assertFalse(message.contains("consecutive failures"), message);
    // The year range stops at the current year, so there are at least the years 2000-2026.
    assertTrue(calls.get() >= 27, "every batch is attempted; calls=" + calls.get());
  }

  @Test void parallelNotFoundAnswersDoNotAbort() throws IOException {
    AtomicInteger calls = new AtomicInteger();
    EtlResult result = run(4, failingAfter(0, calls, new IOException("HTTP 404: no such unit")));
    assertFalse(String.valueOf(result.getFailureMessage()).contains("consecutive failures"),
        result.getFailureMessage());
    assertTrue(calls.get() >= 27, "every batch is attempted; calls=" + calls.get());
  }

  /** A server that is down: every fetch gives up on the open circuit after {@code okCalls}. */
  private static DataProvider circuitOpenAfter(final int okCalls, final AtomicInteger calls,
      final boolean alternateHosts) {
    return new DataProvider() {
      @Override public Iterator<Map<String, Object>> fetch(
          EtlPipelineConfig config, Map<String, String> variables) throws IOException {
        int call = calls.incrementAndGet();
        if (call > okCalls) {
          String origin = alternateHosts && call % 2 == 0 ? "https://b" : "https://a";
          throw new CircuitOpenSkipException("Circuit open: " + origin, origin);
        }
        Map<String, Object> row = new HashMap<String, Object>();
        row.put("id", 1);
        row.put("year", Integer.parseInt(variables.get("year")));
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        rows.add(row);
        return rows.iterator();
      }
    };
  }

  private static void assertAbortedOnHostOutage(EtlResult result, AtomicInteger calls,
      int maxCalls) {
    assertTrue(result.isFailed(), "the table must fail and commit nothing");
    String message = result.getFailureMessage();
    assertNotNull(message);
    assertTrue(message.contains("open circuit on https://a"), message);
    assertTrue(message.contains("batches not attempted"), message);
    assertTrue(calls.get() <= maxCalls, "calls=" + calls.get() + " of " + BATCHES);
  }

  @Test void hostOutageStopsTheSequentialPath() throws IOException {
    AtomicInteger calls = new AtomicInteger();
    EtlResult result = run(1, circuitOpenAfter(OK_CALLS, calls, false));
    assertAbortedOnHostOutage(result, calls, OK_CALLS + HostOutageLimit.LIMIT);
  }

  @Test void hostOutageStopsTheParallelPath() throws IOException {
    AtomicInteger calls = new AtomicInteger();
    EtlResult result = run(4, circuitOpenAfter(0, calls, false));
    assertAbortedOnHostOutage(result, calls, HostOutageLimit.LIMIT + 3);
  }

  @Test void hostOutageStopsThePartitionedSequentialPath() throws IOException {
    AtomicInteger calls = new AtomicInteger();
    EtlResult result = run(config(1, true), 1, circuitOpenAfter(0, calls, false));
    assertAbortedOnHostOutage(result, calls, HostOutageLimit.LIMIT);
  }

  @Test void hostOutageStopsThePartitionedParallelPath() throws IOException {
    AtomicInteger calls = new AtomicInteger();
    EtlResult result = run(config(4, true), 4, circuitOpenAfter(0, calls, false));
    assertAbortedOnHostOutage(result, calls, HostOutageLimit.LIMIT + 3);
  }

  @Test void skipsOnDifferentHostsDoNotStopTheTable() throws IOException {
    AtomicInteger calls = new AtomicInteger();
    EtlResult result = run(1, circuitOpenAfter(0, calls, true));
    String message = result.getFailureMessage();
    assertFalse(message != null && message.contains("open circuit on"), message);
    assertTrue(calls.get() > 2 * HostOutageLimit.LIMIT, "no one host reached the limit; calls="
        + calls.get());
  }
}
