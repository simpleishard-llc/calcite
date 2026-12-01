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
package org.apache.calcite.adapter.govdata.cyber;

import org.apache.calcite.adapter.govdata.YamlUtils;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The abuse.ch IOC feeds publish a moving window of recent indicators, so their replace unit must
 * be the {@code first_seen} day: replacing a coarser partition drops every day outside the window.
 */
@Tag("unit")
class CyberThreatPartitionTest {

  @Test void iocFeedsReplaceByFirstSeenDay() throws IOException {
    List<String> feeds = Arrays.asList("ioc_urls", "ioc_hashes", "ioc_ips", "ioc_mixed");
    List<String> checked = new ArrayList<String>();
    try (InputStream in =
        getClass().getResourceAsStream("/cyber/cyber-threat-schema.yaml")) {
      for (JsonNode table : YamlUtils.parseYamlOrJson(in, "cyber-threat-schema.yaml")
          .get("partitionedTables")) {
        String name = table.get("name").asText();
        if (!feeds.contains(name)) {
          continue;
        }
        JsonNode materialize = table.get("materialize");
        assertTrue(materialize.get("iceberg").get("overwritePartitions").asBoolean(), name);
        List<String> columns = new ArrayList<String>();
        for (JsonNode column : materialize.get("partition").get("columns")) {
          columns.add(column.asText());
        }
        assertEquals(Arrays.asList("type", "first_seen"), columns, name);
        checked.add(name);
      }
    }
    assertEquals(feeds, checked);
  }
}
