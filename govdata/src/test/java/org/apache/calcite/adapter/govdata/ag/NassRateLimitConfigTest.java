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

import org.apache.calcite.adapter.file.etl.HttpSourceConfig;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every NASS QuickStats source shares one host-wide request budget and retries a gateway refusal
 * for long enough to outlast a block of several minutes.
 */
@Tag("unit")
class NassRateLimitConfigTest {

  private static final long MIN_RETRY_SPAN_MS = 15L * 60L * 1000L;

  @SuppressWarnings("unchecked")
  @Test void everyQuickStatsSourceSharesABudgetAndOutlastsABlock() throws Exception {
    Map<String, Object> schema;
    try (InputStream in = NassRateLimitConfigTest.class.getResourceAsStream("/ag/ag-schema.yaml")) {
      LoaderOptions options = new LoaderOptions();
      options.setMaxAliasesForCollections(100000);
      schema = new Yaml(new SafeConstructor(options)).load(in);
    }
    int sources = 0;
    for (Object t : (List<Object>) schema.get("partitionedTables")) {
      Map<String, Object> table = (Map<String, Object>) t;
      Map<String, Object> source = (Map<String, Object>) table.get("source");
      if (source == null || !String.valueOf(source.get("url")).contains("quickstats.nass.usda.gov")) {
        continue;
      }
      sources++;
      String name = String.valueOf(table.get("name"));
      HttpSourceConfig.RateLimitConfig limit = HttpSourceConfig.RateLimitConfig.fromMap(
          (Map<String, Object>) source.get("rateLimit"));
      assertTrue(limit.isHostWide(), name + " rateLimit.hostWide");
      assertEquals(1, limit.getRequestsPerSecond(), name + " rateLimit.requestsPerSecond");
      long span = 0;
      for (int attempt = 0; attempt < limit.getMaxRetries(); attempt++) {
        span += limit.getRetryBackoffMs() << attempt;
      }
      assertTrue(span >= MIN_RETRY_SPAN_MS, name + " retry span ms: " + span);
    }
    assertEquals(10, sources, "NASS QuickStats sources in ag-schema.yaml");
  }
}
