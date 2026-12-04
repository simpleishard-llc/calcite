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
package org.apache.calcite.adapter.govdata.fiscal;

import org.apache.pdfbox.contentstream.PDFGraphicsStreamEngine;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.graphics.image.PDImage;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.awt.geom.Point2D;
import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a table typeset by the Government Publishing Office in which every row and column is
 * separated by a ruled line. Cells are located from the rules, not guessed from text spacing, and
 * each page may be set upright or rotated a quarter turn. Anything that does not fit the grid
 * (a missing column rule, a changed header, a dollar figure outside the table) fails the read.
 */
final class EarmarkPdfGrid {

  /** Rules closer than this, in points, are the same rule. */
  private static final float SAME_RULE = 0.8f;
  /** A horizontal rule separates rows when it covers at least this share of the table width. */
  private static final float FULL_WIDTH = 0.98f;
  private static final Pattern DOLLARS = Pattern.compile("\\d{1,3}(,\\d{3})+");
  private static final Pattern ACCENTED = Pattern.compile("(\\p{L})([\u00b4\u02dc])");
  private static final Pattern HYPHENATED = Pattern.compile("\\p{L}+-\\p{L}+");

  private EarmarkPdfGrid() {
  }

  /** One table row: the 1-based page, the 1-based row on that page and the cell texts. */
  static final class GridRow {
    final int page;
    final int rowOnPage;
    final String[] cells;

    GridRow(int page, int rowOnPage, String[] cells) {
      this.page = page;
      this.rowOnPage = rowOnPage;
      this.cells = cells;
    }
  }

  /** A glyph in reading coordinates: u runs along a line of text, v down the page. */
  private static final class Glyph {
    final float u;
    final float v;
    final float width;
    final float size;
    final String text;

    Glyph(float u, float v, float width, float size, String text) {
      this.u = u;
      this.v = v;
      this.width = width;
      this.size = size;
      this.text = text;
    }
  }

  /** A ruled line in reading coordinates. */
  private static final class Rule {
    final float u1;
    final float v1;
    final float u2;
    final float v2;

    Rule(float ua, float va, float ub, float vb) {
      this.u1 = Math.min(ua, ub);
      this.v1 = Math.min(va, vb);
      this.u2 = Math.max(ua, ub);
      this.v2 = Math.max(va, vb);
    }
  }

  /**
   * Reads every data row of the document. {@code header} is the header band of the first page
   * (repeated on most later pages), line by line, with all white space removed; {@code columns}
   * is the number of data columns.
   */
  static List<GridRow> read(byte[] pdf, int columns, String header, String source)
      throws IOException {
    List<int[]> positions = new ArrayList<int[]>();
    List<List<List<String>>> cellLines = new ArrayList<List<List<String>>>();
    try (PDDocument doc = PDDocument.load(pdf)) {
      for (int p = 0; p < doc.getNumberOfPages(); p++) {
        readPage(doc, p, columns, header, source + " page " + (p + 1), positions, cellLines);
      }
    }
    if (cellLines.isEmpty()) {
      throw new IOException(source + ": no table rows");
    }
    Set<String> compounds = compounds(cellLines);
    List<GridRow> rows = new ArrayList<GridRow>(cellLines.size());
    for (int i = 0; i < cellLines.size(); i++) {
      String[] cells = new String[columns];
      for (int c = 0; c < columns; c++) {
        cells[c] = join(cellLines.get(i).get(c), compounds);
      }
      rows.add(new GridRow(positions.get(i)[0], positions.get(i)[1], cells));
    }
    return rows;
  }

