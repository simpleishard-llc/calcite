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
package org.apache.calcite.adapter.file.duckdb;

import java.sql.SQLException;
import java.sql.Statement;

/**
 * The httpfs request timeout for every DuckDB connection this repo opens on an object store.
 *
 * <p>DuckDB reads {@code http_timeout} in <b>seconds</b>, and its default (curl) client applies
 * it to a whole request, not to idle time: a transfer still delivering bytes is cut off when it
 * elapses. The value therefore has to cover the largest single GET or multipart PUT on a slow
 * link shared by parallel requests, while still ending a dead connection so that
 * {@code http_retries} can replace it.
 */
public final class DuckDBHttpTimeout {

  /** Seconds one HTTP request may take. */
  public static final int DEFAULT_SECONDS = 60;

  /** System property overriding {@link #DEFAULT_SECONDS}. */
  public static final String PROPERTY = "calcite.duckdb.http.timeout.seconds";

  private DuckDBHttpTimeout() {
  }

  /** Sets {@code http_timeout}, instance-wide, through {@code stmt}; httpfs must be loaded. */
  public static void apply(Statement stmt) throws SQLException {
    apply(stmt, Integer.getInteger(PROPERTY, DEFAULT_SECONDS));
  }

  static void apply(Statement stmt, int seconds) throws SQLException {
    stmt.execute("SET GLOBAL http_timeout = " + seconds);
  }
}
