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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Applies a {@link PartitionChangeDetector} to the years of one pipeline run: an unchanged
 * year leaves the pending set whole, any other year enters it whole.
 */
final class PartitionChangeGate {

  private static final Logger LOGGER = LoggerFactory.getLogger(PartitionChangeGate.class);

  private static final String LOADED_AT = "loadedAt";

  /** Reads the committed rows of one year of the target table. */
  interface StoredRows {
    List<Map<String, Object>> read(int year, List<String> columns) throws IOException;
  }

  private final String pipelineName;
  private final EtlPipelineConfig config;
  private final ChangeDetectionConfig detection;
  private final PartitionChangeDetector detector;
  private final IncrementalTracker tracker;
  private final StoredRows storedRows;

  private final Set<Integer> reloadYears = new HashSet<Integer>();
  /** Tracker entries for the reloaded years, written by {@link #commitReloads()}. */
  private final Map<String, String> deferred = new LinkedHashMap<String, String>();

  PartitionChangeGate(String pipelineName, EtlPipelineConfig config,
      PartitionChangeDetector detector, IncrementalTracker tracker, StoredRows storedRows) {
    this.pipelineName = pipelineName;
    this.config = config;
    this.detection = config.getChangeDetection();
    this.detector = detector;
    this.tracker = tracker;
    this.storedRows = storedRows;
  }

  /**
   * Settles each open year in {@code pending}.
   *
   * @param combinations every combination of the run
   * @param openIndices the combinations whose years are to be settled
   * @param notLoaded the indices the tracker does not record as loaded
   * @param forced true when the run reprocesses everything
   * @param pending the indices to process, updated in place
   */
  void apply(List<Map<String, String>> combinations, List<Integer> openIndices,
      Set<Integer> notLoaded, boolean forced, Set<Integer> pending) throws IOException {
    Set<Integer> openYears = new HashSet<Integer>();
    for (int index : openIndices) {
      Integer year = ClosedYears.yearOf(combinations.get(index));
      if (year != null) {
        openYears.add(year);
      }
    }
    Map<Integer, List<Integer>> byYear = new TreeMap<Integer, List<Integer>>();
    for (int i = 0; i < combinations.size(); i++) {
      Integer year = ClosedYears.yearOf(combinations.get(i));
      if (year != null && openYears.contains(year)) {
        List<Integer> indices = byYear.get(year);
        if (indices == null) {
          indices = new ArrayList<Integer>();
          byYear.put(year, indices);
        }
        indices.add(i);
      }
    }
    for (Map.Entry<Integer, List<Integer>> entry : byYear.entrySet()) {
      applyYear(entry.getKey(), entry.getValue(), combinations, notLoaded, forced, pending);
    }
  }

  private void applyYear(final int year, List<Integer> indices,
      List<Map<String, String>> combinations, Set<Integer> notLoaded, boolean forced,
      Set<Integer> pending) throws IOException {
    final List<Map<String, String>> units = new ArrayList<Map<String, String>>();
    boolean loaded = !forced;
    for (int index : indices) {
      units.add(combinations.get(index));
      loaded &= !notLoaded.contains(index);
    }
    final String prefix = pipelineName + "::change::year=" + year + "::";
    boolean due = false;
    Integer maxDays = detection.getFullReloadDays();
    if (loaded && maxDays != null) {
      String loadedAt = tracker.getFreshnessToken(prefix + LOADED_AT);
      due = loadedAt == null || ChronoUnit.DAYS.between(
          LocalDate.parse(loadedAt), PipelineClock.today()) >= maxDays;
    }
    final boolean reloading = !loaded || due;
    PartitionChangeDetector.Result result = detector.check(new PartitionChangeDetector.Request() {
      @Override public EtlPipelineConfig config() {
        return config;
      }

      @Override public int year() {
        return year;
      }

      @Override public List<Map<String, String>> units() {
        return units;
      }

      @Override public boolean reloading() {
        return reloading;
      }

      @Override public String token(String name) {
        return tracker.getFreshnessToken(prefix + name);
      }

      @Override public List<Map<String, Object>> storedRows(List<String> columns)
          throws IOException {
        return storedRows.read(year, columns);
      }
    });

    if (result.isUnpublished()) {
      if (loaded) {
        throw new IOException("Pipeline '" + pipelineName + "': the source says it has not "
            + "published year " + year + ", which the table holds: " + result.getReason());
      }
      pending.removeAll(indices);
      LOGGER.info("Pipeline '{}': year {} not published — leaving out {} unit(s): {}",
          pipelineName, year, indices.size(), result.getReason());
      return;
    }
    if (!reloading && result.isUnchanged()) {
      pending.removeAll(indices);
      for (Map.Entry<String, String> token : result.getTokens().entrySet()) {
        tracker.putFreshnessToken(prefix + token.getKey(), token.getValue());
      }
      LOGGER.info("Pipeline '{}': year {} UNCHANGED at source — skipping {} unit(s): {}",
          pipelineName, year, indices.size(), result.getReason());
      return;
    }
    pending.addAll(indices);
    reloadYears.add(year);
    for (Map.Entry<String, String> token : result.getTokens().entrySet()) {
      deferred.put(prefix + token.getKey(), token.getValue());
    }
    deferred.put(prefix + LOADED_AT, PipelineClock.today().toString());
    String why = !loaded ? "year not fully loaded or run is forced"
        : due ? "last full load is " + maxDays + " or more days old" : result.getReason();
    LOGGER.info("Pipeline '{}': year {} — reloading all {} unit(s): {}",
        pipelineName, year, indices.size(), why);
  }

  /** Whether {@code year} is being reloaded, so its units must read the source. */
  boolean isReloading(Integer year) {
    return year != null && reloadYears.contains(year);
  }

  /** Records the reloaded years. Call only after their rows are committed. */
  void commitReloads() {
    for (Map.Entry<String, String> token : deferred.entrySet()) {
      tracker.putFreshnessToken(token.getKey(), token.getValue());
    }
    deferred.clear();
  }
}