  private static void readPage(PDDocument doc, int index, int columns, String header,
      String where, List<int[]> positions, List<List<List<String>>> cellLines)
      throws IOException {
    final List<TextPosition> text = new ArrayList<TextPosition>();
    PDFTextStripper stripper = new PDFTextStripper() {
      @Override protected void processTextPosition(TextPosition position) {
        text.add(position);
      }
    };
    stripper.setStartPage(index + 1);
    stripper.setEndPage(index + 1);
    stripper.getText(doc);
    int upright = 0;
    int quarter = 0;
    for (TextPosition t : text) {
      if (t.getDir() == 0f) {
        upright++;
      } else if (t.getDir() == 90f) {
        quarter++;
      }
    }
    float direction = quarter > upright ? 90f : 0f;
    List<Glyph> glyphs = new ArrayList<Glyph>();
    for (TextPosition t : text) {
      // Page furniture (folio, typesetter's slug) can run in the other direction.
      if (t.getDir() == direction && !isSpace(t.getUnicode())) {
        glyphs.add(
            new Glyph(t.getXDirAdj(), t.getYDirAdj(), t.getWidthDirAdj(),
                t.getFontSizeInPt(), transcribe(t, where)));
      }
    }
    PDPage page = doc.getPage(index);
    RuleCollector collector = new RuleCollector(page);
    collector.processPage(page);
    List<Rule> horizontal = new ArrayList<Rule>();
    List<Rule> vertical = new ArrayList<Rule>();
    float pageHeight = page.getCropBox().getHeight();
    for (float[] s : collector.segments) {
      Rule r = direction == 0f
          ? new Rule(s[0], pageHeight - s[1], s[2], pageHeight - s[3])
          : new Rule(s[1], s[0], s[3], s[2]);
      if (r.v2 - r.v1 < SAME_RULE) {
        horizontal.add(r);
      } else if (r.u2 - r.u1 < SAME_RULE) {
        vertical.add(r);
      }
    }
    if (horizontal.isEmpty()) {
      throw new IOException(where + ": no table rules");
    }
    float left = Float.MAX_VALUE;
    float right = -Float.MAX_VALUE;
    for (Rule r : horizontal) {
      left = Math.min(left, r.u1);
      right = Math.max(right, r.u2);
    }
    List<Float> separators = fullWidthRules(horizontal, right - left);
    if (separators.isEmpty()) {
      throw new IOException(where + ": no row rules");
    }
    StringBuilder firstBand = new StringBuilder();
    if (separators.size() > 1) {
      for (String line : lines(within(glyphs, -10000f, 10000f, separators.get(0),
          separators.get(1)))) {
        firstBand.append(line);
      }
    }
    String found = firstBand.toString().replaceAll("\\s+", "");
    boolean headed = header.equals(found);
    if (index == 0 && !headed) {
      throw new IOException(where + ": header is '" + found + "', expected '" + header + "'");
    }
    // Some later pages carry the table on without repeating the header, and then draw no rule
    // above the first row: that row starts where the column rules do.
    if (!headed) {
      float top = Float.MAX_VALUE;
      for (Rule r : vertical) {
        top = Math.min(top, r.v1);
      }
      if (top < separators.get(0) - SAME_RULE) {
        separators.add(0, top);
      }
    }
    if (separators.size() < 2) {
      throw new IOException(where + ": no complete row");
    }
    requireNoAmount(within(glyphs, -10000f, 10000f, -10000f, separators.get(0)),
        where + ": amount above the first row rule");
    for (int band = headed ? 1 : 0; band + 1 < separators.size(); band++) {
      float top = separators.get(band);
      float bottom = separators.get(band + 1);
      List<Float> bounds = columnRules(vertical, left, right, (top + bottom) / 2);
      if (bounds.size() != columns + 1) {
        throw new IOException(where + " row " + band + ": " + (bounds.size() - 1)
            + " columns, expected " + columns);
      }
      List<List<String>> row = new ArrayList<List<String>>(columns);
      for (int c = 0; c < columns; c++) {
        row.add(lines(within(glyphs, bounds.get(c), bounds.get(c + 1), top, bottom)));
      }
      positions.add(new int[] {index + 1, headed ? band : band + 1});
      cellLines.add(row);
    }
    float last = separators.get(separators.size() - 1);
    requireNoAmount(within(glyphs, -10000f, 10000f, last, 10000f),
        where + ": amount below the last row rule");
  }

  private static void requireNoAmount(List<Glyph> glyphs, String what) throws IOException {
    for (String line : lines(glyphs)) {
      Matcher stray = DOLLARS.matcher(line);
      if (stray.find()) {
        throw new IOException(what + ": " + stray.group());
      }
    }
  }

  private static boolean isSpace(String s) {
    for (int i = 0; i < s.length(); i++) {
      if (!Character.isSpaceChar(s.charAt(i))) {
        return false;
      }
    }
    return true;
  }

