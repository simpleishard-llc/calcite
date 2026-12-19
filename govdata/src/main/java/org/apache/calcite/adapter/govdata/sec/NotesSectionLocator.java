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
package org.apache.calcite.adapter.govdata.sec;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Locates the notes to the financial statements (10-K Item 8, 10-Q Part I Item 1) of a filing.
 *
 * <p>The notes start at a "Notes to ... Financial Statements" line and run to the Item 9 (10-K)
 * or Item 2 (10-Q) heading; many filers print them after the signatures instead, where they run to
 * the end. The same heading recurs as a page header and in indexes, so the longest run of text
 * that a heading introduces wins. A filing whose headings introduce no such text starts at its first-note opening after the balance sheet.
 */
final class NotesSectionLocator {
  private static final int HEADING_SPAN = 3;
  private static final int FRONT_WINDOW = 8;
  private static final int MIN_LENGTH = 1000;

  private static final String MONTH = "(january|february|march|april|may|june|july|august"
      + "|september|october|november|december)";
  private static final Pattern HEADING = Pattern.compile(
      "(?i)^((combined|condensed|unaudited|consolidated)\\s+)*(foot)?notes\\s+(to|of)\\s+"
          + "(([\\w\u2019'-]+,?|\\([\\w\\s]{0,30}\\))\\s+){0,7}?financial\\s+statements"
          + "([\\s,.:;*\u2013\u2014-]|\\([^()]{0,100}\\)|unaudited|audited|continued|cont['\u2019]d"
          + "|concluded|((as\\s+(of|at)|for)\\s|" + MONTH + ")[^.]{0,120}\\b(19|20)\\d\\d)*$");
  // A heading followed by the auditor's report or a statement title is an index entry ahead of the
  // financial statements, not the start of the notes.
  private static final Pattern FRONT_MATTER = Pattern.compile(
      "(?i)^(report\\s+of\\s+independent\\b.{0,80}|consent\\s+of\\b.{0,80}"
          + "|((condensed|consolidated|combined)\\s+)*(balance\\s+sheets?|statements?\\s+of\\s+[a-z ,()\u2019'-]{3,80})"
          + "(\\s+(f-)?\\d{1,3})?)$");
  private static final Pattern FIRST_NOTE = Pattern.compile(
      "(?i)^(note\\s*)?1\\s*[.:)\u2013\u2014-]?\\s*(organi[sz]ation|summary\\s+of|basis\\s+of"
          + "|nature\\s+of|description\\s+of|significant\\s+accounting|accounting\\s+policies)\\b.{0,100}");
  private static final Pattern NOTE_NUMBER_ONE =
      Pattern.compile("(?i)^(note\\s*)?1\\s*[.:)]?$");
  private static final Pattern BALANCE_SHEET = Pattern.compile(
      "(?i)\\b(balance\\s+sheets?|statements?\\s+of\\s+(financial\\s+(condition|position)"
          + "|assets))\\b");
  private static final Pattern NOTE_HEADING = Pattern.compile(
      "(?i)^note\\s+(\\d{1,2}|[a-z])\\s*[.:\u2013\u2014-].{0,120}");
  private static final Pattern STOP_10K = Pattern.compile(
      "(?i)^(part\\s*(ii|iii|iv)\\b[\\s.,:\u2013\u2014-]*)?item\\s*(9\\s*(\\([abc]\\)|[abc])?|10)"
          + "(?![a-z0-9])(?!\\s+of\\b)|^(part\\s+iii|signatures|exhibit\\s+index|index\\s+to\\s+exhibits)$");
  private static final Pattern STOP_10Q = Pattern.compile(
      "(?i)^(part\\s+i[\\s.,:\u2013\u2014-]+)?item\\s*[234](?![a-z0-9])(?!\\s+of\\b)"
          + "|^part\\s+ii(?![a-z0-9])[\\s.,:\u2013\u2014-]*(other\\b|item\\b|$)|^signatures$");

  private NotesSectionLocator() {
  }

