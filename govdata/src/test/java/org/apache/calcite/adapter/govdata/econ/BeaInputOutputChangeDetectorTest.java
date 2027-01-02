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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.PartitionChangeDetector;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link BeaInputOutputChangeDetector}. */
@Tag("unit")
class BeaInputOutputChangeDetectorTest {

  private static final BeaInputOutputChangeDetector.Source BEA = tableId ->
      "{\"BEAAPI\":{\"Results\":{\"ParamValue\":["
          + "{\"Key\":\"2023\",\"Desc\":\"2023\"},{\"Key\":\"2025\",\"Desc\":\"2025\"}]}}}";

  private static Map<String, String> unit(int effectiveYear) {
    Map<String, String> unit = new HashMap<String, String>();
    unit.put("table_id", "259");
    unit.put("effective_year", String.valueOf(effectiveYear));
    return unit;
  }

  private static PartitionChangeDetector.Request request(final int year,
      final Map<String, String> unit, final boolean reloading, final String storedToken) {
    return new PartitionChangeDetector.Request() {
      @Override public EtlPipelineConfig config() {
        return null;
      }

      @Override public int year() {
        return year;
      }

      @Override public List<Map<String, String>> units() {
        return Collections.singletonList(unit);
      }

      @Override public boolean reloading() {
        return reloading;
      }

      @Override public String token(String name) {
        return storedToken;
      }

      @Override public List<Map<String, Object>> storedRows(List<String> columns) {
        throw new AssertionError("the detector reads no stored rows");
      }
    };
  }

  private static PartitionChangeDetector.Result check(int effectiveYear,
      BeaInputOutputChangeDetector.Source source) throws IOException {
    return new BeaInputOutputChangeDetector()
        .check(request(effectiveYear + 1, unit(effectiveYear), false, null), source);
  }

  @Test void yearNewerThanBeaListsIsUnpublished() throws IOException {
    assertTrue(check(2026, BEA).isUnpublished());
  }

  @Test void listedYearIsReloaded() throws IOException {
    PartitionChangeDetector.Result result = check(2025, BEA);
    assertFalse(result.isUnpublished());
    assertFalse(result.isUnchanged());
  }

  @Test void olderYearMissingFromTheListFails() {
    assertThrows(IOException.class, () -> check(2024, BEA));
  }

  @Test void responseWithoutYearsFails() {
    assertThrows(IOException.class,
        () -> check(2025, tableId -> "{\"BEAAPI\":{\"Error\":{\"APIErrorCode\":\"3\"}}}"));
  }
}