  /**
   * A glyph's text. GPO's special sort font has no Unicode map; its two glyphs used in these
   * tables are transcribed from the printed page, and any other unmapped glyph fails the read.
   */
  private static String transcribe(TextPosition t, String where) throws IOException {
    String s = t.getUnicode();
    if (s.charAt(0) >= ' ') {
      return s;
    }
    if (t.getFont().getName().endsWith("Gpospec5")) {
      if (s.charAt(0) == 2) {
        return "\u010c";
      }
      if (s.charAt(0) == 3) {
        return "\u0259";
      }
    }
    throw new IOException(where + ": unmapped glyph " + (int) s.charAt(0) + " in font "
        + t.getFont().getName());
  }

  /**
   * GPO sets an accent as a separate mark: after its letter, or before a dotless i. This
   * recombines the two.
   */
  static String composeAccents(String line) {
    Matcher m = ACCENTED.matcher(
        line.replace("\u00b4\u0131", "\u00ed").replace("\u0131\u00b4", "\u00ed"));
    StringBuffer sb = new StringBuffer();
    while (m.find()) {
      String mark = "\u00b4".equals(m.group(2)) ? "\u0301" : "\u0303";
      m.appendReplacement(sb, Normalizer.normalize(m.group(1) + mark, Normalizer.Form.NFC));
    }
    m.appendTail(sb);
    return sb.toString();
  }

  private static List<Float> fullWidthRules(List<Rule> horizontal, float width) {
    List<Rule> sorted = new ArrayList<Rule>(horizontal);
    Collections.sort(sorted, new Comparator<Rule>() {
      @Override public int compare(Rule a, Rule b) {
        return Float.compare(a.v1, b.v1);
      }
    });
    List<Float> result = new ArrayList<Float>();
    int start = 0;
    while (start < sorted.size()) {
      int end = start + 1;
      while (end < sorted.size() && sorted.get(end).v1 - sorted.get(end - 1).v1 < SAME_RULE) {
        end++;
      }
      // A rule may be drawn as one stroke or as one stroke per column.
      List<Rule> level = new ArrayList<Rule>(sorted.subList(start, end));
      Collections.sort(level, new Comparator<Rule>() {
        @Override public int compare(Rule a, Rule b) {
          return Float.compare(a.u1, b.u1);
        }
      });
      float covered = 0;
      float reached = -Float.MAX_VALUE;
      for (Rule r : level) {
        if (r.u2 > reached) {
          covered += r.u2 - Math.max(r.u1, reached);
          reached = r.u2;
        }
      }
      if (covered >= width * FULL_WIDTH) {
        result.add(sorted.get(start).v1);
      }
      start = end;
    }
    return result;
  }

  private static List<Float> columnRules(List<Rule> vertical, float left, float right, float v) {
    List<Float> all = new ArrayList<Float>();
    all.add(left);
    all.add(right);
    for (Rule r : vertical) {
      if (r.v1 <= v && r.v2 >= v) {
        all.add(r.u1);
      }
    }
    Collections.sort(all);
    List<Float> distinct = new ArrayList<Float>();
    for (Float u : all) {
      if (distinct.isEmpty() || u - distinct.get(distinct.size() - 1) > SAME_RULE * 2) {
        distinct.add(u);
      }
    }
    return distinct;
  }

  private static List<Glyph> within(List<Glyph> glyphs, float left, float right, float top,
      float bottom) {
    List<Glyph> inside = new ArrayList<Glyph>();
    for (Glyph g : glyphs) {
      float u = g.u + g.width / 2;
      float v = g.v - g.size * 0.3f;
      if (u > left && u <= right && v > top && v <= bottom) {
        inside.add(g);
      }
    }
    return inside;
  }

