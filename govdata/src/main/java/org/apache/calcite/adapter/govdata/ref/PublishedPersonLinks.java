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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The only person links strong enough to publish as one person until links are scored by name
 * rarity: a published list of the person's IDs, and a lobbyist's own declaration of the seat in
 * Congress they held. A shared name, however exact, is not evidence enough by itself.
 *
 * <p>Both kinds tie an ID to a member of Congress, so each linked group is one member plus IDs
 * tied directly to that member. Nothing is linked through a third record.
 */
final class PublishedPersonLinks {

  private static final Logger LOGGER = LoggerFactory.getLogger(PublishedPersonLinks.class);

  static final String CROSSWALK = "wikidata_crosswalk";
  static final String DECLARED_SEAT = "declared_seat_in_congress";

  private static final Set<String> NOT_A_NAME =
      new HashSet<String>(
          Arrays.asList("jr", "sr", "ii", "iii", "iv", "mr", "mrs", "ms", "dr", "hon"));

  private PublishedPersonLinks() {
  }

  /** One ID that belongs to a member of Congress. */
  static final class Link {
    final String bioguideId;
    final String sourceKey;
    final String memberName;
    final String sourceName;

    Link(String bioguideId, String sourceKey, String memberName, String sourceName) {
      this.bioguideId = bioguideId;
      this.sourceKey = sourceKey;
      this.memberName = memberName;
      this.sourceName = sourceName;
    }
  }

  /**
   * FEC candidate IDs Wikidata lists for a member (P1157 Bioguide ID and P1839 FEC candidate ID on
   * one item). Wikidata is community edited, so the two names must share a surname: that drops
   * H2CA23148 (Bruno Amato), which Wikidata gives to Kevin McCarthy.
   */
  static List<Link> fecCandidates(Connection conn, String memberStage, String candidateStage,
      String wikidataIds) throws SQLException {
    List<Link> found = new ArrayList<Link>();
    String sql = "SELECT DISTINCT m.source_key, c.source_key, m.name_raw, c.name_raw, "
        + "m.last_name, c.last_name "
        + "FROM " + wikidataIds + " AS b "
        + "JOIN " + wikidataIds + " AS f ON f.qid = b.qid AND f.property_id = 'P1839' "
        + "JOIN " + memberStage + " AS m ON m.source_key = b.value "
        + "JOIN " + candidateStage + " AS c ON c.source_key = f.value "
        + "WHERE b.property_id = 'P1157' ORDER BY ALL";
    try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
      while (rs.next()) {
        Link link = new Link(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4));
        if (sharesSurname(link.memberName, rs.getString(5), link.sourceName, rs.getString(6))) {
          found.add(link);
        } else {
          LOGGER.warn("Person link dropped: Wikidata gives {} ({}) FEC ID {}, which is {}",
              link.bioguideId, link.memberName, link.sourceKey, link.sourceName);
        }
      }
    }
    return withOneMemberEach(found, CROSSWALK);
  }

  /** Lobbyist IDs whose filings declare the seat in Congress that a member of that name held. */
  static List<Link> lobbyists(Connection conn, String memberStage, String lobbyistStage,
      String members, String activityLobbyists) throws SQLException, IOException {
    Map<String, Link> found = new TreeMap<String, Link>();
    String sql = "WITH service AS ("
        + "  SELECT bioguide_id, arg_max(terms_json, congress) AS terms_json, "
        + "         arg_max(state_name, congress) AS state_name "
        + "  FROM " + members + " GROUP BY bioguide_id"
        + "), named AS ("
        + "  SELECT m.source_key AS bioguide_id, l.source_key AS lobbyist_id, "
        + "         m.name_raw AS member_name, l.name_raw AS lobbyist_name, "
        + "         m.middle_name AS member_middle, l.middle_name AS lobbyist_middle "
        + "  FROM " + memberStage + " AS m JOIN " + lobbyistStage + " AS l "
        + "    ON l.last_name = m.last_name AND l.first_name = m.first_name"
        + "), declared AS ("
        + "  SELECT CAST(lobbyist_id AS VARCHAR) AS lobbyist_id, covered_position, "
        + "         min(CAST(\"year\" AS INTEGER)) AS first_year "
        + "  FROM " + activityLobbyists + " "
        + "  WHERE trim(covered_position) <> '' "
        + "    AND CAST(lobbyist_id AS VARCHAR) IN (SELECT lobbyist_id FROM named) "
        + "  GROUP BY ALL"
        + ") SELECT n.bioguide_id, n.lobbyist_id, n.member_name, n.lobbyist_name, "
        + "n.member_middle, n.lobbyist_middle, d.covered_position, d.first_year, "
        + "s.terms_json, s.state_name "
        + "FROM named n JOIN declared d ON d.lobbyist_id = n.lobbyist_id "
        + "JOIN service s ON s.bioguide_id = n.bioguide_id ORDER BY ALL";
    try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
      while (rs.next()) {
        Link link = new Link(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4));
        String key = link.bioguideId + "|" + link.sourceKey;
        if (found.containsKey(key) || initialsConflict(rs.getString(5), rs.getString(6))) {
          continue;
        }
        String terms = rs.getString(9);
        String state = rs.getString(10);
        if (terms == null || state == null) {
          throw new IOException("officials.members has no terms_json or state_name for "
              + link.bioguideId + ", so a declared seat cannot be checked");
        }
        if (DeclaredSeat.fits(rs.getString(7), rs.getInt(8), DeclaredSeat.parseTerms(terms),
            state)) {
          found.put(key, link);
        }
      }
    }
    return withOneMemberEach(new ArrayList<Link>(found.values()), DECLARED_SEAT);
  }

  /** An ID that fits two members is evidence for neither. */
  private static List<Link> withOneMemberEach(List<Link> links, String method) {
    Map<String, Set<String>> members = new TreeMap<String, Set<String>>();
    for (Link link : links) {
      Set<String> ids = members.get(link.sourceKey);
      if (ids == null) {
        ids = new TreeSet<String>();
        members.put(link.sourceKey, ids);
      }
      ids.add(link.bioguideId);
    }
    List<Link> out = new ArrayList<Link>();
    for (Link link : links) {
      Set<String> ids = members.get(link.sourceKey);
      if (ids.size() == 1) {
        out.add(link);
      } else {
        LOGGER.warn("Person link dropped: {} ties ID {} to several members {}", method,
            link.sourceKey, ids);
      }
    }
    LOGGER.info("Person links published by {}: {}", method, out.size());
    return out;
  }

  static boolean sharesSurname(String nameA, String surnameA, String nameB, String surnameB) {
    Set<String> wordsA = words(nameA);
    Set<String> wordsB = words(nameB);
    for (String word : words(surnameA)) {
      if (wordsB.contains(word)) {
        return true;
      }
    }
    for (String word : words(surnameB)) {
      if (wordsA.contains(word)) {
        return true;
      }
    }
    return false;
  }

  private static Set<String> words(String name) {
    Set<String> out = new HashSet<String>();
    String plain = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    for (String word : plain.toLowerCase(Locale.ROOT).split("[^a-z]+")) {
      if (word.length() > 1 && !NOT_A_NAME.contains(word)) {
        out.add(word);
      }
    }
    return out;
  }

  private static boolean initialsConflict(String middleA, String middleB) {
    String a = middleA.replaceAll("[^A-Z]", "");
    String b = middleB.replaceAll("[^A-Z]", "");
    return !a.isEmpty() && !b.isEmpty() && a.charAt(0) != b.charAt(0);
  }
}
