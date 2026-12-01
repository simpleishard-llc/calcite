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
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionIterator;
import org.apache.calcite.adapter.file.etl.PipelineClock;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The periodic census tables request an edition only once the source publishes it, and never a
 * year without an edition, whatever year the run window starts in.
 */
@Tag("unit")
@ResourceLock("org.apache.calcite.adapter.file.etl.PipelineClock")
class CensusEditionYearsTest {

  @AfterEach void restoreClock() {
    PipelineClock.clearOverride();
    System.clearProperty("GOVDATA_START_YEAR");
    System.clearProperty("GOVDATA_END_YEAR");
    System.clearProperty("GOVDATA_CURRENT_YEAR");
  }

  @Test void decennialEditions() throws Exception {
    assertEquals(years(2020, 2010), editions("decennial_population", 2010, "2031-09-30"));
    assertEquals(years(2030, 2020, 2010), editions("decennial_population", 2010, "2031-10-01"));
    assertEquals(years(), editions("decennial_housing", 2026, "2026-12-01"));
    assertEquals(years(2030), editions("decennial_housing", 2022, "2031-10-01"));
  }

  @Test void economicCensusEditions() throws Exception {
    assertEquals(years(2022, 2017), editions("economic_census", 2010, "2029-12-31"));
    assertEquals(years(2027, 2022, 2017), editions("economic_census", 2010, "2030-01-01"));
    assertEquals(years(), editions("economic_census", 2023, "2026-12-01"));
    assertEquals(years(2027), editions("economic_census", 2023, "2030-01-01"));
  }

  @Test void votingSupplementEditions() throws Exception {
    assertEquals(years(2024), editions("cps_voting_supplement", 2023, "2027-04-30"));
    assertEquals(years(2026, 2024), editions("cps_voting_supplement", 2023, "2027-05-01"));
    assertEquals(years(), editions("cps_voting_supplement", 2026, "2026-12-01"));
  }

  private static List<String> years(int... values) {
    List<String> result = new ArrayList<String>();
    for (int value : values) {
      result.add(String.valueOf(value));
    }
    Collections.sort(result);
    return result;
  }

  @SuppressWarnings("unchecked")
  private static List<String> editions(String tableName, int start, String today)
      throws Exception {
    PipelineClock.setOverrideForTest(LocalDate.parse(today));
    System.setProperty("GOVDATA_START_YEAR", String.valueOf(start));
    System.setProperty("GOVDATA_CURRENT_YEAR", today.substring(0, 4));
    System.setProperty("GOVDATA_END_YEAR", today.substring(0, 4));
    Map<String, Object> schema;
    try (InputStream in =
        CensusEditionYearsTest.class.getResourceAsStream("/census/census-schema.yaml")) {
      LoaderOptions options = new LoaderOptions();
      options.setMaxAliasesForCollections(100000);
      options.setCodePointLimit(10 * 1024 * 1024);
      schema = new Yaml(new SafeConstructor(options)).load(in);
    }
    for (Object t : (List<Object>) schema.get("partitionedTables")) {
      Map<String, Object> table = (Map<String, Object>) t;
      if (!tableName.equals(table.get("name"))) {
        continue;
      }
      Map<String, Object> dimensions = (Map<String, Object>) table.get("dimensions");
      Map<String, Object> yearOnly =
          new LinkedHashMap<String, Object>(
              Collections.singletonMap("year", dimensions.get("year")));
      List<String> result = new ArrayList<String>();
      for (Map<String, String> combo : new DimensionIterator()
          .expand(DimensionConfig.fromDimensionsMap(yearOnly))) {
        result.add(combo.get("year"));
      }
      Collections.sort(result);
      return result;
    }
    throw new AssertionError(Arrays.asList("no table", tableName).toString());
  }
}
