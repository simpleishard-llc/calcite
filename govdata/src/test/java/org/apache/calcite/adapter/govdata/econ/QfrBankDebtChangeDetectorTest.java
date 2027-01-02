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
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link QfrBankDebtChangeDetector}. */
@Tag("unit")
class QfrBankDebtChangeDetectorTest {

  private static final String INDEX = "<a href=\"https://www2.census.gov/econ/qfr/xls/qfr24q4f.xlsx\">x</a>"
      + "<a href=\"https://www2.census.gov/econ/qfr/xls/qfr26q2f.xlsx\">x</a>"
      + "<a href=\"https://www2.census.gov/econ/qfr/xls/qfr26q1f.xlsx\">x</a>";

  private static final String FILES_2026 = "qfr26q1f.xlsx,qfr26q2f.xlsx";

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

  private static PartitionChangeDetector.Result check(int year, boolean reloading, String token,
      String index) throws IOException {
    return new QfrBankDebtChangeDetector().check(
        request(year, Collections.<String, String>emptyMap(), reloading, token), () -> index);
  }

  @Test void yearNewerThanTheIndexIsUnpublished() throws IOException {
    assertTrue(check(2027, true, null, INDEX).isUnpublished());
    assertTrue(check(2027, false, null, INDEX).isUnpublished());
  }

  @Test void sameWorkbooksAreUnchanged() throws IOException {
    assertTrue(check(2026, false, FILES_2026, INDEX).isUnchanged());
  }

  @Test void newWorkbookOrReloadIsChanged() throws IOException {
    assertFalse(check(2026, false, "qfr26q1f.xlsx", INDEX).isUnchanged());
    assertFalse(check(2026, true, FILES_2026, INDEX).isUnchanged());
  }

  @Test void olderYearMissingFromTheIndexFails() {
    assertThrows(IOException.class, () -> check(2025, true, null, INDEX));
  }

  @Test void indexWithoutLinksFails() {
    assertThrows(IOException.class, () -> check(2027, true, null, "<html></html>"));
  }
}
