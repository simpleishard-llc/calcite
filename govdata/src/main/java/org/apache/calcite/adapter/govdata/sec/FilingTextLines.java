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
import java.util.regex.Pattern;

/**
 * Reads a filing as text lines, one per block with inline text joined as written. Filers lay
 * headings out across table cells or sibling blocks and split words across inline tags, so a
 * section cannot be found from any single element.
 */
final class FilingTextLines {
  static final Pattern PAGE_MARKER =
      Pattern.compile("(?i)(page\\s+)?([A-Z]-)?\\d{1,3}|table\\s+of\\s+contents");

  private FilingTextLines() {
  }

  static final class Line {
    final String text;
    final boolean bold;
    final boolean inTable;

    Line(String text, boolean bold, boolean inTable) {
      this.text = text;
      this.bold = bold;
      this.inTable = inTable;
    }
  }

  static List<Line> of(Document doc) {
    final List<Line> lines = new ArrayList<>();
    final StringBuilder text = new StringBuilder();
    final boolean[] allBold = {true};
    final boolean[] inTable = {false};
    final Runnable flush = new Runnable() {
      @Override public void run() {
        // \p{Z} covers the typographic spaces (thin, em, no-break) that \s does not.
        String line = text.toString().replace("\u200b", "")
            .replaceAll("[\\s\\p{Z}]+", " ").trim();
        if (!line.isEmpty()) {
          lines.add(new Line(line, allBold[0], inTable[0]));
        }
        text.setLength(0);
        allBold[0] = true;
        inTable[0] = false;
      }
    };
    NodeTraversor.traverse(new NodeVisitor() {
      @Override public void head(Node node, int depth) {
        if (node instanceof TextNode) {
          String value = ((TextNode) node).getWholeText();
          if (!value.trim().isEmpty() && !isBold(node)) {
            allBold[0] = false;
          }
          if (!value.trim().isEmpty() && isInTable(node)) {
            inTable[0] = true;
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

  private static boolean isInTable(Node node) {
    for (Node current = node.parent(); current != null; current = current.parent()) {
      if ("table".equals(tag(current))) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns the lines as sibling paragraph elements, heading lines bold so the chunker reads them
   * as subsection headings.
   */
  static Element asParagraphs(List<Line> lines) {
    Element container = new Element("div");
    for (Line line : lines) {
      Element paragraph = container.appendElement("p");
      (line.bold ? paragraph.appendElement("b") : paragraph).appendText(line.text);
    }
    return container.child(0);
  }
}