  /**
   * Returns the notes as sibling paragraph elements, note headings bold so the chunker reads them
   * as subsection headings; null when the filing has no notes.
   */
  static Element locate(Document doc, boolean is10Q) {
    List<FilingTextLines.Line> lines = FilingTextLines.of(doc);
    Pattern stop = is10Q ? STOP_10Q : STOP_10K;
    // Headings that run to the same stop belong to one run of text, the later ones contained in
    // the earlier. Each run is read from its first heading that front matter does not follow.
    Map<Integer, Candidate> runs = new LinkedHashMap<>();
    for (int i = 0; i < lines.size(); i++) {
      int headingEnd = headingEnd(lines, i);
      if (headingEnd < 0) {
        continue;
      }
      int stopAt = stopIndex(lines, headingEnd + 1, stop);
      List<FilingTextLines.Line> body = body(lines, headingEnd + 1, stopAt);
      Candidate candidate = new Candidate(body, beforeFrontMatter(body));
      Candidate current = runs.get(stopAt);
      if (current == null || current.frontMatter && !candidate.frontMatter) {
        runs.put(stopAt, candidate);
      }
    }
    List<FilingTextLines.Line> best = null;
    int bestLength = MIN_LENGTH - 1;
    for (Candidate candidate : runs.values()) {
      int length = length(candidate.body);
      if (length > bestLength) {
        best = candidate.frontMatter ? fromFirstNote(candidate.body) : candidate.body;
        bestLength = length;
      }
    }
    if (best == null) {
      best = headless(lines, stop);
    }
    return best == null ? null : FilingTextLines.asParagraphs(best);
  }

  private static final class Candidate {
    final List<FilingTextLines.Line> body;
    final boolean frontMatter;

    Candidate(List<FilingTextLines.Line> body, boolean frontMatter) {
      this.body = body;
      this.frontMatter = frontMatter;
    }
  }

  private static int stopIndex(List<FilingTextLines.Line> lines, int from, Pattern stop) {
    int i = from;
    while (i < lines.size()
        && !(lines.get(i).text.length() < 200 && stop.matcher(lines.get(i).text).find())) {
      i++;
    }
    return i;
  }

  /** Index of the last line of a heading starting at {@code start}, or -1. */
  private static int headingEnd(List<FilingTextLines.Line> lines, int start) {
    if (!lines.get(start).text.regionMatches(true, 0, "notes", 0, 5)
        && !lines.get(start).text.matches("(?i)(combined|condensed|unaudited|consolidated|footnotes).*")) {
      return -1;
    }
    StringBuilder joined = new StringBuilder();
    for (int end = start; end < lines.size() && end < start + HEADING_SPAN; end++) {
      joined.append(lines.get(end).text);
      if (HEADING.matcher(joined).matches()) {
        return end;
      }
      joined.append(' ');
    }
    return -1;
  }

  /** The lines of [from, to), without page headers and page numbers. */
  private static List<FilingTextLines.Line> body(List<FilingTextLines.Line> lines, int from,
      int to) {
    List<FilingTextLines.Line> body = new ArrayList<>();
    for (FilingTextLines.Line line : lines.subList(from, to)) {
      if (FilingTextLines.PAGE_MARKER.matcher(line.text).matches()
          || HEADING.matcher(line.text).matches()) {
        continue;
      }
      // A bold table row is a total or a column header, not a heading: it stays in the text.
      boolean isHeading = NOTE_HEADING.matcher(line.text).matches() || line.bold && !line.inTable;
      body.add(new FilingTextLines.Line(line.text, isHeading, line.inTable));
    }
    return body;
  }

  private static List<FilingTextLines.Line> headless(List<FilingTextLines.Line> lines,
      Pattern stop) {
    boolean afterBalanceSheet = false;
    for (int i = 0; i < lines.size(); i++) {
      String text = lines.get(i).text;
      // The note number and its title may sit in separate table cells or blocks.
      String withNext = i + 1 < lines.size() ? text + " " + lines.get(i + 1).text : text;
      if (afterBalanceSheet && (FIRST_NOTE.matcher(text).matches()
          || NOTE_NUMBER_ONE.matcher(text).matches() && FIRST_NOTE.matcher(withNext).matches())) {
        List<FilingTextLines.Line> body = body(lines, i, stopIndex(lines, i, stop));
        if (length(body) >= MIN_LENGTH) {
          return body;
        }
      }
      afterBalanceSheet |= BALANCE_SHEET.matcher(text).find();
    }
    return null;
  }

  /** Drops the statements ahead of a first note that carries no notes heading of its own. */
  private static List<FilingTextLines.Line> fromFirstNote(List<FilingTextLines.Line> body) {
    for (int i = 0; i < body.size(); i++) {
      if (FIRST_NOTE.matcher(body.get(i).text).matches()) {
        List<FilingTextLines.Line> notes = body.subList(i, body.size());
        return length(notes) >= MIN_LENGTH ? notes : body;
      }
    }
    return body;
  }

  private static boolean beforeFrontMatter(List<FilingTextLines.Line> body) {
    for (int i = 0; i < body.size() && i < FRONT_WINDOW; i++) {
      if (FRONT_MATTER.matcher(body.get(i).text).matches()) {
        return true;
      }
    }
    return false;
  }

  private static int length(List<FilingTextLines.Line> body) {
    int length = 0;
    for (FilingTextLines.Line line : body) {
      length += line.text.length();
    }
    return length;
  }
}
