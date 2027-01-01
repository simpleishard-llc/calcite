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
package org.apache.calcite.adapter.govdata.ref;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Pins the accent folding of the bridge's name macros: a name compares the same written with or
 * without its Latin accents, and a name in any other script keeps its letters.
 */
@Tag("unit")
class EntityBridgeNameFoldTest {

  private static String apply(Connection conn, String macro, String value) throws SQLException {
    try (PreparedStatement stmt = conn.prepareStatement("SELECT " + macro + "(?)")) {
      stmt.setString(1, value);
      try (ResultSet rs = stmt.executeQuery()) {
        rs.next();
        return rs.getString(1);
      }
    }
  }

  private static Connection open() throws Exception {
    Class.forName("org.duckdb.DuckDBDriver");
    Connection conn = DriverManager.getConnection("jdbc:duckdb:");
    EntityBridgeListener.createMacros(conn);
    return conn;
  }

  @Test void accentedLatinLettersFoldComposedOrDecomposed() throws Exception {
    try (Connection conn = open()) {
      assertEquals("societe generale sa",
          apply(conn, "norm_org_name", "Soci\u00e9t\u00e9 G\u00e9n\u00e9rale SA"));
      assertEquals("societe generale",
          apply(conn, "norm_org_name", "Socie\u0301te\u0301 Ge\u0301ne\u0301rale"));
      assertEquals("obb", apply(conn, "norm_org_name", "\u00d6BB"));
      assertEquals("orsted a/s", apply(conn, "norm_org_name", "\u00d8rsted A/S"));
      assertEquals("strasse gmbh", apply(conn, "norm_org_name", "Stra\u00dfe GmbH"));
      assertEquals("aeoeijth",
          apply(conn, "norm_org_name", "\u00c6\u0152\u0132\u00de"));
    }
  }

  @Test void otherScriptsKeepTheirLetters() throws Exception {
    try (Connection conn = open()) {
      String toyota = "\u30c8\u30e8\u30bf";
      String gazprom = "\u0433\u0430\u0437\u043f\u0440\u043e\u043c";
      assertEquals(toyota, apply(conn, "norm_org_name", toyota + " Inc"));
      assertEquals(gazprom,
          apply(conn, "norm_org_name", "\u0413\u0430\u0437\u043f\u0440\u043e\u043c"));
      assertNotEquals(apply(conn, "norm_org_name", toyota),
          apply(conn, "norm_org_name", gazprom));
    }
  }

  @Test void accentedAndPlainSpellingsMatchInBothNormalizations() throws Exception {
    try (Connection conn = open()) {
      for (String macro : new String[] {"norm_org_name", "sec_cik_norm_name"}) {
        assertEquals(apply(conn, macro, "Scitech Produtos Medicos SA"),
            apply(conn, macro, "Scitech Produtos M\u00e9dicos SA."));
        assertEquals(apply(conn, macro, "SANITAIRE MEGANTIC INC"),
            apply(conn, macro, "Sanitaire M\u00e9gantic Inc."));
      }
      assertEquals("medicos unidos", apply(conn, "org_word_key", "medicos unidos"));
    }
  }
}
