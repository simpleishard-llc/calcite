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
package org.apache.calcite.adapter.govdata.sec;

import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * sec.gov answers 403 for an archive file that does not exist, which includes the index of a
 * quarter that has no filing day yet. The same status is what a block looks like.
 */
@Tag("unit")
public class EdgarFullIndexUnpublishedQuarterTest {

  @TempDir
  Path cacheDir;

  private static EdgarFullIndexCache.IndexSource status(final int status) {
    return new EdgarFullIndexCache.IndexSource() {
      @Override public String download(String url) throws IOException {
        throw new EdgarFullIndexCache.IndexHttpException(status, url);
      }
    };
  }

  private EdgarFullIndexCache load(int year, LocalDate today, int status) {
    return new EdgarFullIndexCache(new LocalFileStorageProvider(), cacheDir.toString(),
        year, year, null, today, status(status));
  }

  @Test void newlyOpenedQuarterWithoutAnIndexLoadsEmpty() {
    EdgarFullIndexCache first = load(2027, LocalDate.of(2027, 1, 1), 403);
    assertEquals(0, first.getAllAccessions(2027, null).size());

    EdgarFullIndexCache last = load(2027, LocalDate.of(2027, 1, 7), 403);
    assertEquals(0, last.getAllAccessions(2027, null).size());
  }

  @Test void forbiddenAfterTheGracePeriodFails() {
    assertThrows(EdgarIndexUnavailableException.class,
        () -> load(2027, LocalDate.of(2027, 1, 8), 403));
  }

  @Test void forbiddenForACompletedQuarterFails() {
    // 2026Q4 is not the current quarter and has no cached copy.
    assertThrows(EdgarIndexUnavailableException.class,
        () -> load(2026, LocalDate.of(2027, 1, 1), 403));
  }

  @Test void forbiddenForAQuarterAlreadyDownloadedFails() throws IOException {
    Path index = cacheDir.resolve("full-index/2027/QTR1/company.idx");
    Files.createDirectories(index.getParent());
    Files.write(index, "----------\n".getBytes(StandardCharsets.UTF_8));

    assertThrows(EdgarIndexUnavailableException.class,
        () -> load(2027, LocalDate.of(2027, 1, 5), 403));
  }

  @Test void otherStatusesFailInsideTheGracePeriod() {
    assertThrows(EdgarIndexUnavailableException.class,
        () -> load(2027, LocalDate.of(2027, 1, 1), 500));
  }
}
