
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
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Only evidence beyond a shared name joins person IDs, from staging to the output rows, and no ID
 * is lost on the way. The people and filings are real.
 */
@Tag("unit")
class PublishedPersonLinksTest {

  private static final String RUN = "run";
  private static final String[] SOURCES = {
      "fec_candidate_id", "sec_reporting_person_cik", "officials_member_bioguide_id",
      "lobbying_lobbyist_id"};

  private static final List<String> CANDIDATES =
      Arrays.asList("('H4CA23011','MCCARTHY, KEVIN',2022)", "('H2CA23148','AMATO, BRUNO',2022)",
          "('S6LA00227','LANDRIEU, MARY L',2014)", "('H2TX03118','SAM, JOHNSON MR.',2016)",
          "('H8NM03196','LUJAN, BEN R MR.',2018)", "('S0NM00058','LUJAN, BEN RAY',2020)");
  private static final List<String> INSIDERS =
      Arrays.asList("('0001','LANDRIEU MARY L')", "('0002','Miller Jeff')");
  private static final List<String> MEMBERS =
      Arrays.asList(
          member("M001165", 117, "McCarthy, Kevin", "California", house("2007", "2023")),
          member("L000550", 113, "Landrieu, Mary L.", "Louisiana", senate("1997", "2015")),
          member("J000174", 115, "Johnson, Sam", "Texas", house("1991", "2019")),
          member("L000570", 118, "Luj\u00e1n, Ben Ray", "New Mexico",
              house("2009", "2021") + "," + senate("2021", "null")),
          member("M001144", 114, "Miller, Jeff", "Florida", house("2001", "2017")),
          member("A000360", 116, "Alexander, Lamar", "Tennessee", senate("2003", "2021")),
          member("M000725", 113, "Miller, George", "California", house("1975", "2015")),
          member("M001151", 117, "Murphy, Tim", "Pennsylvania", house("2003", "2017")),
          member("X000001", 114, "Murphy, Tim", "Florida", house("2003", "2017")),
          member("B000220", 112, "Bass, Charles F.", "New Hampshire", house("2011", "2013")));
  private static final List<String> LOBBYISTS =
      Arrays.asList("(66815,'MARY','L.','LANDRIEU')", "(62900,'MARY',NULL,'LANDRIEU')",
          "(93171,'JEFF',NULL,'MILLER')", "(141688,'JEFF',NULL,'MILLER')",
          "(154066,'LAURA',NULL,'ALEXANDER')", "(150448,'GEORGE',NULL,'MILLER')",
          "(63675,'GEORGE',NULL,'MILLER')", "(1,'TIM',NULL,'MURPHY')",
          "(2,'CHARLES','Q','BASS')", "(3,'JEFF',NULL,'MILLER')");
  private static final List<String> ACTIVITY =
      Arrays.asList("(66815,'U.S. Senator (1997-2015)',2018)",
          "(62900,'U.S. Senator (1997-2015)',2018)",
          "(93171,'Former Member US House of Representatives',2026)",
          "(141688,'Former Member US Congress',2026)",
          "(154066,'Former U.S. Senator',2026)",
          "(150448,'Counsel, Office of Rep. Robert Matsui, 2/1991-10/1994',2026)",
          "(63675,'Member of the House of Representatives',2018)",
          "(1,'Former Member of Congress',2018)", "(2,'Former Member of Congress',2018)",
          "(3,NULL,2018)", "(3,'',2019)");
  private static final List<String> WIKIDATA =
      Arrays.asList("('Q1','P1157','M001165')", "('Q1','P1839','H4CA23011')",
          "('Q1','P1839','H2CA23148')", "('Q2','P1157','J000174')", "('Q2','P1839','H2TX03118')",
          "('Q3','P1157','L000570')", "('Q3','P1839','H8NM03196')", "('Q3','P1839','S0NM00058')",
          "('Q4','P1157','Z999999')", "('Q4','P1839','S6LA00227')",
          "('Q5','P1157','L000550')", "('Q5','P1839','S0LA99999')");

  private static String house(String start, String end) {
    return "{\"chamber\":\"House of Representatives\",\"start_year\":" + start
        + ",\"end_year\":" + end + "}";
  }

  private static String senate(String start, String end) {
    return "{\"chamber\":\"Senate\",\"start_year\":" + start + ",\"end_year\":" + end + "}";
  }

  private static String member(String id, int congress, String name, String state, String terms) {
    return "('" + id + "'," + congress + ",'" + name + "','" + state + "','[" + terms + "]')";
  }

