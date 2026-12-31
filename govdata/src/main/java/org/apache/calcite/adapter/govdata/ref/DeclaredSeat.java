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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Decides whether the covered position a lobbyist declared is the seat a given member of Congress
 * held.
 *
 * <p>The text is free form and mostly describes staff jobs ("Counsel, Office of Rep. Matsui",
 * "AA to Senator Roth") or state offices ("Member, Louisiana House of Representatives"). So each
 * clause must consist only of words that describe a federal seat: any other word, such as a
 * person's name or a job title, means the clause is not a claim to have held one.
 */
final class DeclaredSeat {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** How far a declared start or end year may be from the real one. */
  private static final int YEAR_TOLERANCE = 2;

  private static final String YEAR = "((?:19|20)\\d\\d)";
  private static final Pattern YEAR_RANGE =
      Pattern.compile("\\b" + YEAR + "\\s*(?:-|to|through)\\s*" + YEAR + "\\b");

  private static final List<String> STATES =
      Arrays.asList("alabama", "alaska", "arizona", "arkansas", "california", "colorado",
          "connecticut", "delaware", "florida", "georgia", "hawaii", "idaho", "illinois",
          "indiana", "iowa", "kansas", "kentucky", "louisiana", "maine", "maryland",
          "massachusetts", "michigan", "minnesota", "mississippi", "missouri", "montana",
          "nebraska", "nevada", "new hampshire", "new jersey", "new mexico", "new york",
          "north carolina", "north dakota", "ohio", "oklahoma", "oregon", "pennsylvania",
          "rhode island", "south carolina", "south dakota", "tennessee", "texas", "utah",
          "vermont", "west virginia", "virginia", "washington", "wisconsin", "wyoming");

  private static final Pattern STATE =
      Pattern.compile("\\b(" + String.join("|", STATES) + ")\\b");

  /** A district written as "PA-6", "NE 2" or "(D-TN-8)". */
  private static final Pattern DISTRICT_CODE =
      Pattern.compile("\\b(?:[dr]\\s*-\\s*)?[a-z]{2}\\s*-?\\s*\\d{1,2}\\b");

  private static final Set<String> SEAT_WORDS =
      new HashSet<String>(
          Arrays.asList("us", "former", "formerly", "fmr", "ex", "retired", "ret", "hon",
              "honorable", "member", "mbr", "of", "the", "in", "for", "from", "to", "and", "as",
              "house", "representatives", "representative", "congress", "cong", "congressional",
              "congressman", "congresswoman", "congressperson", "senator", "senate", "district",
              "districts", "at", "large", "served", "years", "st", "nd", "rd", "th",
              "jan", "january", "feb", "february", "march", "april", "may", "june", "july",
              "august", "sept", "september", "oct", "october", "nov", "november", "dec",
              "december"));

  private DeclaredSeat() {
  }

  /** One continuous period in one chamber. {@code end} is null while the member still serves. */
  static final class Term {
    final boolean senate;
    final int start;
    final Integer end;

    Term(boolean senate, int start, Integer end) {
      this.senate = senate;
      this.start = start;
      this.end = end;
    }
  }

  /** Reads {@code officials.members.terms_json}. */
  static List<Term> parseTerms(String termsJson) throws IOException {
    List<Term> terms = new ArrayList<Term>();
    for (JsonNode node : MAPPER.readTree(termsJson)) {
      String chamber = node.path("chamber").asText();
      boolean senate = "Senate".equals(chamber);
      if (!senate && !"House of Representatives".equals(chamber)) {
        throw new IOException("Unknown chamber '" + chamber + "' in terms_json: " + termsJson);
      }
      if (!node.path("start_year").isInt()) {
        throw new IOException("No start_year in terms_json: " + termsJson);
      }
      JsonNode end = node.path("end_year");
      terms.add(
          new Term(senate, node.path("start_year").asInt(),
              end.isInt() ? Integer.valueOf(end.asInt()) : null));
    }
    return terms;
  }

  /**
   * Whether {@code position} declares the seat described by {@code terms}.
   *
   * @param position the covered position as filed
   * @param firstFiledYear the first year a filing carried this text
   * @param terms the member's service
   * @param stateName the member's state
   */
  static boolean fits(String position, int firstFiledYear, List<Term> terms, String stateName) {
    boolean anyEnded = false;
    for (Term term : terms) {
      if (term.end == null) {
        // A sitting member cannot be a registered lobbyist.
        return false;
      }
      anyEnded |= term.end <= firstFiledYear;
    }
    if (!anyEnded) {
      return false;
    }
    for (String clause : clauses(position)) {
      if (clauseFits(clause, firstFiledYear, terms, stateName)) {
        return true;
      }
    }
    return false;
  }

