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
import java.sql.Statement;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link PGPipelineTracker#getProcessedKeyValues(String, String)} returns exactly one year's
 * completed keys, before and after the statement becomes server-prepared. Runs in an isolated PG
 * schema dropped afterwards; skipped without {@code CALCITE_TRACKER_PG_URL}.
 */
@Tag("integration")
class PGPipelineTrackerYearLookupTest {
  /** Enough executions for the driver to server-prepare and PostgreSQL to try a generic plan. */
  private static final int EXECUTIONS = 15;

  private static String url;
  private static String user;
  private static String password;
  private static String namespace;

  @BeforeAll
  static void connect() {
    url = System.getenv("CALCITE_TRACKER_PG_URL");
    Assumptions.assumeTrue(url != null, "CALCITE_TRACKER_PG_URL not set -- skipping");
    user = System.getenv("CALCITE_TRACKER_PG_USER");
    password = System.getenv("CALCITE_TRACKER_PG_PASSWORD");
    namespace = "year_test_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
  }

  @AfterAll
  static void dropSchema() throws Exception {
    if (url == null) {
      return;
    }
    try (Connection c = user != null ? DriverManager.getConnection(url, user, password)
        : DriverManager.getConnection(url);
         Statement st = c.createStatement()) {
      st.execute("DROP SCHEMA IF EXISTS \"" + namespace + "\" CASCADE");
    }
  }

  private static Map<String, String> key(String year, String accession) {
    Map<String, String> m = new LinkedHashMap<String, String>();
    m.put("accession_number", accession);
    m.put("year", year);
    return m;
  }

  @Test void returnsOnlyTheRequestedYearOnEveryExecution() {
    try (PGPipelineTracker tracker = new PGPipelineTracker(url, user, password, namespace)) {
      // 2019, 2021 sit either side of 2020; 20200 and 202 share characters with it.
      for (String year : new String[] {"2019", "2020", "2021", "20200", "202"}) {
        tracker.markProcessed("filings", "src", key(year, "a-" + year), "filings");
        tracker.markProcessed("filings", "src", key(year, "b-" + year), "filings");
      }
      tracker.markProcessed("other", "src", key("2020", "c-2020"), "other");
      tracker.markProcessedWithError("filings", "src", key("2020", "failed"), "filings", "boom");
      tracker.markProcessed("filings", "src",
          Collections.singletonMap("accession_number", "bare-2020"), "filings");

      Set<Map<String, String>> expected = new HashSet<Map<String, String>>();
      expected.add(key("2020", "a-2020"));
      expected.add(key("2020", "b-2020"));
      for (int i = 0; i < EXECUTIONS; i++) {
        assertEquals(expected, tracker.getProcessedKeyValues("filings", "2020"),
            "execution " + i);
      }
    }
  }
}
