/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.adapter.askamerica;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The data-server connection waits at least as long as a query is allowed to run. */
@Tag("unit")
class PgwireGovDataConnectorReadBoundTest {

  @Test void aReadOutlastsTheQueryTimeBound() {
    assertTrue(PgwireGovDataConnector.dataReadTimeoutSeconds(180) > 180);
    assertEquals(210, PgwireGovDataConnector.dataReadTimeoutSeconds(180));
  }

  @Test void aDisabledQueryBoundDisablesTheReadBound() {
    assertEquals(0, PgwireGovDataConnector.dataReadTimeoutSeconds(0));
  }

  @Test void theBoundIsAppliedToTheConnectionInMilliseconds() throws Exception {
    AtomicInteger millis = new AtomicInteger(-1);
    Connection c = (Connection) Proxy.newProxyInstance(getClass().getClassLoader(),
        new Class<?>[] {Connection.class}, (proxy, method, args) -> {
          if ("setNetworkTimeout".equals(method.getName())) {
            millis.set((Integer) args[1]);
          }
          return null;
        });
    PgwireGovDataConnector.boundDataReads(c, 180);
    assertEquals(210_000, millis.get());
  }

  @Test void theServerStatementTimeoutIsTheQueryBound() {
    assertEquals(180_000L, PgwireGovDataConnector.statementTimeoutMillis(180));
    assertEquals(0L, PgwireGovDataConnector.statementTimeoutMillis(0));
  }

  @Test void theBoundIsSetOnTheServerSession() throws Exception {
    AtomicReference<String> sql = new AtomicReference<>();
    Statement st = (Statement) Proxy.newProxyInstance(getClass().getClassLoader(),
        new Class<?>[] {Statement.class}, (proxy, method, args) -> {
          if ("execute".equals(method.getName())) {
            sql.set((String) args[0]);
            return false;
          }
          return null;
        });
    Connection c = (Connection) Proxy.newProxyInstance(getClass().getClassLoader(),
        new Class<?>[] {Connection.class},
        (proxy, method, args) -> "createStatement".equals(method.getName()) ? st : null);
    PgwireGovDataConnector.boundStatements(c, 180);
    assertEquals("SET statement_timeout = 180000", sql.get());
  }
}