  private static String normalize(String position) {
    return position.toLowerCase(Locale.ROOT)
        .replace('\u2013', '-').replace('\u2014', '-').replace('\u2019', '\'')
        .replaceAll("[^\\x00-\\x7f]", " ")
        .replaceAll("\\bu\\s*\\.\\s*s\\b\\s*\\.?", "us ")
        .replaceAll("\\bunited states\\b", "us")
        .replaceAll("'s\\b", "");
  }

  /** Splits on semicolons and line breaks, and between two positions separated only by dates. */
  private static List<String> clauses(String position) {
    List<String> out = new ArrayList<String>();
    for (String part : normalize(position).split("[;\\r\\n]")) {
      Matcher m = YEAR_RANGE.matcher(part);
      boolean datesFirst = false;
      List<Integer> cuts = new ArrayList<Integer>();
      while (m.find()) {
        if (cuts.isEmpty() && part.substring(0, m.start()).replaceAll("[^a-z]", "").isEmpty()) {
          datesFirst = true;
        }
        cuts.add(datesFirst ? m.start() : m.end());
      }
      int from = 0;
      for (int cut : cuts) {
        out.add(part.substring(from, cut));
        from = cut;
      }
      out.add(part.substring(from));
    }
    return out;
  }

  private static boolean clauseFits(String clause, int firstFiledYear, List<Term> terms,
      String stateName) {
    List<int[]> ranges = new ArrayList<int[]>();
    Matcher range = YEAR_RANGE.matcher(clause);
    while (range.find()) {
      ranges.add(
          new int[] {Integer.parseInt(range.group(1)), Integer.parseInt(range.group(2))});
    }
    Set<String> states = new HashSet<String>();
    Matcher state = STATE.matcher(clause);
    while (state.find()) {
      states.add(state.group(1));
    }
    String rest = STATE.matcher(YEAR_RANGE.matcher(clause).replaceAll(" ")).replaceAll(" ");
    rest = DISTRICT_CODE.matcher(rest).replaceAll(" ");
    Set<String> words = new HashSet<String>();
    for (String word : rest.split("[^a-z]+")) {
      if (!word.isEmpty()) {
        words.add(word);
      }
    }
    if (words.isEmpty() || !SEAT_WORDS.containsAll(words)) {
      return false;
    }
    boolean inState = states.equals(Collections.singleton(stateName.toLowerCase(Locale.ROOT)));
    if (!states.isEmpty() && !inState) {
      return false;
    }

    boolean us = words.contains("us");
    boolean member = words.contains("member") || words.contains("mbr");
    boolean congress = words.contains("congress") || words.contains("cong");
    boolean congressman = words.contains("congressman") || words.contains("congresswoman")
        || words.contains("congressperson");
    boolean representative = words.contains("representative");
    boolean house = words.contains("house");
    boolean senator = words.contains("senator");
    boolean senate = words.contains("senate");

    // Without "US", a House or Senate named with a state is that state's legislature.
    boolean federalHouse = house && (us || states.isEmpty());
    boolean houseSeat = congressman || representative && (us || federalHouse)
        || member && federalHouse;
    boolean senateSeat = us && (senator || member && senate);
    boolean eitherSeat = member && congress;
    if (!houseSeat && !senateSeat && !eitherSeat) {
      // A bare "US House of Representatives" may be an employer. It counts as the seat only with
      // the member's own dates or state beside it.
      if (!us || ranges.isEmpty() && !inState) {
        return false;
      }
      houseSeat = house;
      senateSeat = senate;
      eitherSeat = congress;
    }
    return eitherSeat && serviceFits(terms, null, ranges, firstFiledYear)
        || houseSeat && serviceFits(terms, Boolean.FALSE, ranges, firstFiledYear)
        || senateSeat && serviceFits(terms, Boolean.TRUE, ranges, firstFiledYear);
  }

  /** Whether the member has finished service in the chamber (either when null) on those dates. */
  private static boolean serviceFits(List<Term> terms, Boolean senate, List<int[]> ranges,
      int firstFiledYear) {
    int first = Integer.MAX_VALUE;
    int last = Integer.MIN_VALUE;
    boolean ended = false;
    List<int[]> spans = new ArrayList<int[]>();
    for (Term term : terms) {
      if (senate != null && senate.booleanValue() != term.senate) {
        continue;
      }
      spans.add(new int[] {term.start, term.end});
      first = Math.min(first, term.start);
      last = Math.max(last, term.end);
      ended |= term.end <= firstFiledYear;
    }
    if (!ended) {
      return false;
    }
    if (ranges.isEmpty()) {
      return true;
    }
    spans.add(new int[] {first, last});
    for (int[] range : ranges) {
      for (int[] span : spans) {
        boolean overlaps = range[0] <= span[1] && range[1] >= span[0];
        boolean near = Math.abs(range[0] - span[0]) <= YEAR_TOLERANCE
            || Math.abs(range[1] - span[1]) <= YEAR_TOLERANCE;
        if (overlaps && near) {
          return true;
        }
      }
    }
    return false;
  }
}
