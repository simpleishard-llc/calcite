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

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stands in for the CIK-to-tickers lookup (company_tickers.json), which
 * {@link SecDataFetcher} fetches over its own connection rather than through a
 * {@code DocumentSource.LocalContentResolver}.
 */
final class TickerLookupStub {

  private TickerLookupStub() {
  }

  /** Seeds the lookup as freshly loaded and holding no tickers. */
  static void installEmpty() throws ReflectiveOperationException {
    set(new HashMap<String, List<String>>(), System.currentTimeMillis());
  }

  /** Returns the lookup to its never-loaded state. */
  static void clear() throws ReflectiveOperationException {
    set(null, 0L);
  }

  private static void set(Map<String, List<String>> cache, long loadedAt)
      throws ReflectiveOperationException {
    Field map = SecDataFetcher.class.getDeclaredField("cikToTickersCache");
    map.setAccessible(true);
    map.set(null, cache);
    Field time = SecDataFetcher.class.getDeclaredField("cikToTickersCacheTime");
    time.setAccessible(true);
    time.setLong(null, loadedAt);
  }
}
