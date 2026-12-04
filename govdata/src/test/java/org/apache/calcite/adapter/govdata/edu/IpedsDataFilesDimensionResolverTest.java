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
package org.apache.calcite.adapter.govdata.edu;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionIterator;
import org.apache.calcite.adapter.file.etl.DimensionType;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for {@link IpedsDataFilesDimensionResolver}. */
@Tag("unit")
class IpedsDataFilesDimensionResolverTest {

  private final IpedsDataFilesDimensionResolver resolver = new IpedsDataFilesDimensionResolver();

  private final DimensionConfig config = DimensionConfig.builder()
      .name("ipeds_dir")
      .type(DimensionType.CUSTOM)
      .dataLag(2)
      .build();

  private List<String> dirFor(String publishYear) {
    return resolver.resolve("ipeds_dir", config,
        Collections.singletonMap("year", publishYear), null);
  }

  @Test void vintagesBefore2023ComeFromTheDataCenter() {
    assertEquals(Collections.singletonList("datacenter/data"), dirFor("2012"));
    assertEquals(Collections.singletonList("datacenter/data"), dirFor("2024"));
  }

  @Test void vintagesFrom2023ComeFromCompleteDataFiles() {
    assertEquals(Collections.singletonList("complete-data-files"), dirFor("2025"));
    assertEquals(Collections.singletonList("complete-data-files"), dirFor("2026"));
  }

  @Test void missingYearFails() {
    assertThrows(IllegalStateException.class,
        () -> resolver.resolve("ipeds_dir", config, Collections.<String, String>emptyMap(), null));
  }

  @Test void financeAndFinancialAidResolverAlsoResolvesTheDirectory() {
    assertEquals(Collections.singletonList("complete-data-files"),
        new IpedsFinancialsDimensionResolver().resolve("ipeds_dir", config,
            Collections.singletonMap("year", "2025"), null));
  }
}
