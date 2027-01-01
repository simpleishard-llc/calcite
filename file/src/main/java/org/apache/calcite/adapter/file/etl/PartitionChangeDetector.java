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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Decides whether a year a table has already loaded still matches its source, for sources with no
 * signal {@code freshness:} can read. Declared per table:
 *
 * <pre>{@code
 * changeDetection:
 *   detector: com.example.MyDetector
 *   fullReloadDays: 30    # optional: reload once this old, whatever the detector says
 * }</pre>
 *
 * <p>The pipeline asks once per open year and skips or reloads every unit of that year together,
 * so the fetch dimensions need not be in the partition key. Implementations need a public no-arg
 * constructor.
 */
public interface PartitionChangeDetector {

  /** One year of one table. */
  interface Request {
    EtlPipelineConfig config();

    int year();

    /** The fetch variables of every unit of this year. */
    List<Map<String, String>> units();

    /**
     * True when the year is being reloaded whatever the source says. The detector then returns the
     * tokens describing the source as it is about to be read and need not compare anything.
     */
    boolean reloading();

    /** A value this detector recorded for this year on an earlier run, or null. */
    String token(String name);

    /** The rows the table holds for this year, restricted to {@code columns}. */
    List<Map<String, Object>> storedRows(List<String> columns) throws IOException;
  }

  /** The verdict and the values to record for the next run. */
  final class Result {
    private final boolean unchanged;
    private final boolean unpublished;
    private final String reason;
    private final Map<String, String> tokens;

    private Result(boolean unchanged, boolean unpublished, String reason,
        Map<String, String> tokens) {
      this.unchanged = unchanged;
      this.unpublished = unpublished;
      this.reason = reason;
      this.tokens = Collections.unmodifiableMap(new LinkedHashMap<String, String>(tokens));
    }

    /** The year matches the source; {@code tokens} are recorded at once. */
    public static Result unchanged(String reason, Map<String, String> tokens) {
      return new Result(true, false, reason, tokens);
    }

    /** The year has to be reloaded; {@code tokens} are recorded once the reload commits. */
    public static Result changed(String reason, Map<String, String> tokens) {
      return new Result(false, false, reason, tokens);
    }

    /**
     * The source says it has not published the year. Its units are left out of the run without
     * failing it; for a year the table already holds this is an error.
     */
    public static Result unpublished(String reason) {
      return new Result(false, true, reason, Collections.<String, String>emptyMap());
    }

    public boolean isUnpublished() {
      return unpublished;
    }

    public boolean isUnchanged() {
      return unchanged;
    }

    public String getReason() {
      return reason;
    }

    public Map<String, String> getTokens() {
      return tokens;
    }
  }

  Result check(Request request) throws IOException;
}
