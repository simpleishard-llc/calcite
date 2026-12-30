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
package org.apache.calcite.adapter.file.partition;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code idx_pipeline_tracker_year_cover} is created by {@link PGPipelineTracker} on a new,
 * empty tracker and is never built at start-up on a tracker that already holds rows. Runs in
 * isolated PG schemas dropped afterwards; skipped without {@code CALCITE_TRACKER_PG_URL}.
 */
@Tag("integration")
class PGPipelineTrackerYearCoverIndexTest {
  private static final String INDEX = "idx_pipeline_tracker_year_cover";

  private static String url;
  private static String user;
  private static String password;
  private static String prefix;

  @BeforeAll
  static void connect() {
    url = System.getenv("CALCITE_TRACKER_PG_URL");
    Assumptions.assumeTrue(url != null, "CALCITE_TRACKER_PG_URL not set -- skipping");
    user = System.getenv("CALCITE_TRACKER_PG_USER");
    password = System.getenv("CALCITE_TRACKER_PG_PASSWORD");
    prefix = "cover_test_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
  }

  @AfterAll
  static void dropSchemas() throws Exception {
    if (url == null) {
      return;
    }
    try (Connection c = connection();
         Statement st = c.createStatement()) {
      st.execute("DROP SCHEMA IF EXISTS \"" + prefix + "_new\" CASCADE");
      st.execute("DROP SCHEMA IF EXISTS \"" + prefix + "_old\" CASCADE");
    }
  }

  private static Connection connection() throws Exception {
    return user != null ? DriverManager.getConnection(url, user, password)
        : DriverManager.getConnection(url);
  }

  private static boolean indexExists(String schema) throws Exception {
    try (Connection c = connection();
         Statement st = c.createStatement();
         ResultSet rs = st.executeQuery("SELECT 1 FROM pg_indexes WHERE schemaname = '"
             + schema + "' AND indexname = '" + INDEX + "'")) {
      return rs.next();
    }
  }

  @Test void newTrackerCreatesTheIndex() throws Exception {
    String ns = prefix + "_new";
    try (PGPipelineTracker tracker = new PGPipelineTracker(url, user, password, ns)) {
      tracker.isComplete("k", "t", "p");
      assertTrue(indexExists(ns));
    }
  }

  @Test void populatedTrackerWithoutTheIndexIsNotAltered() throws Exception {
    String ns = prefix + "_old";
    try (PGPipelineTracker tracker = new PGPipelineTracker(url, user, password, ns)) {
      tracker.markProcessed("filings", "src",
          Collections.singletonMap("accession_number", "a-2020"), "filings");
    }
    try (Connection c = connection();
         Statement st = c.createStatement()) {
      st.execute("DROP INDEX \"" + ns + "\"." + INDEX);
    }
    assertFalse(indexExists(ns));
    try (PGPipelineTracker tracker = new PGPipelineTracker(url, user, password, ns)) {
      tracker.isComplete("k", "t", "p");
      assertFalse(indexExists(ns), "start-up must not build the index on a populated tracker");
    }
  }
}
