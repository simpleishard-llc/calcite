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

import org.apache.calcite.adapter.govdata.housing.HmdaLoanLevelAggregateProvider.ResumableHttpStream;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** OPM answers 204 No Content for a list of a year it has published no file for. */
@Tag("unit")
class OpmUnpublishedYearTest {

  private HttpServer server;
  private String base;

  @BeforeEach void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/employment", exchange -> {
      exchange.sendResponseHeaders(204, -1);
      exchange.close();
    });
    server.start();
    base = "http://127.0.0.1:" + server.getAddress().getPort() + "/employment";
  }

  @AfterEach void stop() {
    server.stop(0);
  }

  @Test void listOfAnUnpublishedYearIsEmpty() throws Exception {
    assertTrue(OpmFederalWorkforceProvider.listFiles(base, "2027").isEmpty());
  }

  @Test void fileDownloadAnsweringNoContentFails() {
    assertThrows(ResumableHttpStream.NoContentException.class,
        () -> ResumableHttpStream.open("OPM", base, 1L));
  }
}
