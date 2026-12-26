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
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Person links: a shared name alone never merges different people, and no source ID is lost. */
@Tag("unit")
class EntityBridgePersonLinksTest {
  private static final String COLUMNS = "source_key VARCHAR, name_raw VARCHAR, "
      + "last_name VARCHAR, first_name VARCHAR, middle_name VARCHAR";

  private static void execute(Connection conn, String sql) throws SQLException {
    try (Statement stmt = conn.createStatement()) {
      stmt.execute(sql);
    }
  }

  private static void table(Connection conn, String name, List<String> rows)
      throws SQLException {
    execute(conn, "CREATE OR REPLACE TABLE " + name + " (" + COLUMNS + ")");
    for (String row : rows) {
      execute(conn, "INSERT INTO " + name + " VALUES " + row);
    }
  }

  private static Object source(String canonicalColumn) throws Exception {
    Field list = EntityBridgeListener.class.getDeclaredField("PERSON_SOURCES");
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

  private static int indexOf(String canonicalColumn) throws Exception {
    Field list = EntityBridgeListener.class.getDeclaredField("PERSON_SOURCES");
    list.setAccessible(true);
    return ((List<?>) list.get(null)).indexOf(source(canonicalColumn));
  }

  /** Bridge rows of secs (person_stage_0) against physicians (person_stage_1), as a_key|b_key|method|confidence. */
  private static List<String> link(List<String> sec, List<String> cms) throws Exception {
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:")) {
      table(conn, "person_stage_0", sec);
      table(conn, "person_stage_1", cms);
      List<String> out = new ArrayList<String>();
      for (Map<String, Object> r : EntityBridgeListener.matchPersonPair(conn, 0, 1,
          (EntityBridgeListener.PersonSource) source("sec_reporting_person_cik"),
          (EntityBridgeListener.PersonSource) source("cms_physician_profile_id"), "run")) {
        out.add(r.get("source_a_key") + "|" + r.get("source_b_key") + "|"
            + r.get("match_method") + "|" + r.get("match_confidence"));
      }
      java.util.Collections.sort(out);
      return out;
    }
  }

  @Test void aNameUniqueInBothSourcesLinksAtMedium() throws Exception {
    assertEquals(Arrays.asList("C1|P1|exact_normalized|medium"),
        link(Arrays.asList("('C1','RARE NAME','RARE','NAME','')"),
            Arrays.asList("('P1','NAME RARE','RARE','NAME','')")));
  }

  @Test void anAgreeingMiddleInitialLinksAtHigh() throws Exception {
    assertEquals(Arrays.asList("C1|P1|exact_normalized|high"),
        link(Arrays.asList("('C1','SMITH JOHN ANTHONY','SMITH','JOHN','ANTHONY')",
                "('C2','SMITH JOHN BARRY','SMITH','JOHN','BARRY')"),
            Arrays.asList("('P1','JOHN A SMITH','SMITH','JOHN','A')")));
  }

  @Test void aContradictingMiddleNameIsNotALead() throws Exception {
    assertEquals(Arrays.<String>asList(),
        link(Arrays.asList("('C1','SMITH JOHN ALAN','SMITH','JOHN','ALAN')"),
            Arrays.asList("('P1','JOHN B SMITH','SMITH','JOHN','B')")));
  }

  @Test void aCommonNameStaysAnUnmergedLead() throws Exception {
    assertEquals(
        Arrays.asList("C1|P1|exact_normalized_ambiguous|low",
            "C1|P2|exact_normalized_ambiguous|low",
            "C2|P1|exact_normalized_ambiguous|low",
            "C2|P2|exact_normalized_ambiguous|low"),
        link(Arrays.asList("('C1','SMITH JOHN','SMITH','JOHN','')",
                "('C2','SMITH JOHN','SMITH','JOHN','')"),
            Arrays.asList("('P1','JOHN SMITH','SMITH','JOHN','')",
                "('P2','JOHN SMITH','SMITH','JOHN','')")));
  }

