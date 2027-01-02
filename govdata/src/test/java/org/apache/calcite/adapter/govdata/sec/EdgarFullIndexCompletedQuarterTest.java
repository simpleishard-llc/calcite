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
import java.nio.file.attribute.FileTime;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A completed quarter's cached index is reused only when it was written after sec.gov finished
 * the quarter.
 */
@Tag("unit")
public class EdgarFullIndexCompletedQuarterTest {

  /** Loads 2026, whose four quarters are all complete on this date. */
  private static final LocalDate TODAY = LocalDate.of(2027, 2, 1);

  @TempDir
  Path cacheDir;

  private final List<String> downloaded = new ArrayList<String>();

  private static String index(String accession) {
    return "----------\n"
        + String.format("%-62s%-12s%-17s%-12s%s%n", "ACME CORP", "10-K", "320193",
            "2026-09-30", "edgar/data/320193/" + accession + ".txt");
  }

  private void cache(int quarter, String accession, LocalDate written) throws IOException {
    Path file = cacheDir.resolve("full-index/2026/QTR" + quarter + "/company.idx");
    Files.createDirectories(file.getParent());
    Files.write(file, index(accession).getBytes(StandardCharsets.UTF_8));
    Files.setLastModifiedTime(file,
        FileTime.from(written.atStartOfDay(ZoneOffset.UTC).toInstant()));
  }

  private void cacheFinalQuarters(int... quarters) throws IOException {
    for (int quarter : quarters) {
      cache(quarter, "0000320193-26-00000" + quarter, LocalDate.of(2027, 1, 15));
    }
  }

  private EdgarFullIndexCache load(final String answer) {
    return new EdgarFullIndexCache(new LocalFileStorageProvider(), cacheDir.toString(),
        2026, 2026, null, TODAY, new EdgarFullIndexCache.IndexSource() {
          @Override public String download(String url) {
            downloaded.add(url);
            return answer;
          }
        });
  }

  @Test void copyTakenBeforeTheIndexWasFinalIsDownloadedOnceMore() throws IOException {
    cacheFinalQuarters(1, 2, 4);
    // The quarter ends September 30; the index is final from October 8.
    cache(3, "0000320193-26-000010", LocalDate.of(2026, 10, 7));

    EdgarFullIndexCache first = load(index("0000320193-26-000011"));
    assertEquals(
        Arrays.asList("https://www.sec.gov/Archives/edgar/full-index/2026/QTR3/company.idx"),
        downloaded);
    assertEquals(true, first.getAllAccessions(2026, null).contains("0000320193-26-000011"));

    downloaded.clear();
    load(index("0000320193-26-000012"));
    assertEquals(new ArrayList<String>(), downloaded);
  }

  @Test void copyTakenOnceTheIndexWasFinalIsReused() throws IOException {
    cacheFinalQuarters(1, 2, 4);
    cache(3, "0000320193-26-000010", LocalDate.of(2026, 10, 8));

    EdgarFullIndexCache loaded = load(index("0000320193-26-000011"));
    assertEquals(new ArrayList<String>(), downloaded);
    assertEquals(true, loaded.getAllAccessions(2026, null).contains("0000320193-26-000010"));
  }

  @Test void earlyCopyIsNotUsedWhenTheIndexIsGone() throws IOException {
    cacheFinalQuarters(1, 2, 4);
    cache(3, "0000320193-26-000010", LocalDate.of(2026, 9, 28));

    assertThrows(EdgarIndexUnavailableException.class, () -> load(null));
  }
}