  /** The glyphs as lines of text, top to bottom. */
  private static List<String> lines(List<Glyph> glyphs) {
    List<Glyph> sorted = new ArrayList<Glyph>(glyphs);
    Collections.sort(sorted, new Comparator<Glyph>() {
      @Override public int compare(Glyph a, Glyph b) {
        return Float.compare(a.v, b.v);
      }
    });
    List<String> result = new ArrayList<String>();
    int start = 0;
    while (start < sorted.size()) {
      int end = start + 1;
      while (end < sorted.size() && sorted.get(end).v - sorted.get(end - 1).v < 2f) {
        end++;
      }
      List<Glyph> line = new ArrayList<Glyph>(sorted.subList(start, end));
      Collections.sort(line, new Comparator<Glyph>() {
        @Override public int compare(Glyph a, Glyph b) {
          return Float.compare(a.u, b.u);
        }
      });
      StringBuilder sb = new StringBuilder();
      float reached = Float.NaN;
      for (Glyph g : line) {
        // Words are told apart by position: justified lines widen the gap without a space glyph.
        if (!Float.isNaN(reached) && g.u - reached > g.size * 0.15f) {
          sb.append(' ');
        }
        sb.append(g.text);
        reached = g.u + g.width;
      }
      String s = EarmarkSheets.clean(composeAccents(sb.toString()));
      if (s != null) {
        result.add(s);
      }
      start = end;
    }
    return result;
  }

  /** Hyphenated words the document prints within one line, lower-cased. */
  private static Set<String> compounds(List<List<List<String>>> rows) {
    Set<String> found = new HashSet<String>();
    for (List<List<String>> row : rows) {
      for (List<String> cell : row) {
        for (String line : cell) {
          Matcher m = HYPHENATED.matcher(line);
          while (m.find()) {
            found.add(m.group().toLowerCase(Locale.ROOT));
          }
        }
      }
    }
    return found;
  }

  /**
   * Joins a cell's lines. A hyphen at a line end followed by a lower-case letter is a typesetting
   * break and is removed, unless the document prints the same word hyphenated within a line.
   * Nothing is inserted after a line that ends in a hyphen, dash or slash.
   */
  static String join(List<String> lines, Set<String> compounds) {
    if (lines.isEmpty()) {
      return null;
    }
    StringBuilder sb = new StringBuilder(lines.get(0));
    for (int i = 1; i < lines.size(); i++) {
      String next = lines.get(i);
      char end = sb.charAt(sb.length() - 1);
      if (end == '-' && Character.isLowerCase(next.charAt(0))
          && !compounds.contains(brokenWord(sb, next))) {
        sb.setLength(sb.length() - 1);
      } else if (end != '-' && end != '—' && end != '/') {
        sb.append(' ');
      }
      sb.append(next);
    }
    return sb.toString();
  }

  /** The hyphenated word that a line break split, lower-cased. */
  private static String brokenWord(CharSequence head, String tail) {
    int start = head.length() - 1;
    while (start > 0 && Character.isLetter(head.charAt(start - 1))) {
      start--;
    }
    int stop = 0;
    while (stop < tail.length() && Character.isLetter(tail.charAt(stop))) {
      stop++;
    }
    return (head.subSequence(start, head.length()) + tail.substring(0, stop))
        .toLowerCase(Locale.ROOT);
  }

  /** Collects the straight strokes of a page as {@code {x1, y1, x2, y2}} in user space. */
  private static final class RuleCollector extends PDFGraphicsStreamEngine {
    final List<float[]> segments = new ArrayList<float[]>();
    private final List<float[]> path = new ArrayList<float[]>();
    private Point2D current = new Point2D.Float();

    RuleCollector(PDPage page) {
      super(page);
    }

    @Override public void moveTo(float x, float y) {
      current = new Point2D.Float(x, y);
    }

    @Override public void lineTo(float x, float y) {
      path.add(new float[] {(float) current.getX(), (float) current.getY(), x, y});
      current = new Point2D.Float(x, y);
    }

    @Override public void strokePath() {
      segments.addAll(path);
      path.clear();
    }

    @Override public void fillAndStrokePath(int windingRule) {
      strokePath();
    }

    @Override public void fillPath(int windingRule) {
      path.clear();
    }

    @Override public void endPath() {
      path.clear();
    }

    @Override public Point2D getCurrentPoint() {
      return current;
    }

    @Override public void appendRectangle(Point2D p0, Point2D p1, Point2D p2, Point2D p3) {
      current = p0;
    }

    @Override public void curveTo(float x1, float y1, float x2, float y2, float x3, float y3) {
      current = new Point2D.Float(x3, y3);
    }

    @Override public void closePath() {
      // closing strokes are not table rules
    }

    @Override public void clip(int windingRule) {
      // clipping does not affect where rules are drawn
    }

    @Override public void drawImage(PDImage image) {
      // images carry no rules
    }

    @Override public void shadingFill(COSName shadingName) {
      // shading carries no rules
    }
  }
}
