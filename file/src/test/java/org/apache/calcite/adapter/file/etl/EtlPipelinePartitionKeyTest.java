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
package org.apache.calcite.adapter.file.etl;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests {@link EtlPipeline#writtenPartitionKey}.
 */
@Tag("unit")
public class EtlPipelinePartitionKeyTest {

  private static final List<String> COLUMNS = Arrays.asList("type", "year");

  private static Map<String, String> map(String... pairs) {
    Map<String, String> m = new LinkedHashMap<String, String>();
    for (int i = 0; i < pairs.length; i += 2) {
      m.put(pairs[i], pairs[i + 1]);
    }
    return m;
  }

  @Test void laggedYearUsesDataYear() {
    assertEquals(map("type", "nonemp", "year", "2018"),
        EtlPipeline.writtenPartitionKey(
            map("type", "nonemp", "year", "2021", "effective_year", "2018"),
            COLUMNS, Collections.<String, String>emptyMap()));
  }

  @Test void yearWithoutCompanionUsesYear() {
    assertEquals(map("type", "nonemp", "year", "2021"),
        EtlPipeline.writtenPartitionKey(map("type", "nonemp", "year", "2021"),
            COLUMNS, Collections.<String, String>emptyMap()));
  }

  @Test void valueSourceNamesTheVariable() {
    assertEquals(map("type", "nonemp", "year", "2019"),
        EtlPipeline.writtenPartitionKey(
            map("type", "nonemp", "year", "2021", "effective_year", "2018", "vintage", "2019"),
            COLUMNS, map("year", "vintage")));
  }

  @Test void nonYearColumnsAreCanonicalized() {
    assertEquals(map("month", "1"),
        EtlPipeline.writtenPartitionKey(map("month", "01", "effective_year", "2018"),
            Collections.singletonList("month"), Collections.<String, String>emptyMap()));
  }

  @Test void columnWithoutValueIsLeftOut() {
    assertEquals(map("year", "2018"),
        EtlPipeline.writtenPartitionKey(map("year", "2018"),
            COLUMNS, Collections.<String, String>emptyMap()));
  }
}
