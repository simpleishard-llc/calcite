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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A data server whose boolean TRUE does not read back as true is not served from. */
@Tag("unit")
class PgwireGovDataConnectorBooleanProbeTest {

  @Test void aTrueThatReadsBackTrueIsAccepted() throws SQLException {
    assertTrue(PgwireGovDataConnector.readsBooleanTrue(server(true, true)));
  }

  @Test void aTrueThatReadsBackFalseIsDetected() throws SQLException {
    assertFalse(PgwireGovDataConnector.readsBooleanTrue(server(true, false)));
  }

  @Test void aProbeWithNoRowIsAnError() {
    assertThrows(SQLException.class,
        () -> PgwireGovDataConnector.readsBooleanTrue(server(false, false)));
  }

  @Test void theRefusalNamesTheServerAndTheEffect() {
    String message = PgwireGovDataConnector.booleanEncodingMessage("127.0.0.1", 45533);
    assertTrue(message.contains("127.0.0.1:45533"), message);
    assertTrue(message.contains("reads as false"), message);
  }

  private static Connection server(boolean hasRow, boolean value) {
    ResultSet rs = stub(ResultSet.class, "next", hasRow, "getBoolean", value);
    Statement st = stub(Statement.class, "executeQuery", rs, null, null);
    return stub(Connection.class, "createStatement", st, null, null);
  }

  private static <T> T stub(Class<T> type, String first, Object firstResult, String second,
      Object secondResult) {
    return type.cast(
        Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
            (proxy, method, args) -> {
              if (method.getName().equals(first)) {
                return firstResult;
              }
              if (method.getName().equals(second)) {
                return secondResult;
              }
              if (method.getName().equals("close")) {
                return null;
              }
              throw new UnsupportedOperationException(method.getName());
            }));
  }
}