  private static void table(Connection conn, String name, String columns, List<String> rows)
      throws SQLException {
    try (Statement st = conn.createStatement()) {
      st.execute("CREATE TABLE " + name + " (" + columns + ")");
      for (String row : rows) {
        st.execute("INSERT INTO " + name + " VALUES " + row);
      }
    }
  }

  private static List<?> registry() throws Exception {
    Field list = EntityBridgeListener.class.getDeclaredField("PERSON_SOURCES");
    list.setAccessible(true);
    return (List<?>) list.get(null);
  }

  private static int index(String column) throws Exception {
    List<?> sources = registry();
    for (int i = 0; i < sources.size(); i++) {
      if (column.equals(((EntityBridgeListener.PersonSource) sources.get(i)).canonicalColumn)) {
        return i;
      }
    }
    throw new AssertionError("no source " + column);
  }

  private static <T> List<T> order(List<T> rows, boolean reversed) {
    List<T> out = new ArrayList<T>(rows);
    if (reversed) {
      Collections.reverse(out);
    }
    return out;
  }

  /** Everything the sweep writes for people. */
  private static final class Output {
    final List<Map<String, Object>> bridge;
    final List<Map<String, Object>> persons = new ArrayList<Map<String, Object>>();
    final List<Map<String, Object>> ids = new ArrayList<Map<String, Object>>();
    final Set<String> staged = new TreeSet<String>();

    Output(List<Map<String, Object>> bridge) {
      this.bridge = bridge;
    }

    Map<String, Object> person(String column, String key) {
      for (Map<String, Object> id : ids) {
        if (column.equals(id.get("source_column")) && key.equals(id.get("source_key"))) {
          for (Map<String, Object> person : persons) {
            if (person.get("canonical_entity_id").equals(id.get("canonical_entity_id"))) {
              return person;
            }
          }
        }
      }
      throw new AssertionError("no person for " + column + " " + key);
    }

    Set<String> idsOf(Map<String, Object> person) {
      Set<String> out = new TreeSet<String>();
      for (Map<String, Object> id : ids) {
        if (person.get("canonical_entity_id").equals(id.get("canonical_entity_id"))) {
          out.add((String) id.get("source_key"));
        }
      }
      return out;
    }
  }

  private static Output run(boolean reversed) throws Exception {
    try (Connection conn = DriverManager.getConnection("jdbc:duckdb:")) {
      table(conn, "candidates", "candidate_id VARCHAR, candidate_name VARCHAR, year INTEGER",
          order(CANDIDATES, reversed));
      table(conn, "insiders", "reporting_person_cik VARCHAR, reporting_person_name VARCHAR",
          order(INSIDERS, reversed));
      table(conn, "members", "bioguide_id VARCHAR, congress INTEGER, name_last_first VARCHAR, "
          + "state_name VARCHAR, terms_json VARCHAR", order(MEMBERS, reversed));
      table(conn, "lobbyists", "lobbyist_id BIGINT, first_name VARCHAR, middle_name VARCHAR, "
          + "last_name VARCHAR", order(LOBBYISTS, reversed));
      table(conn, "activity", "lobbyist_id BIGINT, covered_position VARCHAR, year INTEGER",
          order(ACTIVITY, reversed));
      table(conn, "wikidata", "qid VARCHAR, property_id VARCHAR, value VARCHAR",
          order(WIKIDATA, reversed));
      String[] tables = {"candidates", "insiders", "members", "lobbyists"};
      List<Integer> staged = new ArrayList<Integer>();
      for (int i = 0; i < SOURCES.length; i++) {
        int idx = index(SOURCES[i]);
        EntityBridgeListener.stagePersonMentions(conn, tables[i], idx,
            (EntityBridgeListener.PersonSource) registry().get(idx));
        staged.add(idx);
      }
      Collections.sort(staged);

      List<Map<String, Object>> names = new ArrayList<Map<String, Object>>();
      for (int i : staged) {
        for (int j : staged) {
          if (i < j) {
            names.addAll(
                EntityBridgeListener.matchPersonPair(conn, i, j,
                    (EntityBridgeListener.PersonSource) registry().get(i),
                    (EntityBridgeListener.PersonSource) registry().get(j), RUN));
          }
        }
      }
      String memberStage = "person_stage_" + index("officials_member_bioguide_id");
      int fec = index("fec_candidate_id");
      int lobbyist = index("lobbying_lobbyist_id");
      List<Map<String, Object>> published = new ArrayList<Map<String, Object>>();
      published.addAll(
          EntityBridgeListener.linkRows(
              PublishedPersonLinks.fecCandidates(conn, memberStage, "person_stage_" + fec,
                  "wikidata"), fec, PublishedPersonLinks.CROSSWALK, RUN));
      published.addAll(
          EntityBridgeListener.linkRows(
              PublishedPersonLinks.lobbyists(conn, memberStage, "person_stage_" + lobbyist,
                  "members", "activity"), lobbyist, PublishedPersonLinks.DECLARED_SEAT, RUN));

      Output out = new Output(EntityBridgeListener.withPublishedLinks(names, published));
      EntityBridgeListener.PersonGroups groups =
          EntityBridgeListener.groupPersons(conn, published, staged);
      EntityBridgeListener.PersonRowIterator persons =
          new EntityBridgeListener.PersonRowIterator(groups);
      while (persons.hasNext()) {
        out.persons.add(persons.next());
      }
      EntityBridgeListener.PersonIdIterator ids =
          new EntityBridgeListener.PersonIdIterator(groups);
      while (ids.hasNext()) {
        out.ids.add(ids.next());
      }
      assertEquals(out.persons.size(), persons.count());
      assertEquals(out.ids.size(), ids.count());
      for (int idx : staged) {
        try (Statement st = conn.createStatement();
             java.sql.ResultSet rs = st.executeQuery(
                 "SELECT source_key FROM person_stage_" + idx)) {
          while (rs.next()) {
            out.staged.add(
                ((EntityBridgeListener.PersonSource) registry().get(idx)).canonicalColumn + "|"
                    + rs.getString(1));
          }
        }
      }
      return out;
    }
  }

