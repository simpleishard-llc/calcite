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
package org.apache.calcite.adapter.govdata.fiscal;

import org.apache.calcite.adapter.file.etl.RawCache;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link SoiMigrationTotalsProvider}: foreign bucket codes and rows a file lists
 * twice.
 */
@Tag("unit")
class SoiMigrationTotalsProviderTest {

  private static final String OUTFLOW_HEADER =
      "y1_statefips,y1_countyfips,y2_statefips,y2_countyfips,y2_state,y2_countyname,n1,n2,agi\n";

  private static final String INFLOW_HEADER =
      "y2_statefips,y2_countyfips,y1_statefips,y1_countyfips,y1_state,y1_countyname,n1,n2,agi\n";

  /** Serves {@code outflow} for the outflow URL and an empty inflow file for the other. */
  private static List<Map<String, Object>> fetch(final String outflow) throws IOException {
    RawCache cache = new RawCache() {
      @Override public InputStream openStream(String url) {
        String body = url.contains("outflow") ? OUTFLOW_HEADER + outflow : INFLOW_HEADER;
        return new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
      }

      @Override public InputStream openStream(String key, ContentSupplier onMiss)
          throws IOException {
        return onMiss.open();
      }

      @Override public boolean isEnabled() {
        return true;
      }
    };
    Map<String, String> vars = new HashMap<String, String>();
    vars.put("effective_year", "2012");
    Iterator<Map<String, Object>> it = new SoiMigrationTotalsProvider().fetch(null, vars, cache);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    while (it.hasNext()) {
      rows.add(it.next());
    }
    return rows;
  }

  private static String row(String bucketState, String bucketCounty, String measures) {
    return "53,033," + bucketState + "," + bucketCounty + ",FR,x," + measures + "\n";
  }

  @Test void virginIslandsBucketIsMapped() throws IOException {
    List<Map<String, Object>> rows = fetch(row("57", "007", "21,40,900"));
    assertEquals("foreign_virgin_islands", rows.get(0).get("bucket"));
  }

  @Test void emptyLineIsSkipped() throws IOException {
    assertEquals(1, fetch(row("57", "001", "641,1314,84743") + "\n").size());
  }

  @Test void twoValuedOtherFlowsPartsAreSummed() throws IOException {
    List<Map<String, Object>> rows = fetch(row("57", "009", "33,100,756")
        + row("57", "009", "11,26,893") + row("57", "001", "641,1314,84743"));
    assertEquals(2, rows.size());
    assertEquals("foreign_overseas", rows.get(0).get("bucket"));
    assertEquals(44L, rows.get(1).get("num_returns"));
    assertEquals(126L, rows.get(1).get("num_individuals"));
    assertEquals(1649.0, (Double) rows.get(1).get("agi"), 0.0);
  }

  @Test void suppressedPartLeavesTheListedValueInEitherOrder() throws IOException {
    for (String rows : new String[] {
        row("57", "009", "27,80,862") + row("57", "009", "-1,-1,-1"),
        row("57", "009", "-1,-1,-1") + row("57", "009", "27,80,862")}) {
      List<Map<String, Object>> result = fetch(rows);
      assertEquals(1, result.size());
      assertEquals(27L, result.get(0).get("num_returns"));
      assertEquals(Boolean.FALSE, result.get(0).get("suppressed"));
    }
  }

  @Test void identicalRepeatIsCountedOnce() throws IOException {
    List<Map<String, Object>> rows =
        fetch(row("57", "009", "63,174,2552") + row("57", "009", "63,174,2552"));
    assertEquals(1, rows.size());
    assertEquals(63L, rows.get(0).get("num_returns"));
  }

  @Test void differingRepeatOfAnotherBucketFails() {
    assertThrows(IllegalStateException.class,
        () -> fetch(row("57", "001", "641,1314,84743") + row("57", "001", "1,2,3")));
  }
}
