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

import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.PartitionChangeDetector;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link IdeaChildCountChangeDetector}. */
@Tag("unit")
class IdeaChildCountChangeDetectorTest {

  private static final String URL_2024 = "https://data.ed.gov/a/bchildcountlea2024-25.csv";

  private static final IdeaChildCountChangeDetector DETECTOR = new IdeaChildCountChangeDetector();

  private static final IdeaChildCountChangeDetector.Source CATALOG = () -> {
    Map<Integer, String> urls = new LinkedHashMap<Integer, String>();
    urls.put(2022, "https://data.ed.gov/a/bchildcountlea2022-23.csv");
    urls.put(2024, URL_2024);
    return urls;
  };

  private static PartitionChangeDetector.Request request(final int schoolYear,
      final boolean reloading, final String storedFile) {
    return new PartitionChangeDetector.Request() {
      @Override public EtlPipelineConfig config() {
        return null;
      }

      @Override public int year() {
        return schoolYear + 2;
      }

      @Override public List<Map<String, String>> units() {
        return Collections.singletonList(
            Collections.singletonMap("effective_year", String.valueOf(schoolYear)));
      }

      @Override public boolean reloading() {
        return reloading;
      }

      @Override public String token(String name) {
        return storedFile;
      }

      @Override public List<Map<String, Object>> storedRows(List<String> columns) {
        throw new AssertionError("the detector reads no stored rows");
      }
    };
  }

  @Test void yearNewerThanTheCatalogIsUnpublished() throws IOException {
    assertTrue(DETECTOR.check(request(2025, true, null), CATALOG).isUnpublished());
    assertTrue(DETECTOR.check(request(2025, false, null), CATALOG).isUnpublished());
  }

  @Test void olderYearMissingFromTheCatalogFails() {
    assertThrows(IOException.class,
        () -> DETECTOR.check(request(2023, true, null), CATALOG));
  }

  @Test void sameFileIsUnchanged() throws IOException {
    assertTrue(DETECTOR.check(request(2024, false, URL_2024), CATALOG).isUnchanged());
  }

  @Test void differentFileIsChangedAndRecorded() throws IOException {
    PartitionChangeDetector.Result result =
        DETECTOR.check(request(2024, false, "https://data.ed.gov/b/old.csv"), CATALOG);
    assertFalse(result.isUnchanged());
    assertFalse(result.isUnpublished());
    assertEquals(URL_2024, result.getTokens().get("file"));
  }

  @Test void reloadOfAPublishedYearRecordsTheFile() throws IOException {
    PartitionChangeDetector.Result result =
        DETECTOR.check(request(2024, true, URL_2024), CATALOG);
    assertFalse(result.isUnchanged());
    assertEquals(URL_2024, result.getTokens().get("file"));
  }
}
