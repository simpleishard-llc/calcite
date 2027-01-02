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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionIterator;
import org.apache.calcite.adapter.file.etl.PipelineClock;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** neiss_injuries requests no treatment year before CPSC's April release of it. */
@Tag("unit")
class NeissReleaseYearTest {

  @AfterEach void restoreClock() {
    PipelineClock.setOverrideForTest(null);
  }

  /** The newest publish year the table's declared year dimension resolves on {@code today}. */
  @SuppressWarnings("unchecked")
  private static String newestYear(LocalDate today) throws IOException {
    PipelineClock.setOverrideForTest(today);
    try (InputStream in =
        NeissReleaseYearTest.class.getResourceAsStream("/health/health-schema.yaml")) {
      assertNotNull(in, "health-schema.yaml on the classpath");
      Map<String, Object> root = new ObjectMapper(new YAMLFactory()).readValue(in, Map.class);
      for (Map<String, Object> table : (List<Map<String, Object>>) root.get("partitionedTables")) {
        if ("neiss_injuries".equals(table.get("name"))) {
          Map<String, Object> dimensions = (Map<String, Object>) table.get("dimensions");
          Map<String, Object> year = (Map<String, Object>) dimensions.get("year");
          year.put("start", 2020);
          year.put("end", today.getYear());
          List<String> years = new DimensionIterator()
              .resolveDimension(DimensionConfig.fromMap("year", year));
          return Collections.max(years);
        }
      }
    }
    throw new AssertionError("neiss_injuries not declared");
  }

  @Test void yearBeforeIsNotRequestedUntilMay() throws IOException {
    // publish year = treatment year + 1
    assertEquals("2026", newestYear(LocalDate.of(2027, 1, 2)));
    assertEquals("2026", newestYear(LocalDate.of(2027, 4, 30)));
    assertEquals("2027", newestYear(LocalDate.of(2027, 5, 1)));
  }
}
