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

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises the bulk-ZIP path of {@link AbstractOpenFdaResponseTransformer} against a real
 * openFDA download-host partition file. Guards the streaming parser against the
 * {@code meta.results}-object-before-{@code results}-array ordering trap.
 */
@Tag("integration")
class OpenFdaBulkTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static RequestContext ctx(String url) {
    return RequestContext.builder()
        .url(url)
        .dimensionValues(Collections.<String, String>emptyMap())
        .build();
  }

  @Test void deviceRecallBulkZipProducesRows() throws Exception {
    String out = new FdaDeviceRecallsResponseTransformer().transform("",
        ctx("https://download.open.fda.gov/device/recall/device-recall-0001-of-0001.json.zip"));
    JsonNode arr = MAPPER.readTree(out);
    assertTrue(arr.isArray(), "output is a JSON array");
    assertTrue(arr.size() > 50000, "device.recall bulk should yield ~58k rows, got " + arr.size());
    JsonNode row0 = arr.get(0);
    assertTrue(row0.hasNonNull("cfres_id"), "row has cfres_id");
    assertEquals("fda_device_recalls", row0.path("type").asText());
  }

  @Test void faersPartitionBulkZipProducesRows() throws Exception {
    // A real quarter in which openFDA publishes some reports twice, across and within files.
    Iterator<Map<String, Object>> rows = new FdaAdverseEventsResponseTransformer()
        .fetchAndTransform(ctx("https://download.open.fda.gov/drug/event/2010q1/"));
    Set<Object> ids = new HashSet<Object>();
    int count = 0;
    while (rows.hasNext()) {
      Object id = rows.next().get("safety_report_id");
      assertNotNull(id, "row has safety_report_id");
      assertTrue(ids.add(id), "report " + id + " produced twice");
      count++;
    }
    assertTrue(count > 100000, "2010q1 should yield over 100k reports, got " + count);
  }
}
