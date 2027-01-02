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

import org.apache.calcite.adapter.file.etl.RetryableHttp.HttpStatusException;
import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * How {@link CensusApiClient} tells an unpublished ACS vintage from a failing server.
 */
@Tag("unit")
class CensusApiClientRetryTest {

  /** Scripted server: each URL gets the exception to throw, or null to answer. */
  private static final class ScriptedClient extends CensusApiClient {
    private final List<String> urls = new ArrayList<>();
    private Function<String, IOException> failure;

    ScriptedClient(Path dir, Function<String, IOException> failure) {
      super("test-api-key", dir.toString(), new ArrayList<Integer>(),
          new LocalFileStorageProvider(), 2025, 2025);
      this.failure = failure;
    }

    @Override protected long getRetryDelayMs() {
      return 0;
    }

    @Override JsonNode requestOnce(String url) throws IOException {
      urls.add(url);
      IOException e = failure.apply(url);
      if (e != null) {
        throw e;
      }
      String state = url.contains("state:06") ? "06" : "01";
      return new ObjectMapper().readTree("[[\"B01003_001E\",\"B25001_001E\",\"state\",\"place\"],"
          + "[\"10\",\"5\",\"" + state + "\",\"00100\"]]");
    }

    long count(String fragment) {
      return urls.stream().filter(u -> u.contains(fragment)).count();
    }
  }

  private static IOException status(int code) {
    return new HttpStatusException(code, "Census API request failed with code " + code);
  }

  @Test void unpublishedVintageFallsBackWithoutRetrying(@TempDir Path dir) throws IOException {
    ScriptedClient client =
        new ScriptedClient(dir, url -> url.contains("/2025/") ? status(404) : null);

    Map<String, int[]> result =
        client.getPlacePopulationHousing(2025, Arrays.asList("01", "06"));

    assertArrayEquals(new int[] {10, 5}, result.get("0100100"));
    assertEquals(1, client.count("/2025/"));
    assertEquals(1, client.count("/2024/"));
  }

  @Test void transientFailuresAreRetriedOnTheSameVintage(@TempDir Path dir) throws IOException {
    List<IOException> failures =
        new ArrayList<>(Arrays.asList(status(503), new SocketTimeoutException("Read timed out")));
    ScriptedClient client =
        new ScriptedClient(dir, url -> failures.isEmpty() ? null : failures.remove(0));

    client.getPlacePopulationHousing(2025, Arrays.asList("01", "06"));

    assertEquals(3, client.urls.size());
    assertEquals(3, client.count("/2025/"));
  }

  @Test void outageRaisesInsteadOfUsingAnOlderVintage(@TempDir Path dir) {
    ScriptedClient client = new ScriptedClient(dir, url -> status(503));

    IOException e =
        assertThrows(IOException.class, () -> client.getZctaPopulationHousing(2025));

    assertTrue(e.getMessage().startsWith("Census API unavailable after 6 attempts"),
        e.getMessage());
    assertEquals(6, client.urls.size());
    assertEquals(6, client.count("/2025/"));
  }

  @Test void failingNationwideRequestIsAskedStateByState(@TempDir Path dir) throws IOException {
    ScriptedClient client =
        new ScriptedClient(dir, url -> url.contains("state:*") ? status(503) : null);

    Map<String, int[]> result =
        client.getPlacePopulationHousing(2025, Arrays.asList("01", "06"));

    assertEquals(2, result.size());
    assertArrayEquals(new int[] {10, 5}, result.get("0600100"));
    assertEquals(8, client.count("/2025/"));
    assertEquals(8, client.urls.size());
  }

  @Test void otherClientErrorIsNeitherRetriedNorTreatedAsUnpublished(@TempDir Path dir) {
    ScriptedClient client = new ScriptedClient(dir, url -> status(400));

    assertThrows(HttpStatusException.class,
        () -> client.getPlacePopulationHousing(2025, Arrays.asList("01")));

    assertEquals(1, client.urls.size());
  }

  @Test void responseMissingARequestedColumnIsNotCached(@TempDir Path tempDir) {
    ScriptedClient client = new ScriptedClient(tempDir, url -> null);

    assertThrows(IOException.class, () -> client.getAcsData(2024, "B19013_001E", "state:*"));
    assertThrows(IOException.class, () -> client.getAcsData(2024, "B19013_001E", "state:*"));

    assertEquals(2, client.count("B19013_001E"));
  }

}
