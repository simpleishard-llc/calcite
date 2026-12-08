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
package org.apache.calcite.adapter.govdata.ag;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionIterator;
import org.apache.calcite.adapter.file.etl.PipelineClock;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code ag.fas_export_sales} requests the FAS marketYear in progress, which is labelled by the
 * year it ends and so runs ahead of the calendar from June.
 */
@Tag("unit")
@Execution(ExecutionMode.SAME_THREAD)
class FasMarketingYearWindowTest {

  @AfterEach void unpin() {
    PipelineClock.clearOverride();
  }

  @Test void newestMarketYearOpensInJune() throws IOException {
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 5, 31));
    assertEquals("2026", years().get(0));
    PipelineClock.setOverrideForTest(LocalDate.of(2026, 6, 1));
    assertEquals("2027", years().get(0));
    PipelineClock.setOverrideForTest(LocalDate.of(2027, 1, 7));
    assertEquals("2027", years().get(0));
  }

  @SuppressWarnings("unchecked")
  private static List<String> years() throws IOException {
    Map<String, Object> schema;
    try (InputStream in = FasMarketingYearWindowTest.class
        .getResourceAsStream("/ag/ag-schema.yaml")) {
      LoaderOptions options = new LoaderOptions();
      options.setMaxAliasesForCollections(100000);
      schema = new Yaml(new SafeConstructor(options)).load(in);
    }
    for (Object t : (List<Object>) schema.get("partitionedTables")) {
      Map<String, Object> table = (Map<String, Object>) t;
      if ("fas_export_sales".equals(table.get("name"))) {
        Map<String, Object> year =
            (Map<String, Object>) ((Map<String, Object>) table.get("dimensions")).get("year");
        Map<String, DimensionConfig> dimensions = new LinkedHashMap<String, DimensionConfig>();
        dimensions.put("year", DimensionConfig.fromMap("year", year));
        List<String> out = new ArrayList<String>();
        for (Map<String, String> combination : new DimensionIterator().expand(dimensions)) {
          out.add(combination.get("year"));
        }
        return out;
      }
    }
    throw new IllegalStateException("fas_export_sales is not declared in ag-schema.yaml");
  }
}
