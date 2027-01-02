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

import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.partition.IncrementalTracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** cdc_sti_surveillance is read once per calendar month. */
@Tag("unit")
class CdcAtlasStiRefreshMonthTest {

  @SuppressWarnings("unchecked")
  private static EtlPipelineConfig table() throws IOException {
    try (InputStream in =
        CdcAtlasStiRefreshMonthTest.class.getResourceAsStream("/health/health-schema.yaml")) {
      assertNotNull(in, "health-schema.yaml on the classpath");
      Map<String, Object> root = new ObjectMapper(new YAMLFactory()).readValue(in, Map.class);
      for (Map<String, Object> table : (List<Map<String, Object>>) root.get("partitionedTables")) {
        if ("cdc_sti_surveillance".equals(table.get("name"))) {
          return EtlPipelineConfig.fromMap(table);
        }
      }
    }
    throw new AssertionError("cdc_sti_surveillance not declared");
  }

  /**
   * A dimension named for a calendar period is reopened on every run, which drops its raw cache
   * entries and reads CDC again. The table's only cache-buster is therefore a non-period name.
   */
  @Test void refreshDimensionIsNotACalendarPeriod() throws IOException {
    EtlPipelineConfig config = table();
    assertEquals(Arrays.asList("type", "refresh_month"),
        Arrays.asList(config.getDimensions().keySet().toArray()));
    for (String name : config.getDimensions().keySet()) {
      assertFalse(IncrementalTracker.PERIOD_SLOTS.contains(name), name);
    }
    assertEquals(Collections.singletonList("${GOVDATA_CURRENT_MONTH_TOKEN}"),
        config.getDimensions().get("refresh_month").getValues());
  }
}
