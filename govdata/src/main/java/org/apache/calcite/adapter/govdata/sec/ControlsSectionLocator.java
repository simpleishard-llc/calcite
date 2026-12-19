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
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.NodeTraversor;
import org.jsoup.select.NodeVisitor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Locates the Controls and Procedures section (10-K Item 9A, 10-Q Part I Item 4) of a filing.
 *
 * <p>Filers lay the heading out across table cells or sibling blocks and split words across
 * inline tags, so the section cannot be found from any single element. The document is read as
 * text lines (one per block, inline text joined as written), the heading is matched across up to
 * {@value #HEADING_SPAN} lines, and the section runs to the next Item or Part heading. Of the
 * places the heading appears (index, cross-reference, body) the one with the longest text wins.
 */
final class ControlsSectionLocator {
  private static final int HEADING_SPAN = 3;

  private static final Pattern PAGE_MARKER =
      Pattern.compile("(?i)(page\\s+)?([A-Z]-)?\\d{1,3}|table\\s+of\\s+contents");
  private static final Pattern CROSS_REFERENCE =
      Pattern.compile("(?i)^[\\s,.\"\u201c\u201d'\u2019)]*(of|in|above|below)\\b");
  private static final Pattern LEADING_PUNCTUATION =
      Pattern.compile("^[\\s.,:;/|\u2013\u2014-]+");

  private static final Pattern HEADING_10K = heading("9\\s*\\(?a\\)?(\\s*\\(t\\))?");
  private static final Pattern HEADING_10Q = heading("4(\\s*\\(?t\\)?)?");
  private static final Pattern STOP_10K = Pattern.compile(
      "(?i)^(part\\s*iii\\b|item\\s*(9\\s*\\(?[bc]\\)?|10)(?![a-z0-9])(?!\\s+of\\b)|signatures$)");
  private static final Pattern STOP_10Q = Pattern.compile(
      "(?i)^(part\\s*ii(\\s*[.,:\u2013\u2014-]|\\s+other\\b|$)"
          + "|item\\s*(1a?|2|5|6)(?![a-z0-9])(?!\\s+of\\b)|signatures$)");

  private ControlsSectionLocator() {
  }

  private static Pattern heading(String item) {
    return Pattern.compile("(?i)^(part\\s+i{1,2}\\b[\\s.,:;/|\u2013\u2014-]*"
        + "(financial\\s+information\\s*)?)?item\\s*" + item
        + "(?![a-z0-9])[\\s.,:;/|\u2013\u2014-]*(evaluation\\s+of\\s+)?(our\\s+)?"
        + "(disclosure\\s+)?controls\\s*(and|&)\\s*procedures");
  }

  private static final class Line {
    final String text;
    final boolean bold;

    Line(String text, boolean bold) {
      this.text = text;
      this.bold = bold;
    }
  }

  /**
   * Returns the section as sibling paragraph elements, bold lines kept bold so the chunker reads
   * them as subsection headings; null when the filing has no such section.
   */
  static Element locate(Document doc, boolean is10Q) {
    List<Line> lines = lines(doc);
    Pattern heading = is10Q ? HEADING_10Q : HEADING_10K;
    Pattern stop = is10Q ? STOP_10Q : STOP_10K;
    List<Line> best = new ArrayList<>();
    int bestLength = 0;
    for (int i = 0; i < lines.size(); i++) {
      List<Line> body = bodyAfterHeading(lines, i, heading, stop);
      int length = 0;
      for (Line line : body) {
        length += line.text.length();
      }
      if (length > bestLength) {
        best = body;
        bestLength = length;
      }
    }
    if (best.isEmpty()) {
      return null;
    }
    Element container = new Element("div");
    for (Line line : best) {
      Element paragraph = container.appendElement("p");
      (line.bold ? paragraph.appendElement("b") : paragraph).appendText(line.text);
    }
    return container.child(0);
  }

  private static List<Line> bodyAfterHeading(List<Line> lines, int start, Pattern heading,
      Pattern stop) {
    List<Line> body = new ArrayList<>();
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
        body.add(new Line(rest, false));
      }
      for (int i = end + 1; i < lines.size(); i++) {
        Line line = lines.get(i);
        if (stop.matcher(line.text).find()) {
          break;
        }
        if (!PAGE_MARKER.matcher(line.text).matches()) {
          body.add(line);
        }
      }
      return body;
    }
    return body;
  }

  private static List<Line> lines(Document doc) {
    final List<Line> lines = new ArrayList<>();
    final StringBuilder text = new StringBuilder();
    final boolean[] allBold = {true};
    final Runnable flush = new Runnable() {
      @Override public void run() {
        // \p{Z} covers the typographic spaces (thin, em, no-break) that \s does not.
        String line = text.toString().replace("\u200b", "")
            .replaceAll("[\\s\\p{Z}]+", " ").trim();
        if (!line.isEmpty()) {
          lines.add(new Line(line, allBold[0]));
        }
        text.setLength(0);
        allBold[0] = true;
      }
    };
    NodeTraversor.traverse(new NodeVisitor() {
      @Override public void head(Node node, int depth) {
        if (node instanceof TextNode) {
          String value = ((TextNode) node).getWholeText();
          if (!value.trim().isEmpty() && !isBold(node)) {
            allBold[0] = false;
          }
          text.append(value);
        } else if (isBlock(node)) {
          flush.run();
        }
      }

      @Override public void tail(Node node, int depth) {
        if (isBlock(node)) {
          flush.run();
        } else if (node instanceof Element
            && ("td".equals(tag(node)) || "th".equals(tag(node)))) {
          text.append(' ');
        }
      }
    }, doc.body());
    flush.run();
    return lines;
  }

  private static String tag(Node node) {
    return node.nodeName().toLowerCase(Locale.ROOT);
  }

  private static boolean isBlock(Node node) {
    return node instanceof Element
        && tag(node).matches("p|div|tr|table|li|ul|ol|h[1-6]|br|hr|center|blockquote|section");
  }

  private static boolean isBold(Node node) {
    for (Node current = node.parent(); current != null; current = current.parent()) {
      if ("b".equals(tag(current)) || "strong".equals(tag(current))
          || current.attr("style").matches("(?is).*font-weight\\s*:\\s*(bold|[789]00).*")) {
        return true;
      }
    }
    return false;
  }
}
