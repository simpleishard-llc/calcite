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
package org.apache.calcite.adapter.govdata.officials;

import org.apache.calcite.adapter.file.etl.PipelineClock;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests when the Dataverse dataset API is asked and what a refusal leaves behind. */
@Tag("unit")
class DataverseVersionedFileTest {

  private static final LocalDate DAY = LocalDate.of(2027, 1, 1);

  private final Map<String, byte[]> cache = new HashMap<String, byte[]>();
  private int metadataRequests;
  private int fileRequests;
  private String version = "1";
  private DataverseVersionedFile.Unavailable refusal;

  private final RawCache rawCache = new RawCache() {
    @Override public InputStream openStream(String url) throws IOException {
      throw new IOException("unused");
    }

    @Override public InputStream openStream(String key, ContentSupplier onMiss)
        throws IOException {
      if (!cache.containsKey(key)) {
        try (InputStream in = onMiss.open()) {
          byte[] b = new byte[64];
          int n = in.read(b);
          cache.put(key, new String(b, 0, n, StandardCharsets.UTF_8)
              .getBytes(StandardCharsets.UTF_8));
        }
      }
      return new ByteArrayInputStream(cache.get(key));
    }

    @Override public InputStream openStored(String key) {
      return cache.containsKey(key) ? new ByteArrayInputStream(cache.get(key)) : null;
    }

    @Override public void store(String key, byte[] content) {
      cache.put(key, content);
    }

    @Override public boolean isEnabled() {
      return true;
    }
  };

  private final DataverseVersionedFile.Transport transport =
      new DataverseVersionedFile.Transport() {
        @Override public byte[] metadata(String url) throws IOException {
          metadataRequests++;
          if (refusal != null) {
            throw refusal;
          }
          return version.getBytes(StandardCharsets.UTF_8);
        }

        @Override public InputStream file(String url) {
          fileRequests++;
          return new ByteArrayInputStream(url.getBytes(StandardCharsets.UTF_8));
        }
      };

  private static final DataverseVersionedFile.Selector SELECTOR =
      new DataverseVersionedFile.Selector() {
        @Override public String fileUrl(String json) {
          return "file/" + json;
        }

        @Override public String release(String json) {
          return "v" + json;
        }
      };

  @BeforeEach void setUp() {
    PipelineClock.setOverrideForTest(DAY);
    DataverseVersionedFile.resetRefusalForTest();
  }

  @AfterEach void tearDown() {
    PipelineClock.setOverrideForTest(null);
    DataverseVersionedFile.resetRefusalForTest();
  }

  private DataverseVersionedFile.Content read(LocalDate day) throws IOException {
    PipelineClock.setOverrideForTest(day);
    DataverseVersionedFile.resetRefusalForTest();
    return DataverseVersionedFile.read("t", "dataset", SELECTOR, rawCache, transport);
  }

  private static DataverseVersionedFile.Unavailable refused(long retryAfter) {
    return new DataverseVersionedFile.Unavailable("HTTP 429", retryAfter, null);
  }

  @Test void asksOnlyWhenTheCheckIsDue() throws Exception {
    read(DAY);
    assertEquals("v1", read(DAY.plusDays(20)).release);
    assertEquals(1, metadataRequests);
    version = "2";
    assertEquals("v2", read(DAY.plusDays(21)).release);
    assertEquals(2, metadataRequests);
    assertEquals(2, fileRequests);
  }

  @Test void refusalKeepsTheStoredCopyAndAsksAgainTheNextDay() throws Exception {
    read(DAY);
    refusal = refused(0);
    assertEquals("v1", read(DAY.plusDays(21)).release);
    assertEquals("v1", read(DAY.plusDays(21)).release);
    assertEquals(2, metadataRequests);
    assertEquals("v1", read(DAY.plusDays(22)).release);
    assertEquals(3, metadataRequests);
    assertEquals(1, fileRequests);
  }

  @Test void retryAfterLongerThanADayIsHonoured() throws Exception {
    read(DAY);
    refusal = refused(3 * 86_400L);
    read(DAY.plusDays(21));
    read(DAY.plusDays(23));
    assertEquals(2, metadataRequests);
    read(DAY.plusDays(24));
    assertEquals(3, metadataRequests);
  }

  @Test void failsOnceUncheckedForTooLong() throws Exception {
    read(DAY);
    refusal = refused(0);
    assertEquals("v1", read(DAY.plusDays(90)).release);
    IOException e = assertThrows(IOException.class, () -> read(DAY.plusDays(91)));
    assertTrue(e.getMessage().contains("unchecked since 2027-01-01"), e.getMessage());
  }

  @Test void refusalWithNoStoredCopyFailsAndIsNotRepeatedInTheRun() {
    refusal = refused(0);
    assertThrows(IOException.class,
        () -> DataverseVersionedFile.read("a", "dataset", SELECTOR, rawCache, transport));
    assertThrows(IOException.class,
        () -> DataverseVersionedFile.read("b", "dataset", SELECTOR, rawCache, transport));
    assertEquals(1, metadataRequests);
  }

  @Test void onlyNotNowStatusesAreRefusals() {
    assertTrue(DataverseVersionedFile.isRefusal(429));
    assertTrue(DataverseVersionedFile.isRefusal(503));
    assertTrue(!DataverseVersionedFile.isRefusal(404));
    assertEquals(120L, DataverseVersionedFile.retryAfter("120"));
    assertEquals(0L, DataverseVersionedFile.retryAfter(null));
  }
}
