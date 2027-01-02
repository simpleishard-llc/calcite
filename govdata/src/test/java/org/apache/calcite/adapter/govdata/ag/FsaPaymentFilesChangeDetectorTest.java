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
package org.apache.calcite.adapter.govdata.ag;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.PartitionChangeDetector;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link FsaPaymentFilesChangeDetector}. */
@Tag("unit")
class FsaPaymentFilesChangeDetectorTest {

  private static final String PAGE = "<h2>2025</h2><a href=\"/b.xlsx\">b</a>"
      + "<a href=\"/a.xlsx\">a</a><h2>2024</h2><a href=\"/old.xlsx\">old</a>";

  private static final FsaPaymentFilesChangeDetector DETECTOR =
      new FsaPaymentFilesChangeDetector();

  private static PartitionChangeDetector.Result check(int disbursementYear, String page,
      final boolean reloading, final String stored) throws IOException {
    final Map<String, String> unit = new LinkedHashMap<String, String>();
    unit.put("year", String.valueOf(disbursementYear + 1));
    unit.put("effective_year", String.valueOf(disbursementYear));
    PartitionChangeDetector.Request request = new PartitionChangeDetector.Request() {
      @Override public EtlPipelineConfig config() {
        return null;
      }

      @Override public int year() {
        return Integer.parseInt(unit.get("year"));
      }

      @Override public List<Map<String, String>> units() {
        return Collections.singletonList(unit);
      }

      @Override public boolean reloading() {
        return reloading;
      }

      @Override public String token(String name) {
        return stored;
      }

      @Override public List<Map<String, Object>> storedRows(List<String> columns) {
        throw new UnsupportedOperationException();
      }
    };
    return DETECTOR.check(request, () -> page);
  }

  @Test void yearNewerThanThePageIsUnpublished() throws IOException {
    assertTrue(check(2026, PAGE, true, null).isUnpublished());
  }

  @Test void missingOlderYearFails() {
    assertThrows(IOException.class, () -> check(2019, PAGE, true, null));
  }

  @Test void pageWithoutYearHeadingsFails() {
    assertThrows(IOException.class, () -> check(2026, "<h2>Access denied</h2>", true, null));
  }

  @Test void sameFilesAreUnchanged() throws IOException {
    assertTrue(check(2025, PAGE, false, "/a.xlsx\n/b.xlsx").isUnchanged());
  }

  @Test void differentFilesAreChanged() throws IOException {
    PartitionChangeDetector.Result result = check(2025, PAGE, false, "/a.xlsx");
    assertFalse(result.isUnchanged());
    assertFalse(result.isUnpublished());
  }

  @Test void reloadReadsEvenWhenTheFilesMatch() throws IOException {
    assertFalse(check(2025, PAGE, true, "/a.xlsx\n/b.xlsx").isUnchanged());
  }
}
