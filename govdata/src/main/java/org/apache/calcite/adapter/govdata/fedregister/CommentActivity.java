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

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * When each docket last had a comment posted or modified, from the published
 * {@code regulations_comment_headers}. It tells which posted counts can have changed without
 * asking Regulations.gov for each one.
 */
final class CommentActivity {

  /** The first month of {@code regulations_comment_headers}. */
  static final YearMonth FIRST_MONTH = YearMonth.of(2025, 1);

  /**
   * How far before a count a comment's modification still counts as new. A comment can reach the
   * list a little after the time it carries.
   */
  static final Duration LISTING_DELAY = Duration.ofHours(6);

  private final Map<String, Instant> newestByDocket;
  private final Instant asOf;

  CommentActivity(Map<String, Instant> newestByDocket) {
    this.newestByDocket = newestByDocket;
    Instant newest = null;
    for (Instant i : newestByDocket.values()) {
      if (newest == null || i.isAfter(newest)) {
        newest = i;
      }
    }
    if (newest == null) {
      throw new GovDataException("regulations_comment_headers holds no comments");
    }
    this.asOf = newest;
  }

  /**
   * Reads the published headers. Every month from {@link #FIRST_MONTH} to the one before
   * {@code current} must be there: a docket whose comments are in a missing month would look as if
   * it had none.
   */
  static CommentActivity read(PublishedTables tables, YearMonth current) throws IOException {
    String table = RegulationsCommentHeadersProvider.TABLE;
    Set<YearMonth> months = new HashSet<YearMonth>();
    for (Map<String, Object> row
        : tables.query(table, "SELECT DISTINCT year, month FROM %s")) {
      months.add(
          YearMonth.of(((Number) row.get("year")).intValue(),
          ((Number) row.get("month")).intValue()));
    }
    requireMonths(months, current);
    List<Map<String, Object>> rows =
        tables.query(table, "SELECT docket_id, MAX(last_modified_date) AS newest FROM %s "
            + "GROUP BY docket_id");
    Map<String, Instant> newest = new HashMap<String, Instant>();
    for (Map<String, Object> row : rows) {
      newest.put((String) row.get("docket_id"), Instant.parse((String) row.get("newest")));
    }
    return new CommentActivity(newest);
  }

  static void requireMonths(Set<YearMonth> months, YearMonth current) {
    for (YearMonth m = FIRST_MONTH; m.isBefore(current); m = m.plusMonths(1)) {
      if (!months.contains(m)) {
        throw new GovDataException("regulations_comment_headers has no " + m + "; posted counts "
            + "need every month from " + FIRST_MONTH + " to tell which documents have comments");
      }
    }
  }

  /** The newest comment change the headers hold: what they say is known as of this time. */
  Instant asOf() {
    return asOf;
  }

  /** Whether the docket has had any comment since {@link #FIRST_MONTH}. */
  boolean hasComments(String docketId) {
    return newestByDocket.containsKey(docketId);
  }

  /** Whether the docket's comments may have changed since a count read at {@code countedAt}. */
  boolean changedSince(String docketId, Instant countedAt) {
    Instant newest = newestByDocket.get(docketId);
    return newest != null && newest.isAfter(countedAt.minus(LISTING_DELAY));
  }
}
