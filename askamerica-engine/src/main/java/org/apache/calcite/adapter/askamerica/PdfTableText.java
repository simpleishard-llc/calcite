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
package org.apache.calcite.adapter.askamerica;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Position-aware PDF text extraction for web_fetch. Plain {@code PDFTextStripper} output flattens
 * a table: a blank cell leaves no trace (so the values after it shift one column left), cells run
 * together and column headers come out of order. This stripper keeps every word's x-position,
 * groups words into cells by gap width, and for a run of rows with several cells aligns each row
 * to the column anchors of the widest row, emitting {@link #BLANK} for a column the row leaves
 * empty. A row whose cells cannot be matched to the anchors is left as read and reported in
 * {@link #notes()}.
 */
final class PdfTableText extends PDFTextStripper {
  /** Marker for a table cell that is empty in the PDF. */
  static final String BLANK = "[blank]";
  static final String SEP = " | ";
  private static final double Y_TOLERANCE = 2.0;
  /** A gap wider than this many average character widths separates two cells. */
  private static final double CELL_GAP_CHARS = 1.5;
  private static final int MIN_TABLE_CELLS = 3;

  /** One run of text on a line. */
  static final class Cell {
    final String text;
    final double x0;
    final double x1;

    Cell(String text, double x0, double x1) {
      this.text = text;
      this.x0 = x0;
      this.x1 = x1;
    }

    double center() {
      return (x0 + x1) / 2;
    }
  }

  private static final class Word {
    final String text;
    final double x0;
    final double x1;
    final double y;
    final double charWidth;

    Word(String text, double x0, double x1, double y, double charWidth) {
      this.text = text;
      this.x0 = x0;
      this.x1 = x1;
      this.y = y;
      this.charWidth = charWidth;
    }
  }

  private final List<Word> pageWords = new ArrayList<>();
  private final List<String> notes = new ArrayList<>();

  private PdfTableText() throws IOException {
    super();
    setSortByPosition(true);
  }

  /** Extracts pages {@code start..end} (1-based); table notes are returned via {@code notesOut}. */
  static String extract(PDDocument doc, int start, int end, List<String> notesOut)
      throws IOException {
    PdfTableText s = new PdfTableText();
    s.setStartPage(start);
    s.setEndPage(end);
    String text = s.getText(doc);
    notesOut.addAll(s.notes);
    return text;
  }

  @Override protected void startPage(org.apache.pdfbox.pdmodel.PDPage page) throws IOException {
    pageWords.clear();
    super.startPage(page);
  }

  @Override protected void writeString(String text, List<TextPosition> positions)
      throws IOException {
    if (positions.isEmpty() || text.trim().isEmpty()) {
      return;
    }
    TextPosition first = positions.get(0);
    TextPosition last = positions.get(positions.size() - 1);
    double x0 = first.getXDirAdj();
    double x1 = last.getXDirAdj() + last.getWidthDirAdj();
    double cw = (x1 - x0) / Math.max(1, positions.size());
    pageWords.add(new Word(text.trim(), x0, x1, first.getYDirAdj(), cw));
  }

  @Override protected void writeLineSeparator() { }

  @Override protected void writeWordSeparator() { }

  @Override protected void writeParagraphSeparator() { }

  @Override protected void endPage(org.apache.pdfbox.pdmodel.PDPage page) throws IOException {
    List<Word> words = new ArrayList<>(pageWords);
    Collections.sort(words, new Comparator<Word>() {
      @Override public int compare(Word a, Word b) {
        return Double.compare(a.y, b.y);
      }
    });
    List<List<Cell>> lines = new ArrayList<>();
    List<Word> row = new ArrayList<>();
    double rowY = Double.NaN;
    for (Word w : words) {
      if (!row.isEmpty() && Math.abs(w.y - rowY) > Y_TOLERANCE) {
        lines.add(toCells(row));
        row = new ArrayList<>();
      }
      if (row.isEmpty()) {
        rowY = w.y;
      }
      row.add(w);
    }
    if (!row.isEmpty()) {
      lines.add(toCells(row));
    }
    int pageNo = getCurrentPageNo();
    for (String n : alignTables(lines, "page " + pageNo, notes)) {
      output.write(n);
      output.write("\n");
    }
    super.endPage(page);
  }

  private static List<Cell> toCells(List<Word> row) {
    Collections.sort(row, new Comparator<Word>() {
      @Override public int compare(Word a, Word b) {
        return Double.compare(a.x0, b.x0);
      }
    });
    List<Cell> cells = new ArrayList<>();
    StringBuilder sb = new StringBuilder();
    double x0 = 0;
    double x1 = 0;
    double prevEnd = Double.NaN;
    for (Word w : row) {
      boolean split = !Double.isNaN(prevEnd) && w.x0 - prevEnd > CELL_GAP_CHARS * w.charWidth;
      if (split) {
        cells.add(new Cell(sb.toString(), x0, x1));
        sb.setLength(0);
      }
      if (sb.length() == 0) {
        x0 = w.x0;
      } else {
        sb.append(' ');
      }
      sb.append(w.text);
      x1 = w.x1;
      prevEnd = w.x1;
    }
    cells.add(new Cell(sb.toString(), x0, x1));
    return cells;
  }

  /**
   * Renders lines of cells as text. Runs of consecutive lines with at least
   * {@link #MIN_TABLE_CELLS} cells are tables: each row is placed on the column anchors of the
   * widest row of its run, with {@link #BLANK} where it has no cell. Lines that cannot be placed
   * are kept as read and a note is added.
   */
  static List<String> alignTables(List<List<Cell>> lines, String where, List<String> notes) {
    List<String> out = new ArrayList<>();
    int i = 0;
    while (i < lines.size()) {
      if (lines.get(i).size() < MIN_TABLE_CELLS) {
        out.add(join(lines.get(i)));
        i++;
        continue;
      }
      int j = i;
      while (j < lines.size() && lines.get(j).size() >= MIN_TABLE_CELLS) {
        j++;
      }
      List<Cell> anchors = lines.get(i);
      for (int k = i; k < j; k++) {
        if (lines.get(k).size() > anchors.size()) {
          anchors = lines.get(k);
        }
      }
      for (int k = i; k < j; k++) {
        List<Cell> line = lines.get(k);
        String placed = line.size() == anchors.size() ? join(line) : place(line, anchors);
        if (placed == null) {
          out.add(join(line));
          notes.add(where + ": row '" + join(line) + "' has " + line.size() + " cells where "
              + "the table has " + anchors.size() + " columns and could not be matched to them; "
              + "a value may belong to a different column");
        } else {
          out.add(placed);
        }
      }
      i = j;
    }
    return out;
  }

  /** Puts each cell of a short row on the nearest anchor; null when two cells want one anchor. */
  private static String place(List<Cell> line, List<Cell> anchors) {
    String[] slots = new String[anchors.size()];
    for (Cell c : line) {
      int best = -1;
      double bestD = Double.MAX_VALUE;
      for (int a = 0; a < anchors.size(); a++) {
        double d = Math.abs(anchors.get(a).center() - c.center());
        if (d < bestD) {
          bestD = d;
          best = a;
        }
      }
      if (slots[best] != null) {
        return null;
      }
      slots[best] = c.text;
    }
    StringBuilder sb = new StringBuilder();
    for (int a = 0; a < slots.length; a++) {
      if (a > 0) {
        sb.append(SEP);
      }
      sb.append(slots[a] == null ? BLANK : slots[a]);
    }
    return sb.toString();
  }

  private static String join(List<Cell> cells) {
    StringBuilder sb = new StringBuilder();
    for (int a = 0; a < cells.size(); a++) {
      if (a > 0) {
        sb.append(SEP);
      }
      sb.append(cells.get(a).text);
    }
    return sb.toString();
  }
}
