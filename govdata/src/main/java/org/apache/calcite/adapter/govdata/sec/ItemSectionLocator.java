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
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Locates a section that a filing titles by its Item number: Controls and Procedures (10-K Item
 * 9A, 10-Q Part I Item 4) and the Risk Factors of a 10-Q (Part II Item 1A).
 *
 * <p>The document is read as {@link FilingTextLines}, the heading is matched across up to
 * {@value #HEADING_SPAN} lines, and the section runs to the next Item or Part heading. Of the
 * places the heading appears (index, cross-reference, body) the one with the longest text wins.
 */
final class ItemSectionLocator {
  private static final int HEADING_SPAN = 3;

  private static final Pattern CROSS_REFERENCE =
      Pattern.compile("(?i)^[\\s,.\"\u201c\u201d'\u2019)]*(of|in|above|below)\\b");
  private static final Pattern LEADING_PUNCTUATION =
      Pattern.compile("^[\\s.,:;/|\u2013\u2014-]+");

  private static final Pattern HEADING_10K = controlsHeading("9\\s*\\(?a\\)?(\\s*\\(t\\))?");
  private static final Pattern HEADING_10Q = controlsHeading("4(\\s*\\(?t\\)?)?");
  private static final Pattern HEADING_RISK_10Q = heading("1\\s*\\(?a\\)?", "risk\\s+factors");
  private static final Pattern STOP_10K = Pattern.compile(
      "(?i)^(part\\s*iii\\b|item\\s*(9\\s*\\(?[bc]\\)?|10)(?![a-z0-9])(?!\\s+of\\b)|signatures$)");
  private static final Pattern STOP_10Q = Pattern.compile(
      "(?i)^(part\\s*ii(\\s*[.,:\u2013\u2014-]|\\s+other\\b|$)"
          + "|item\\s*(1a?|2|5|6)(?![a-z0-9])(?!\\s+of\\b)|signatures$)");
  private static final Pattern STOP_RISK_10Q = Pattern.compile(
      "(?i)^(item\\s*[2-6](?![a-z0-9])(?!\\s+of\\b)|signatures$|exhibit\\s+index$)");

  private ItemSectionLocator() {
  }

  private static Pattern controlsHeading(String item) {
    return heading(item, "(evaluation\\s+of\\s+)?(our\\s+)?(disclosure\\s+)?"
        + "controls\\s*(and|&)\\s*procedures");
  }

  private static Pattern heading(String item, String title) {
    return Pattern.compile("(?i)^(part\\s+i{1,2}\\b[\\s.,:;/|\u2013\u2014-]*"
        + "((financial|other)\\s+information\\s*)?)?item\\s*" + item
        + "(?![a-z0-9])[\\s.,:;/|\u2013\u2014-]*" + title);
  }

  /** The Controls and Procedures section, or null when the filing has none. */
  static Element controls(Document doc, boolean is10Q) {
    return locate(doc, is10Q ? HEADING_10Q : HEADING_10K, is10Q ? STOP_10Q : STOP_10K);
  }

  /** The Part II Item 1A section of a 10-Q, or null when the filing has none. */
  static Element quarterlyRiskFactors(Document doc) {
    return locate(doc, HEADING_RISK_10Q, STOP_RISK_10Q);
  }

  /**
   * Returns the section as sibling paragraph elements, bold lines kept bold so the chunker reads
   * them as subsection headings.
   */
  private static Element locate(Document doc, Pattern heading, Pattern stop) {
    List<FilingTextLines.Line> lines = FilingTextLines.of(doc);
    List<FilingTextLines.Line> best = new ArrayList<>();
    int bestLength = 0;
    for (int i = 0; i < lines.size(); i++) {
      List<FilingTextLines.Line> body = bodyAfterHeading(lines, i, heading, stop);
      int length = 0;
      for (FilingTextLines.Line line : body) {
        length += line.text.length();
      }
      if (length > bestLength) {
        best = body;
        bestLength = length;
      }
    }
    return best.isEmpty() ? null : FilingTextLines.asParagraphs(best);
  }

  private static List<FilingTextLines.Line> bodyAfterHeading(List<FilingTextLines.Line> lines,
      int start, Pattern heading, Pattern stop) {
    List<FilingTextLines.Line> body = new ArrayList<>();
    StringBuilder joined = new StringBuilder();
    for (int end = start; end < lines.size() && end < start + HEADING_SPAN; end++) {
      int lineStart = joined.length();
      joined.append(lines.get(end).text);
      Matcher match = heading.matcher(joined);
      if (!match.find()) {
        joined.append(' ');
        continue;
      }
      String rest = lines.get(end).text.substring(Math.max(0, match.end() - lineStart));
      if (CROSS_REFERENCE.matcher(rest).find()) {
        return body;
      }
      rest = LEADING_PUNCTUATION.matcher(rest).replaceFirst("");
      if (!rest.isEmpty()) {
        body.add(new FilingTextLines.Line(rest, false, false));
      }
      for (int i = end + 1; i < lines.size(); i++) {
        FilingTextLines.Line line = lines.get(i);
        if (stop.matcher(line.text).find()) {
          break;
        }
        if (!FilingTextLines.PAGE_MARKER.matcher(line.text).matches()) {
          body.add(line);
        }
      }
      return body;
    }
    return body;
  }
}
