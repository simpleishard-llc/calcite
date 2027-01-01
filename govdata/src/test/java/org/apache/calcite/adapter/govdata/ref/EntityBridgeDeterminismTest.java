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
 * gives the same raw name and the same candidates. A candidate is an entity with the same words.
 */
@Tag("unit")
class EntityBridgeDeterminismTest {

  private static final String CARRIERS =
      "dot_number VARCHAR, carrier_name VARCHAR, phy_city VARCHAR";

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
      table(conn, "gleif", "lei VARCHAR, legal_name VARCHAR, last_update VARCHAR, "
          + "headquarters_city VARCHAR", gleifRows);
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
        "('LEI-EQT','EQT RE, LLC','2020',NULL)", "('LEI-RICE','Rice Energy Inc.','2020',NULL)");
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
    List<String> gleif = Arrays.asList("('LEI-X','Unrelated Company','2020',NULL)");

    List<String> first = orgBridge("sec_manager_cik", columns, rows, gleif);

    assertEquals(first, orgBridge("sec_manager_cik", columns, reversed(rows), gleif));
    assertTrue(first.get(0).startsWith("7|Beta Capital LLC|"), first.toString());
  }

  @Test void anExactMatchHoldsForEverySpellingAndStaysUnambiguous() throws Exception {
    List<String> rows = Arrays.asList(
        "('1','Family Tree',NULL)", "('2','FAMILY TREE LLC',NULL)");
    List<String> gleif = Arrays.asList("('LEI-ONE','Family Tree','2020',NULL)");

    assertEquals(Arrays.asList(
        "1|Family Tree|LEI-ONE|exact_normalized|high",
        "2|FAMILY TREE LLC|LEI-ONE|exact_normalized|high"),
        orgBridge("fmcsa_dot_number", CARRIERS, rows, gleif));
  }

  @Test void aWordOnOneSideOnlyIsNeverAMatch() throws Exception {
    List<String> rows = Arrays.asList(
        "('1','BANK OF TEXAS',NULL)", "('2','BANK OF ALABAMA',NULL)",
        "('3','Apple Inc.',NULL)", "('4','Rice Energy Partners LLC',NULL)");
    List<String> gleif = Arrays.asList(
        "('LEI-SOUTH','Bank of South Texas','2020',NULL)",
        "('LEI-BRK','BRK of Alabama LLC','2020',NULL)",
        "('LEI-TRUST','Apple Trust','2020',NULL)",
        "('LEI-MGMT','Apple Management Corp.','2020',NULL)",
        "('LEI-RICE','Rice Energy Inc.','2020',NULL)");

    assertEquals(Arrays.asList(
        "1|BANK OF TEXAS|null|null|null",
        "2|BANK OF ALABAMA|null|null|null",
        "3|Apple Inc.|null|null|null",
        "4|Rice Energy Partners LLC|null|null|null"),
        orgBridge("fmcsa_dot_number", CARRIERS, rows, gleif));
  }

  @Test void theSameFullNameWinsAmongSeveralCandidates() throws Exception {
    List<String> rows = Arrays.asList(
        "('1','Apple Inc.',NULL)", "('2','APPLE',NULL)", "('3','Ford Motor Co',NULL)",
        "('4','CHASE CORPORATION',NULL)", "('5','Chase Inc',NULL)");
    List<String> gleif = Arrays.asList(
        "('LEI-APPLE','Apple Inc.','2020',NULL)", "('LEI-APPLELTD','Apple Ltd','2020',NULL)",
        "('LEI-FORD','FORD MOTOR COMPANY','2020',NULL)",
        "('LEI-FORDP','FORD PARTNERS','2020',NULL)",
        "('LEI-CHASEC','CHASE CORPORATION','2020',NULL)",
        "('LEI-CHASEL','CHASE, LLC','2020',NULL)",
        "('LEI-CHASEH','CHASE HOLDINGS, LP','2020',NULL)");

    assertEquals(Arrays.asList(
        "1|Apple Inc.|LEI-APPLE|exact_normalized|high",
        "2|APPLE|LEI-APPLE|exact_normalized|ambiguous",
        "2|APPLE|LEI-APPLELTD|exact_normalized|ambiguous",
        "3|Ford Motor Co|LEI-FORD|exact_normalized|high",
        "4|CHASE CORPORATION|LEI-CHASEC|exact_normalized|high",
        "5|Chase Inc|LEI-CHASEC|exact_normalized|high"),
        orgBridge("fmcsa_dot_number", CARRIERS, rows, gleif));
  }

  @Test void aContradictingLegalFormIsALowMatch() throws Exception {
    List<String> rows = Arrays.asList("('1','Chase Corporation',NULL)", "('2','CHASE',NULL)");
    List<String> gleif = Arrays.asList("('LEI-CHASE','CHASE, LLC','2020',NULL)");

    assertEquals(Arrays.asList(
        "1|Chase Corporation|LEI-CHASE|exact_normalized|low",
        "2|CHASE|LEI-CHASE|exact_normalized|high"),
        orgBridge("fmcsa_dot_number", CARRIERS, rows, gleif));
  }

  @Test void aNationalBankIsNotItsParent() throws Exception {
    List<String> rows = Arrays.asList(
        "('1','BANK OF AMERICA, N.A.',NULL)", "('2','Bank of America Corporation',NULL)",
        "('3','WELLS FARGO BANK',NULL)", "('4','CITIBANK, N.A.',NULL)");
    List<String> gleif = Arrays.asList(
        "('LEI-PARENT','BANK OF AMERICA CORPORATION','2020',NULL)",
        "('LEI-BANK','Bank of America, National Association','2020',NULL)",
        "('LEI-WF','WELLS FARGO BANK, NATIONAL ASSOCIATION','2020',NULL)",
        "('LEI-CITI','Citibank Inc','2020',NULL)");

    assertEquals(Arrays.asList(
        "1|BANK OF AMERICA, N.A.|LEI-BANK|exact_normalized|high",
        "2|Bank of America Corporation|LEI-PARENT|exact_normalized|high",
        "3|WELLS FARGO BANK|LEI-WF|fuzzy|high",
        "4|CITIBANK, N.A.|null|null|null"),
        orgBridge("fmcsa_dot_number", CARRIERS, rows, gleif));
  }

  @Test void punctuationIsAHighFuzzyMatchAndJoinedWordsOrAPluralALowOne() throws Exception {
    List<String> rows = Arrays.asList(
        "('1','SAINT-GOBAIN PAM',NULL)", "('2','COOLSPRING COLONY',NULL)",
        "('3','MEDICAL DEVICES INC',NULL)");
    List<String> gleif = Arrays.asList(
        "('LEI-SG','Saint Gobain PAM','2020',NULL)",
        "('LEI-COOL','COOL SPRING COLONY, INC.','2020',NULL)",
        "('LEI-MED','MEDICAL DEVICE INC.','2020',NULL)");

    assertEquals(Arrays.asList(
        "1|SAINT-GOBAIN PAM|LEI-SG|fuzzy|high",
        "2|COOLSPRING COLONY|LEI-COOL|fuzzy|low",
        "3|MEDICAL DEVICES INC|LEI-MED|fuzzy|low"),
        orgBridge("fmcsa_dot_number", CARRIERS, rows, gleif));
  }

  @Test void connectivesAndInitialsAreWords() throws Exception {
    List<String> rows = Arrays.asList(
        "('1','A & E Systems, Inc.',NULL)", "('2','P&R LOGISTICS LLC',NULL)",
        "('3','BANK OF FLORIDA',NULL)", "('4','SEMIS LLC',NULL)");
    List<String> gleif = Arrays.asList(
        "('LEI-E','E-Systems','2020',NULL)", "('LEI-PR','PR LOGISTICS','2020',NULL)",
        "('LEI-BF','BankFlorida','2020',NULL)", "('LEI-SEMI','SEMI','2020',NULL)");

    assertEquals(Arrays.asList(
        "1|A & E Systems, Inc.|null|null|null",
        "2|P&R LOGISTICS LLC|null|null|null",
        "3|BANK OF FLORIDA|null|null|null",
        "4|SEMIS LLC|null|null|null"),
        orgBridge("fmcsa_dot_number", CARRIERS, rows, gleif));
  }

  @Test void theMentionCityChoosesAmongSameNamedEntities() throws Exception {
    List<String> rows = Arrays.asList(
        "('1','Grace Church Inc','Reno')", "('2','Grace Church Inc','Boise')");
    List<String> gleif = Arrays.asList(
        "('LEI-RENO','Grace Church Inc','2020','RENO')",
        "('LEI-OMAHA','Grace Church Inc','2020','Omaha')");

    assertEquals(Arrays.asList(
        "1|Grace Church Inc|LEI-RENO|exact_normalized|high",
        "2|Grace Church Inc|LEI-OMAHA|exact_normalized|ambiguous",
        "2|Grace Church Inc|LEI-RENO|exact_normalized|ambiguous"),
        orgBridge("fmcsa_dot_number", CARRIERS, rows, gleif));
    assertEquals(orgBridge("fmcsa_dot_number", CARRIERS, rows, gleif),
        orgBridge("fmcsa_dot_number", CARRIERS, reversed(rows), reversed(gleif)));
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