  private static Set<String> set(String... values) {
    return new TreeSet<String>(Arrays.asList(values));
  }

  @Test void aMemberKeepsEveryLobbyistIdThatDeclaresTheSeat() throws Exception {
    Output out = run(false);
    Map<String, Object> miller = out.person("officials_member_bioguide_id", "M001144");
    // Lobbyist 3 declares nothing, and the insider only shares the name.
    assertEquals(set("M001144", "93171", "141688"), out.idsOf(miller));
    assertEquals("141688", miller.get("lobbying_lobbyist_id"));
    assertEquals("high", miller.get("lobbying_lobbyist_id_confidence"));
    assertNull(miller.get("sec_reporting_person_cik"));
    assertEquals(set("L000550", "62900", "66815"),
        out.idsOf(out.person("lobbying_lobbyist_id", "66815")));
  }

  @Test void aMemberKeepsEveryFecIdOnThePublishedList() throws Exception {
    Output out = run(false);
    Map<String, Object> lujan = out.person("fec_candidate_id", "S0NM00058");
    assertEquals(set("L000570", "H8NM03196", "S0NM00058"), out.idsOf(lujan));
    assertEquals("Luj\u00e1n, Ben Ray", lujan.get("canonical_name"));
    assertEquals("Johnson, Sam",
        out.person("fec_candidate_id", "H2TX03118").get("canonical_name"));
  }

  @Test void aListedIdUnderAnotherSurnameIsNotLinked() throws Exception {
    Output out = run(false);
    assertEquals(set("M001165", "H4CA23011"),
        out.idsOf(out.person("officials_member_bioguide_id", "M001165")));
    assertEquals(set("H2CA23148"), out.idsOf(out.person("fec_candidate_id", "H2CA23148")));
  }

  @Test void aSharedOrSimilarNameAloneIsNotLinked() throws Exception {
    Output out = run(false);
    assertEquals(set("A000360"), out.idsOf(out.person("officials_member_bioguide_id", "A000360")));
    assertEquals(set("S6LA00227"), out.idsOf(out.person("fec_candidate_id", "S6LA00227")));
    assertEquals(set("0001"), out.idsOf(out.person("sec_reporting_person_cik", "0001")));
    assertEquals(set("M000725", "63675"),
        out.idsOf(out.person("officials_member_bioguide_id", "M000725")));
    assertNull(out.person("lobbying_lobbyist_id", "150448")
        .get("lobbying_lobbyist_id_confidence"));
  }

  @Test void conflictingInitialsAndTwoFittingMembersAreNotLinked() throws Exception {
    Output out = run(false);
    assertEquals(set("B000220"), out.idsOf(out.person("officials_member_bioguide_id", "B000220")));
    assertEquals(set("1"), out.idsOf(out.person("lobbying_lobbyist_id", "1")));
  }

  @Test void everyStagedIdIsListedExactlyOnce() throws Exception {
    Output out = run(false);
    List<String> listed = new ArrayList<String>();
    for (Map<String, Object> id : out.ids) {
      listed.add(id.get("source_column") + "|" + id.get("source_key"));
    }
    assertEquals(out.staged.size(), listed.size());
    assertEquals(out.staged, new TreeSet<String>(listed));
  }

