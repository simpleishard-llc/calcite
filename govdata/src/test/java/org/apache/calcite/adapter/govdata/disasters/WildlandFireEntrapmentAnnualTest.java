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
package org.apache.calcite.adapter.govdata.disasters;

import org.apache.calcite.adapter.file.etl.ConstantsSource;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the hand-transcribed {@code wildland_fire_entrapment_annual} figures, which are edited
 * by hand once a year.
 */
@Tag("unit")
class WildlandFireEntrapmentAnnualTest {

  private static final String LLC = "Wildland Fire Lessons Learned Center";

  @Test void everyFigureIsUniqueSourcedAndComplete() throws IOException {
    Map<String, Object> config = new HashMap<String, Object>();
    config.put("file", "/disasters/wildland-fire-entrapment-annual.yaml");
    config.put("path", "wildland_fire_entrapment_annual");
    Iterator<Map<String, Object>> rows =
        ConstantsSource.fromMap(config).fetch(Collections.<String, String>emptyMap());

    Set<String> keys = new HashSet<String>();
    Map<Integer, Integer> llcEntrapments = new HashMap<Integer, Integer>();
    while (rows.hasNext()) {
      Map<String, Object> row = rows.next();
      assertEquals(new HashSet<String>(
          Arrays.asList("year", "publisher", "measure", "value", "source_document",
              "source_url", "note")), row.keySet());
      String key = row.get("year") + "|" + row.get("publisher") + "|" + row.get("measure");
      assertTrue(keys.add(key), "duplicate " + key);
      assertTrue(((Integer) row.get("value")) >= 0, key);
      assertTrue(((String) row.get("source_url")).startsWith("https://"), key);
      if (LLC.equals(row.get("publisher")) && "entrapments".equals(row.get("measure"))) {
        llcEntrapments.put((Integer) row.get("year"), (Integer) row.get("value"));
      }
    }

    assertEquals(87, keys.size());
    assertEquals(Integer.valueOf(12), llcEntrapments.get(2022));
    assertEquals(Integer.valueOf(12), llcEntrapments.get(2023));
    assertEquals(Integer.valueOf(14), llcEntrapments.get(2024));
    assertEquals(Integer.valueOf(5), llcEntrapments.get(2025));
    int decade = 0;
    for (int year = 2011; year <= 2020; year++) {
      decade += llcEntrapments.get(year);
    }
    assertEquals(120, decade);
  }
}
