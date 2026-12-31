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
package org.apache.calcite.adapter.govdata.ref;

import org.apache.calcite.adapter.file.etl.HttpSourceConfig;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** OpenFIGI is asked in its own symbology and answers are filed under the SEC ticker. */
@Tag("unit")
class FigiDataProviderTest {

  @Test void translatesDashedSecTickers() {
    assertEquals("AAPL", FigiDataProvider.openFigiSymbol("AAPL"));
    assertEquals("BRK/B", FigiDataProvider.openFigiSymbol("BRK-B"));
    assertEquals("MKC/V", FigiDataProvider.openFigiSymbol("MKC-V"));
    assertEquals("AAC/WS", FigiDataProvider.openFigiSymbol("AAC-WT"));
    assertEquals("NE/WS/A", FigiDataProvider.openFigiSymbol("NE-WTA"));
    assertEquals("AAC/U", FigiDataProvider.openFigiSymbol("AAC-UN"));
    assertEquals("AIIA-R", FigiDataProvider.openFigiSymbol("AIIA-RI"));
    assertEquals("KBR-W", FigiDataProvider.openFigiSymbol("KBR-WI"));
  }

  @Test void preferredSeriesHaveNoSymbol() {
    assertNull(FigiDataProvider.openFigiSymbol("TY-P"));
    assertNull(FigiDataProvider.openFigiSymbol("BAC-PB"));
    assertEquals(Arrays.asList("BAC", "BRK-B"),
        FigiDataProvider.requestableTickers(Arrays.asList("BAC", "BAC-PB", "BRK-B")));
  }

  @Test void unknownSuffixIsAnError() {
    assertThrows(IllegalArgumentException.class,
        () -> FigiDataProvider.openFigiSymbol("ABC-XYZ"));
  }

  @Test void requestUsesOpenFigiSymbolAndRecordsKeepSecTicker() throws Exception {
    List<String> batch = Arrays.asList("ZZZZ", "BRK-B");
    assertEquals("[{\"idType\":\"TICKER\",\"idValue\":\"ZZZZ\"},"
        + "{\"idType\":\"TICKER\",\"idValue\":\"BRK/B\"}]",
        FigiDataProvider.requestJson(batch));
    List<Map<String, Object>> records = FigiDataProvider.parseResponse(
        "[{\"warning\":\"No identifier found.\"},"
            + "{\"data\":[{\"figi\":\"BBG000DWG505\",\"ticker\":\"BRK/B\","
            + "\"securityDescription\":\"BRK/B\"}]}]", batch);
    assertEquals(1, records.size());
    assertEquals("BRK-B", records.get(0).get("ticker"));
    assertEquals("BRK/B", records.get(0).get("securityDescription"));
  }

  @Test void unansweredBatchIsAnError() {
    assertThrows(IOException.class,
        () -> FigiDataProvider.parseResponse("{\"error\":\"x\"}", Arrays.asList("AAPL")));
    assertThrows(IOException.class,
        () -> FigiDataProvider.parseResponse("[]", Arrays.asList("AAPL")));
  }

  @Test void retryableStatusIsRetriedThenSucceeds() throws Exception {
    Deque<FigiDataProvider.Response> answers = new ArrayDeque<>(Arrays.asList(
        new FigiDataProvider.Response(503, null), new FigiDataProvider.Response(429, null),
        new FigiDataProvider.Response(200, "[]")));
    List<Long> waits = new ArrayList<>();
    assertEquals("[]", FigiDataProvider.postWithRetries(answers::remove,
        HttpSourceConfig.RateLimitConfig.defaults(), waits::add));
    assertEquals(Arrays.asList(1000L, 65000L), waits);
  }

  @Test void exhaustedOrUnretryableStatusFailsTheFetch() {
    List<Long> waits = new ArrayList<>();
    assertThrows(IOException.class, () -> FigiDataProvider.postWithRetries(
        () -> new FigiDataProvider.Response(503, null),
        HttpSourceConfig.RateLimitConfig.defaults(), waits::add));
    assertEquals(Arrays.asList(1000L, 2000L, 4000L), waits);
    assertThrows(IOException.class, () -> FigiDataProvider.postWithRetries(
        () -> new FigiDataProvider.Response(400, null),
        HttpSourceConfig.RateLimitConfig.defaults(), waits::add));
    assertEquals(3, waits.size());
  }
}
