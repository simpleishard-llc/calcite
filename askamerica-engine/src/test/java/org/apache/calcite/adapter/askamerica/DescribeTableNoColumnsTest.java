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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** describe_table explains an empty column list instead of returning it. */
@Tag("unit")
class DescribeTableNoColumnsTest {

  @Test void catalogDeclaresATableAndNotAMisspelling() {
    assertTrue(Catalog.declares("econ", "social_security_trust_fund_operations"));
    assertFalse(Catalog.declares("econ", "social_security_trust_fund_operation"));
    assertFalse(Catalog.declares("no_such_schema", "social_security_trust_fund_operations"));
  }

  @Test void declaredTableNamesTheMissingMetadataAndTheOutOfDateServer() {
    String notice = "AskAmerica 0.128.8 is out of date.";
    String message = McpServer.noColumnsMessage(
        "econ", "social_security_trust_fund_operations", true, notice);
    assertTrue(message.contains("lists no columns for econ.social_security_trust_fund_operations"),
        message);
    assertTrue(message.contains(notice), message);
    assertTrue(message.contains(
        "SELECT * FROM econ.social_security_trust_fund_operations FETCH FIRST 1 ROWS ONLY"),
        message);
  }

  @Test void declaredTableOnACurrentServerClaimsNoStaleness() {
    String message = McpServer.noColumnsMessage("econ", "x", true, null);
    assertFalse(message.contains("out of date"), message);
    assertFalse(message.contains("null"), message);
  }

  @Test void undeclaredTableIsReportedAsUnknown() {
    String message = McpServer.noColumnsMessage("econ", "nope", false, null);
    assertTrue(message.startsWith("No table or view named econ.nope."), message);
  }
}
