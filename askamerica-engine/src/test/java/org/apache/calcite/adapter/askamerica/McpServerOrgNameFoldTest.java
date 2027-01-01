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

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins the lookup-side name normalization: Latin accents fold as they do in
 * {@code entity_org_bridge.source_name_normalized}, and other scripts keep their letters.
 */
@Tag("unit")
class McpServerOrgNameFoldTest {

  @Test void accentedLatinLettersFold() {
    assertEquals("nestle", McpServer.normalizeOrgName("Nestl\u00e9"));
    assertEquals("societe generale sa",
        McpServer.normalizeOrgName("Soci\u00e9t\u00e9 G\u00e9n\u00e9rale SA"));
    assertEquals("societe", McpServer.normalizeOrgName("Socie\u0301te\u0301"));
    assertEquals("obb ag", McpServer.normalizeOrgName("\u00d6BB AG"));
    assertEquals("orsted", McpServer.normalizeOrgName("\u00d8rsted"));
    assertEquals("strasse gmbh", McpServer.normalizeOrgName("Stra\u00dfe GmbH"));
  }

  @Test void otherScriptsKeepTheirLetters() {
    String toyota = "\u30c8\u30e8\u30bf";
    assertEquals(toyota, McpServer.normalizeOrgName(toyota + " Inc"));
    assertEquals("\u0433\u0430\u0437\u043f\u0440\u043e\u043c pjsc",
        McpServer.normalizeOrgName("\u0413\u0430\u0437\u043f\u0440\u043e\u043c PJSC"));
    // A Latin suffix glued to another script is part of the word, not a suffix.
    assertEquals("\u0433\u0430\u0437ag", McpServer.normalizeOrgName("\u0413\u0430\u0437ag"));
    // Vowel signs are marks, not punctuation.
    assertEquals("\u091f\u093e\u091f\u093e",
        McpServer.normalizeOrgName("\u091f\u093e\u091f\u093e"));
  }

  @Test void onlyLegalFormEndingsAreRemoved() {
    assertEquals("apple", McpServer.normalizeOrgName("The Apple, Inc."));
    assertEquals("apple trust", McpServer.normalizeOrgName("Apple Trust"));
    assertEquals("blackstone group", McpServer.normalizeOrgName("Blackstone Group L.P."));
    assertEquals("bank of america na", McpServer.normalizeOrgName("Bank of America, N.A."));
    assertEquals("bank of america na",
        McpServer.normalizeOrgName("Bank of America, National Association"));
  }
}