  @Test void theBridgeHasOneRowPerPairAndNameMatchesStayPossible() throws Exception {
    Output out = run(false);
    Set<String> pairs = new HashSet<String>();
    boolean nameMatchKept = false;
    for (Map<String, Object> row : out.bridge) {
      assertTrue(pairs.add(row.get("source_a_table") + "|" + row.get("source_a_key") + "|"
          + row.get("source_b_table") + "|" + row.get("source_b_key")), row.toString());
      boolean published = PublishedPersonLinks.CROSSWALK.equals(row.get("match_method"))
          || PublishedPersonLinks.DECLARED_SEAT.equals(row.get("match_method"));
      assertEquals(published ? "high" : "low", row.get("match_confidence"), row.toString());
      nameMatchKept |= "insider_transactions".equals(row.get("source_a_table"))
          && "exact_normalized".equals(row.get("match_method"));
    }
    assertTrue(nameMatchKept);
    assertFalse(pairs.isEmpty());
  }

  /** Every pair on the published list whose surnames are written differently. */
  @Test void theSurnameCheckKeepsNamesWrittenAnotherWay() {
    String[][] same = {
        {"Barrag\u00e1n, Nanette Diaz", "BARRAGAN, NANETTE"},
        {"Blunt Rochester, Lisa", "ROCHESTER, LISA BLUNT"},
        {"Bright, Bobby", "BRIGHT SR, BOBBY NEAL"},
        {"Cortez Masto, Catherine", "MASTO, CATHERINE CORTEZ"},
        {"C\u00e1rdenas, Tony", "CARDENAS, TONY"},
        {"Garc\u00eda, Jes\u00fas G. \"Chuy\"", "GARCIA, JESUS"},
        {"Gonz\u00e1lez-Col\u00f3n, Jenniffer", "GONZALEZ COLON, JENNIFFER"},
        {"Hern\u00e1ndez, Pablo Jose", "HERNANDEZ RIVERA, PABLO JOSE"},
        {"Herrera Beutler, Jaime", "HERRERA, JAIME"},
        {"Jackson Lee, Sheila", "LEE, SHEILA JACKSON"},
        {"Johnson, Sam", "SAM, JOHNSON MR."},
        {"LaLota, Nick", "NICK, LALOTA"},
        {"Luj\u00e1n, Ben Ray", "LUJAN, BEN R MR."},
        {"Luna, Anna Paulina", "PAULINA LUNA, ANNA"},
        {"McMorris Rodgers, Cathy", "RODGERS, CATHY MCMORRIS"},
        {"Negrete McLeod, Gloria", "MCLEOD, GLORIA NEGRETE"},
        {"Perez, Marie Gluesenkamp", "GLUESENKAMP PEREZ, MARIE"},
        {"Radewagen, Aumua Amata Coleman", "AUMUA, AMATA"},
        {"Santos, George", "DEVOLDER-SANTOS, GEORGE ANTHONY"},
        {"S\u00e1nchez, Linda T.", "SANCHEZ, LINDA"},
        {"Vel\u00e1zquez, Nydia M.", "VELAZQUEZ, NYDIA M."},
        {"Walorski, Jackie", "WALORSKI SWIHART, JACKIE"},
        {"Watson Coleman, Bonnie", "COLEMAN, BONNIE WATSON"},
    };
    for (String[] pair : same) {
      assertTrue(sharesSurname(pair[0], pair[1]), pair[0] + " / " + pair[1]);
    }
    assertFalse(sharesSurname("McCarthy, Kevin", "AMATO, BRUNO"));
    assertFalse(sharesSurname("Bright, Bobby, Jr.", "SMITH JR, JOHN"));
  }

  private static boolean sharesSurname(String a, String b) {
    return PublishedPersonLinks.sharesSurname(a, a.substring(0, a.indexOf(',')), b,
        b.substring(0, b.indexOf(',')));
  }

  @Test void aMissingSourceStopsTheLinksInsteadOfDroppingThem() throws Exception {
    int member = index("officials_member_bioguide_id");
    assertEquals(member,
        EntityBridgeListener.stagedIndex("officials_member_bioguide_id", Arrays.asList(member)));
    java.io.IOException e =
        assertThrows(java.io.IOException.class,
            () -> EntityBridgeListener.stagedIndex("lobbying_lobbyist_id", Arrays.asList(member)));
    assertTrue(e.getMessage().contains("law.lobbyists"), e.getMessage());
  }

  @Test void theResultDoesNotDependOnRowOrder() throws Exception {
    Output first = run(false);
    Output second = run(true);
    assertEquals(first.persons, second.persons);
    assertEquals(first.ids, second.ids);
    assertEquals(new HashSet<Map<String, Object>>(first.bridge),
        new HashSet<Map<String, Object>>(second.bridge));
  }
}
