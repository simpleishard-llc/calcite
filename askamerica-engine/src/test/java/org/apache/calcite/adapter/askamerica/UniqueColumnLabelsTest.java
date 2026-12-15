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
package org.apache.calcite.adapter.askamerica;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.ResultSetMetaData;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/** Columns that share a label must stay separate columns in a query result. */
class UniqueColumnLabelsTest {
  private static ResultSetMetaData meta(String... labels) {
    return (ResultSetMetaData) Proxy.newProxyInstance(
        UniqueColumnLabelsTest.class.getClassLoader(),
        new Class<?>[] {ResultSetMetaData.class},
        (proxy, method, args) -> {
          if ("getColumnCount".equals(method.getName())) {
            return labels.length;
          }
          if ("getColumnLabel".equals(method.getName())) {
            return labels[(Integer) args[0] - 1];
          }
          throw new UnsupportedOperationException(method.getName());
        });
  }

  @Test void duplicateUnaliasedAggregatesGetDistinctNames() throws Exception {
    assertArrayEquals(new String[] {"?column?", "?column?_2", "?column?_3"},
        McpServer.uniqueColumnLabels(meta("?column?", "?column?", "?column?")));
  }

  @Test void distinctLabelsAreUnchanged() throws Exception {
    assertArrayEquals(new String[] {"year", "n"},
        McpServer.uniqueColumnLabels(meta("year", "n")));
  }

  @Test void suffixDoesNotCollideWithAnExistingLabel() throws Exception {
    assertArrayEquals(new String[] {"a", "a_2", "a_2_2"},
        McpServer.uniqueColumnLabels(meta("a", "a_2", "a_2")));
  }
}
