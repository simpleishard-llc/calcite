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
package org.apache.calcite.adapter.govdata.geo;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link AcsForeignBornOriginTransformer}. */
@Tag("unit")
class AcsForeignBornOriginTransformerTest {

  @Test void labelPathStripsEstimatePrefixAndColons() {
    assertEquals(Arrays.asList("Total", "Africa", "Eastern Africa", "Somalia"),
        AcsForeignBornOriginTransformer.labelPath(
            "Estimate!!Total:!!Africa:!!Eastern Africa:!!Somalia"));
  }

  @Test void labelPathHandlesVintagesWithoutColons() {
    assertEquals(Arrays.asList("Total", "Africa", "Eastern Africa", "Somalia"),
        AcsForeignBornOriginTransformer.labelPath(
            "Estimate!!Total!!Africa!!Eastern Africa!!Somalia"));
  }

  @Test void colonMarksSubtotalsAndChildlessParentsAreNot() {
    Map<String, List<String>> paths = new TreeMap<String, List<String>>();
    Map<String, String> labels = new TreeMap<String, String>();
    put(paths, labels, "001", "Estimate!!Total:");
    put(paths, labels, "002", "Estimate!!Total:!!Europe:");
    put(paths, labels, "003", "Estimate!!Total:!!Europe:!!Southern Europe:");
    put(paths, labels, "004", "Estimate!!Total:!!Europe:!!Southern Europe:!!Portugal");
    put(paths, labels, "005", "Estimate!!Total:!!Europe:!!Southern Europe:!!Portugal!!Azores Islands");
    Set<String> aggregates = AcsForeignBornOriginTransformer.aggregatePaths(paths, labels);
    assertTrue(aggregates.contains("Total"));
    assertTrue(aggregates.contains("Total > Europe > Southern Europe"));
    assertFalse(aggregates.contains("Total > Europe > Southern Europe > Portugal"));
  }

  @Test void vintagesWithoutColonsUsePrefixRule() {
    Map<String, List<String>> paths = new TreeMap<String, List<String>>();
    Map<String, String> labels = new TreeMap<String, String>();
    put(paths, labels, "001", "Estimate!!Total");
    put(paths, labels, "002", "Estimate!!Total!!Africa");
    put(paths, labels, "003", "Estimate!!Total!!Africa!!Somalia");
    Set<String> aggregates = AcsForeignBornOriginTransformer.aggregatePaths(paths, labels);
    assertTrue(aggregates.contains("Total"));
    assertTrue(aggregates.contains("Total > Africa"));
    assertFalse(aggregates.contains("Total > Africa > Somalia"));
  }

  private static void put(Map<String, List<String>> paths, Map<String, String> labels,
      String line, String label) {
    labels.put(line, label);
    paths.put(line, AcsForeignBornOriginTransformer.labelPath(label));
  }
}
