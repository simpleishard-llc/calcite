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

import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.PartitionChangeDetector;
import org.apache.calcite.adapter.file.etl.PipelineClock;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link OiraArchiveChangeDetector}. */
@Tag("unit")
class OiraArchiveChangeDetectorTest {

  private static final String SITE_PAGE =
      "<html lang=\"en\"><head><title>Regulatory Review Disclosure</title></head></html>";

  @BeforeEach void pinClock() {
    PipelineClock.setOverrideForTest(LocalDate.of(2027, 1, 1));
  }

  @AfterEach void releaseClock() {
    PipelineClock.clearOverride();
  }

  private static String report(String runDate, String rin) {
    return "<?xml version=\"1.0\"?>\n<OIRA_DATA RUNDATE=\"" + runDate + "\">\n<REGACT>\n<RIN>"
        + rin + "</RIN>\n</REGACT>\n</OIRA_DATA>";
  }

  private static PartitionChangeDetector.Result check(String body, final int year,
      final Map<String, String> tokens) throws IOException {
    final Map<String, Object> source = new LinkedHashMap<String, Object>();
    source.put("type", "http");
    source.put("url", "https://example.invalid/f=EO_RULE_COMPLETED_{year}.xml");
    Map<String, Object> table = new LinkedHashMap<String, Object>();
    table.put("name", "oira_reviews_archive");
    table.put("source", source);
    Map<String, Object> output = new LinkedHashMap<String, Object>();
    output.put("pattern", "year={year}/");
    Map<String, Object> materialize = new LinkedHashMap<String, Object>();
    materialize.put("output", output);
    table.put("materialize", materialize);
    final EtlPipelineConfig config = EtlPipelineConfig.fromMap(table);
    OiraArchiveChangeDetector detector =
        new OiraArchiveChangeDetector(new OiraArchiveChangeDetector.Fetcher() {
          @Override public String get(String url, HttpSourceConfig.RateLimitConfig rateLimit) {
            assertTrue(url.endsWith("EO_RULE_COMPLETED_" + year + ".xml"), url);
            return body;
          }
        });
    return detector.check(new PartitionChangeDetector.Request() {
      @Override public EtlPipelineConfig config() {
        return config;
      }

      @Override public int year() {
        return year;
      }

      @Override public List<Map<String, String>> units() {
        throw new AssertionError("unused");
      }

      @Override public boolean reloading() {
        return false;
      }

      @Override public String token(String name) {
        return tokens.get(name);
      }

      @Override public List<Map<String, Object>> storedRows(List<String> columns) {
        throw new AssertionError("unused");
      }
    });
  }

  @Test void sitePageForTheYearJustEndedIsUnpublished() throws IOException {
    assertTrue(check(SITE_PAGE, 2026, new LinkedHashMap<String, String>()).isUnpublished());
  }

  @Test void sitePageForAnOlderYearFails() {
    assertThrows(IOException.class,
        () -> check(SITE_PAGE, 2025, new LinkedHashMap<String, String>()));
  }

  @Test void otherNonReportBodyFails() {
    assertThrows(IOException.class, () -> check("<html><body>Service unavailable</body></html>",
        2026, new LinkedHashMap<String, String>()));
  }

  @Test void reportIsComparedByItsReviewsNotItsRunDate() throws IOException {
    PartitionChangeDetector.Result first =
        check(report("2026-12-31", "0331-AA10"), 2026, new LinkedHashMap<String, String>());
    assertEquals(false, first.isUnchanged());
    assertTrue(check(report("2027-01-05", "0331-AA10"), 2026, first.getTokens()).isUnchanged());
    assertEquals(false,
        check(report("2027-01-05", "0331-AA11"), 2026, first.getTokens()).isUnchanged());
  }
}
