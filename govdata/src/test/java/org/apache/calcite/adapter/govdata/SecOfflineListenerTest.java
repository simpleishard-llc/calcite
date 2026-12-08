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
package org.apache.calcite.adapter.govdata;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** A unit-test JVM cannot reach sec.gov, and its cool-down marker is private to the build. */
@Tag("unit")
class SecOfflineListenerTest {

  @Test void secGovConnectionsAreRefused() throws Exception {
    assumeTrue(Boolean.getBoolean(SecOfflineListener.PROPERTY));
    for (String url : new String[] {"https://data.sec.gov/submissions/CIK0000000001.json",
        "https://www.sec.gov/files/company_tickers.json"}) {
      HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
      // HttpsURLConnection wraps the selector's exception, keeping its message
      RuntimeException e = assertThrows(RuntimeException.class, conn::getResponseCode);
      assertTrue(e.getMessage().contains("unit tests make no sec.gov requests"), e.getMessage());
    }
  }

  @Test void temporaryDirectoryHoldingTheCooldownMarkerIsPrivateToTheBuild() {
    assumeTrue(Boolean.getBoolean(SecOfflineListener.PROPERTY));
    // CrossProcessRateLimiter keeps the host cool-down marker in java.io.tmpdir
    String tmp = System.getProperty("java.io.tmpdir");
    assertTrue(Paths.get(tmp).endsWith(Paths.get("test-tmp", "test-jvm")), tmp);
  }
}
