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
package org.apache.calcite.adapter.file.etl;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which failures {@link FailedUnitRetry} fetches again, and how many. */
@Tag("unit")
public class FailedUnitRetryTest {

  private static boolean isTransient(Throwable failure) {
    return HttpSource.isTransientFailure(failure, null);
  }

  private static Exception wrapped(String message) {
    return new RuntimeException("Paginated fetch failed at offset=0", new IOException(message));
  }

  @Test void serverErrorsAndThrottlingAreTransient() {
    for (String status : new String[] {"408", "429", "500", "502", "503", "504", "524"}) {
      assertTrue(isTransient(wrapped("HTTP " + status + ": upstream")), status);
    }
  }

  @Test void otherStatusesAreNotTransientWhateverTheBodySays() {
    for (String status : new String[] {"400", "401", "403", "404"}) {
      assertFalse(isTransient(wrapped("HTTP " + status + ": Connection reset")), status);
    }
  }

  @Test void transportFaultsAreTransient() {
    assertTrue(isTransient(new java.net.SocketTimeoutException("Read timed out")));
    assertTrue(isTransient(wrapped("Connection reset")));
    assertTrue(
        isTransient(
            new UncheckedIOException("Error reading CSV",
                new IOException("fixed content-length: 10, bytes received: 4"))));
  }

  @Test void aFailureThatIsNotTransportIsNotTransient() {
    assertFalse(isTransient(new IllegalStateException("missing column")));
    assertFalse(isTransient(new SourceExhaustedException("quota", new IOException("HTTP 503"))));
  }

  @Test void theLimitIsFivePercentWithAFloorOfThree() {
    assertEquals(3, FailedUnitRetry.limit(1));
    assertEquals(3, FailedUnitRetry.limit(60));
    assertEquals(26, FailedUnitRetry.limit(520));
  }
}
