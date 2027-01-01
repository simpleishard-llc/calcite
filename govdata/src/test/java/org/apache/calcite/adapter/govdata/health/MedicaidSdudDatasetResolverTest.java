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

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Collections;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Each year's State Drug Utilization Data is read from its own catalog dataset. */
@Tag("unit")
class MedicaidSdudDatasetResolverTest {

  private static TreeMap<Integer, String> catalog() throws IOException {
    return MedicaidSdudDatasetResolver.parseCatalog(new ObjectMapper().readTree(
        "[{\"title\":\"State Drug Utilization Data 2021\",\"identifier\":\"a\"},"
            + "{\"title\":\"State Drug Utilization Data 2023\",\"identifier\":\"c\"},"
            + "{\"title\":\"NADAC 2022\",\"identifier\":\"x\"}]"));
  }

  @Test void resolvesTheIdOfTheRequestedYear() throws IOException {
    assertEquals(Collections.singletonList("a"),
        MedicaidSdudDatasetResolver.datasetFor(catalog(), 2021));
  }

  @Test void yearNewerThanPublishedResolvesToNothing() throws IOException {
    assertEquals(Collections.<String>emptyList(),
        MedicaidSdudDatasetResolver.datasetFor(catalog(), 2024));
  }

  @Test void yearMissingFromTheSeriesFails() throws IOException {
    TreeMap<Integer, String> datasets = catalog();
    assertThrows(IllegalStateException.class,
        () -> MedicaidSdudDatasetResolver.datasetFor(datasets, 2022));
  }

  @Test void catalogWithoutTheSeriesFails() {
    assertThrows(IllegalStateException.class,
        () -> MedicaidSdudDatasetResolver.parseCatalog(
            new ObjectMapper().readTree("[{\"title\":\"NADAC 2022\"}]")));
  }
}