  @Test void oneNamelessIdNextToANamedOneIsNotUnique() throws Exception {
    // P1 has no middle name and could be either insider, so it is a lead, not a link.
    assertEquals(
        Arrays.asList("C1|P1|exact_normalized_ambiguous|low",
            "C2|P1|exact_normalized_ambiguous|low"),
        link(Arrays.asList("('C1','SMITH JOHN ALAN','SMITH','JOHN','ALAN')",
                "('C2','SMITH JOHN BARRY','SMITH','JOHN','BARRY')"),
            Arrays.asList("('P1','JOHN SMITH','SMITH','JOHN','')")));
  }

  private static Map<String, Object> pivotRowWith(List<Map<String, Object>> rows, String column,
      String key) {
    for (Map<String, Object> row : rows) {
      if (key.equals(row.get(column))) {
        return row;
      }
    }
    throw new AssertionError("no row with " + column + "=" + key);
  }

  private static Map<String, Object> bridge(String aKey, String bKey, String confidence) {
    Map<String, Object> row = new java.util.LinkedHashMap<String, Object>();
    row.put("source_a_schema", "sec");
    row.put("source_a_table", "insider_transactions");
    row.put("source_a_key", aKey);
    row.put("source_b_schema", "health");
    row.put("source_b_table", "cms_open_payments");
    row.put("source_b_key", bKey);
    row.put("match_confidence", confidence);
    return row;
  }

  private static List<Map<String, Object>> pivot(List<Map<String, Object>> links,
      List<String> sec, List<String> cms) throws Exception {
    int secIdx = indexOf("sec_reporting_person_cik");
    int cmsIdx = indexOf("cms_physician_profile_id");
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:")) {
      table(conn, "person_stage_" + secIdx, sec);
      table(conn, "person_stage_" + cmsIdx, cms);
      EntityBridgeListener.CloseableRowIterator it = new EntityBridgeListener()
          .pivotPerson(conn, links, Arrays.asList(secIdx, cmsIdx));
      List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
      while (it.hasNext()) {
        out.add(it.next());
      }
      return out;
    }
  }

  @Test void twoIdsOfOneSourceNeverShareARow() throws Exception {
    // Both physicians are linked to the one insider; only one link can merge, and the other
    // physician keeps a row of its own rather than being overwritten.
    List<Map<String, Object>> rows = pivot(
        Arrays.asList(bridge("C1", "P1", "medium"), bridge("C1", "P2", "medium")),
        Arrays.asList("('C1','SMITH JOHN','SMITH','JOHN','')"),
        Arrays.asList("('P1','JOHN SMITH','SMITH','JOHN','')",
            "('P2','JOHN SMITH','SMITH','JOHN','')"));

    assertEquals(2, rows.size());
    pivotRowWith(rows, "cms_physician_profile_id", "P1");
    pivotRowWith(rows, "cms_physician_profile_id", "P2");
    assertEquals("P1", pivotRowWith(rows, "sec_reporting_person_cik", "C1")
        .get("cms_physician_profile_id"));
    assertNull(pivotRowWith(rows, "cms_physician_profile_id", "P2")
        .get("sec_reporting_person_cik"));
  }

  @Test void aLowLinkDoesNotMerge() throws Exception {
    List<Map<String, Object>> rows = pivot(
        Arrays.asList(bridge("C1", "P1", "low")),
        Arrays.asList("('C1','SMITH JOHN','SMITH','JOHN','')"),
        Arrays.asList("('P1','JOHN SMITH','SMITH','JOHN','')"));

    assertEquals(2, rows.size());
    assertFalse(pivotRowWith(rows, "sec_reporting_person_cik", "C1")
        .get("cms_physician_profile_id") != null);
  }

  @Test void aConfirmedLinkMergesAndKeepsItsConfidence() throws Exception {
    List<Map<String, Object>> rows = pivot(
        Arrays.asList(bridge("C1", "P1", "high")),
        Arrays.asList("('C1','SMITH JOHN','SMITH','JOHN','')"),
        Arrays.asList("('P1','JOHN SMITH','SMITH','JOHN','')"));

    assertEquals(1, rows.size());
    assertEquals("P1", rows.get(0).get("cms_physician_profile_id"));
    assertEquals("high", rows.get(0).get("sec_reporting_person_cik_confidence"));
  }
}
