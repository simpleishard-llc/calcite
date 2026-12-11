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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The entity bridge is a function of its input rows: reading the same rows in another order
 * gives the same raw name, the same person/business routing and the same fuzzy candidate.
 */
@Tag("unit")
class EntityBridgeDeterminismTest {

  private static void execute(Connection conn, String sql) throws SQLException {
    try (Statement st = conn.createStatement()) {
      st.execute(sql);
    }
  }

  private static List<String> query(Connection conn, String sql) throws SQLException {
    List<String> out = new ArrayList<String>();
    try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
      int n = rs.getMetaData().getColumnCount();
      while (rs.next()) {
        StringBuilder row = new StringBuilder();
        for (int i = 1; i <= n; i++) {
          row.append(i == 1 ? "" : "|").append(rs.getString(i));
        }
        out.add(row.toString());
      }
    }
    return out;
  }

  private static void table(Connection conn, String name, String columns, List<String> rows)
      throws SQLException {
    execute(conn, "CREATE OR REPLACE TABLE " + name + " (" + columns + ")");
    for (String row : rows) {
      execute(conn, "INSERT INTO " + name + " VALUES " + row);
    }
  }

  private static <T> List<T> reversed(List<T> rows) {
    List<T> out = new ArrayList<T>(rows);
    Collections.reverse(out);
    return out;
  }

  /** The registry entry writing {@code canonicalColumn}. */
  private static Object source(String registry, String canonicalColumn) throws Exception {
    Field list = EntityBridgeListener.class.getDeclaredField(registry);
    list.setAccessible(true);
    for (Object entry : (List<?>) list.get(null)) {
      Field column = entry.getClass().getDeclaredField("canonicalColumn");
      column.setAccessible(true);
      if (canonicalColumn.equals(column.get(entry))) {
        return entry;
      }
    }
    throw new AssertionError("no source " + canonicalColumn);
  }

  private static List<String> orgBridge(String canonicalColumn, String sourceColumns,
      List<String> sourceRows, List<String> gleifRows) throws Exception {
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:")) {
      EntityBridgeListener.createMacros(conn);
      table(conn, "gleif", "lei VARCHAR, legal_name VARCHAR, last_update VARCHAR", gleifRows);
      EntityBridgeListener.stageGleifFrom(conn, "gleif");
      execute(conn, "CREATE TABLE ein_hub (cik VARCHAR, irs_number VARCHAR)");
      execute(conn, "CREATE TABLE gleif_cik (lei VARCHAR, cik VARCHAR)");
      execute(conn, "CREATE TABLE all_org_mentions ("
          + "source_schema VARCHAR, source_table VARCHAR, source_column VARCHAR, "
          + "source_key VARCHAR, name_raw VARCHAR, name_norm VARCHAR, lei VARCHAR, "
          + "sec_cik VARCHAR, gleif_legal_name VARCHAR, match_method VARCHAR, "
          + "match_confidence VARCHAR, match_score DOUBLE, support_count BIGINT, "
          + "canonical_entity_id VARCHAR, canonical_column VARCHAR)");
      table(conn, "src", sourceColumns, sourceRows);
      EntityBridgeListener.matchOrgSource(conn, "src",
          (EntityBridgeListener.OrgSource) source("ORG_SOURCES", canonicalColumn));
      return query(conn, "SELECT source_key, name_raw, lei, match_method, match_confidence "
          + "FROM all_org_mentions ORDER BY ALL");
    }
  }

  @Test void aKeyWithSeveralNamesKeepsTheSameOne() throws Exception {
    List<String> rows = Arrays.asList(
        "('0001588238','Rice Energy Inc.')", "('0001588238','EQT RE, LLC')");
    List<String> gleif = Arrays.asList(
        "('LEI-EQT','EQT RE, LLC','2020')", "('LEI-RICE','Rice Energy Inc.','2020')");
    String columns = "reporting_person_cik VARCHAR, reporting_person_name VARCHAR";

    List<String> first = orgBridge("sec_reporting_person_cik", columns, rows, gleif);

    assertEquals(first,
        orgBridge("sec_reporting_person_cik", columns, reversed(rows), reversed(gleif)));
    assertEquals(Arrays.asList("0001588238|EQT RE, LLC|LEI-EQT|exact_normalized|high"), first);
  }

  @Test void rowsTiedOnTheOrderingColumnPickTheSameName() throws Exception {
    List<String> rows = Arrays.asList(
        "('7','Alpha Capital LLC','2025-Q4')", "('7','Beta Capital LLC','2025-Q4')",
        "('7','Zulu Capital LLC','2025-Q3')", "('7','Zzz Capital LLC',NULL)");
    String columns = "manager_cik VARCHAR, manager_name VARCHAR, report_period VARCHAR";
    List<String> gleif = Arrays.asList("('LEI-X','Unrelated Company','2020')");

    List<String> first = orgBridge("sec_manager_cik", columns, rows, gleif);

    assertEquals(first, orgBridge("sec_manager_cik", columns, reversed(rows), gleif));
    assertTrue(first.get(0).startsWith("7|Beta Capital LLC|"), first.toString());
  }

  @Test void eachSpellingIsRoutedByItsOwnShape() throws Exception {
    // "A FAMILY TREE" is person-shaped and "FAMILY TREE LLC" is not; both normalize alike.
    List<String> rows = Arrays.asList("('1','A FAMILY TREE')", "('2','FAMILY TREE LLC')");
    List<String> gleif = Arrays.asList(
        "('LEI-BUSINESS','Family Trees','2020')", "('LEI-PERSON','Familys Tree','2020')");
    String columns = "dot_number VARCHAR, carrier_name VARCHAR";

    List<String> first = orgBridge("fmcsa_dot_number", columns, rows, gleif);

    assertEquals(first, orgBridge("fmcsa_dot_number", columns, reversed(rows), reversed(gleif)));
    assertEquals(Arrays.asList(
        "1|A FAMILY TREE|LEI-PERSON|fuzzy|high",
        "2|FAMILY TREE LLC|LEI-BUSINESS|fuzzy|high"), first);
  }

  @Test void anExactMatchHoldsForEverySpellingAndStaysUnambiguous() throws Exception {
    List<String> rows = Arrays.asList("('1','A FAMILY TREE')", "('2','FAMILY TREE LLC')");
    List<String> gleif = Arrays.asList("('LEI-ONE','Family Tree','2020')");
    String columns = "dot_number VARCHAR, carrier_name VARCHAR";

    assertEquals(Arrays.asList(
        "1|A FAMILY TREE|LEI-ONE|exact_normalized|high",
        "2|FAMILY TREE LLC|LEI-ONE|exact_normalized|high"),
        orgBridge("fmcsa_dot_number", columns, rows, gleif));
  }

  @Test void tiedFuzzyCandidatesResolveToTheSmallestLei() throws Exception {
    List<String> rows = Arrays.asList("('1','Northwind Logistics Services LLC')");
    List<String> gleif = Arrays.asList(
        "('LEI-B','Northwind Logistics Servicez','2020')",
        "('LEI-A','Northwind Logistics Servicex','2020')");
    String columns = "dot_number VARCHAR, carrier_name VARCHAR";

    List<String> first = orgBridge("fmcsa_dot_number", columns, rows, gleif);

    assertEquals(first, orgBridge("fmcsa_dot_number", columns, rows, reversed(gleif)));
    assertTrue(first.get(0).contains("|LEI-A|fuzzy|"), first.toString());
  }

  private static List<String> personStage(List<String> rows) throws Exception {
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:")) {
      table(conn, "src", "candidate_id VARCHAR, candidate_name VARCHAR, year INTEGER", rows);
      EntityBridgeListener.stagePersonMentions(conn, "src", 0,
          (EntityBridgeListener.PersonSource) source("PERSON_SOURCES", "fec_candidate_id"));
      return query(conn, "SELECT source_key, name_raw, last_name, first_name, middle_name "
          + "FROM person_stage_0 ORDER BY ALL");
    }
  }

  @Test void aPersonKeyTakesItsNamePartsFromOneSpelling() throws Exception {
    List<String> rows = Arrays.asList(
        "('P1','SMITH, ROBERT',2024)", "('P1','SMYTHE, BOB J',2024)",
        "('P1','AAA, OLD NAME',2022)");

    List<String> first = personStage(rows);

    assertEquals(first, personStage(reversed(rows)));
    assertEquals(Arrays.asList("P1|SMYTHE, BOB J|SMYTHE|BOB|J"), first);
  }

  @Test void theLatestPersonSpellingIsChosenNumerically() throws Exception {
    // Congress 100 is later than congress 99; as text it would sort before it. The latest
    // spelling has no middle name, so the middle name comes from the next best one.
    List<String> rows = Arrays.asList(
        "('M1','DOE, JOHN Q',99)", "('M1','DOE, JOHNNY',100)");
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:")) {
      table(conn, "src", "bioguide_id VARCHAR, name_last_first VARCHAR, congress INTEGER", rows);
      EntityBridgeListener.stagePersonMentions(conn, "src", 0,
          (EntityBridgeListener.PersonSource)
              source("PERSON_SOURCES", "officials_member_bioguide_id"));

      assertEquals(Arrays.asList("M1|DOE, JOHNNY|DOE|JOHNNY|Q"),
          query(conn, "SELECT source_key, name_raw, last_name, first_name, middle_name "
              + "FROM person_stage_0"));
    }
  }

  private static List<Map<String, Object>> personPair(List<String> bRows) throws Exception {
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:")) {
      String columns = "source_key VARCHAR, name_raw VARCHAR, last_name VARCHAR, "
          + "first_name VARCHAR, middle_name VARCHAR";
      table(conn, "person_stage_0", columns,
          Arrays.asList("('A','JONATHAN DOE','DOE','JONATHAN','')"));
      table(conn, "person_stage_1", columns, bRows);
      return EntityBridgeListener.matchPersonPair(conn, 0, 1,
          (EntityBridgeListener.PersonSource) source("PERSON_SOURCES", "fec_candidate_id"),
          (EntityBridgeListener.PersonSource) source("PERSON_SOURCES", "officials_judge_jid"),
          "run");
    }
  }

  @Test void tiedPersonCandidatesResolveToTheSmallestKey() throws Exception {
    List<String> rows = Arrays.asList(
        "('B2','JONATHANS DOE','DOE','JONATHANS','')",
        "('B1','JONATHANX DOE','DOE','JONATHANX','')");

    List<Map<String, Object>> first = personPair(rows);

    assertEquals(first, personPair(reversed(rows)));
    assertEquals("B1", first.get(0).get("source_b_key"));
  }
}
