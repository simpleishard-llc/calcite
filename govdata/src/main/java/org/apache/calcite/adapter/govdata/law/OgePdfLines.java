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
package org.apache.calcite.adapter.govdata.law;

import org.apache.pdfbox.io.MemoryUsageSetting;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Streams a PDF one page at a time as lines of positioned words, top to bottom and left to right.
 * The 278 reports are tables, so a parser needs each word's horizontal position to know its column.
 */
final class OgePdfLines {

  /**
   * Neighbouring words whose baselines differ by no more than this many points are on one line;
   * the reports set their lines at least 9 points apart.
   */
  private static final float LINE_TOLERANCE = 4.5f;

  /** A word and the horizontal position it starts at. */
  static final class Word {
    final float x;
    final String text;

    Word(float x, String text) {
      this.x = x;
      this.text = text;
    }
  }

  /** A word with its baseline, before it is assigned to a line. */
  static final class PlacedWord {
    final float y;
    final Word word;

    PlacedWord(float y, Word word) {
      this.y = y;
      this.word = word;
    }
  }

  /** The words sharing one baseline, in reading order. */
  static final class Line {
    final float y;
    final List<Word> words;

    Line(float y, List<Word> words) {
      this.y = y;
      this.words = words;
    }

    String text() {
      StringBuilder out = new StringBuilder();
      for (Word word : words) {
        if (out.length() > 0) {
          out.append(' ');
        }
        out.append(word.text);
      }
      return out.toString();
    }
  }

  /** Receives the lines of each page, in page order. */
  interface PageSink {
    void page(List<Line> lines);
  }

  private OgePdfLines() {
  }

  /** Reads every page of the PDF; the document is buffered in temp files, not on the heap. */
  static void forEachPage(File pdf, PageSink sink) throws IOException {
    try (PDDocument document = PDDocument.load(pdf, MemoryUsageSetting.setupTempFileOnly())) {
      final List<PlacedWord> words = new ArrayList<PlacedWord>();
      PDFTextStripper stripper = new PDFTextStripper() {
        @Override protected void writeString(String text, List<TextPosition> positions) {
          StringBuilder word = new StringBuilder();
          TextPosition start = null;
          for (TextPosition p : positions) {
            String c = p.getUnicode();
            if (c.trim().isEmpty() || " ".equals(c)) {
              flush(word, start);
              start = null;
              continue;
            }
            if (start == null) {
              start = p;
            }
            word.append(c);
          }
          flush(word, start);
        }

        @Override protected void writeWordSeparator() {
          // Words are taken from writeString; separators carry no text of their own.
        }

        private void flush(StringBuilder word, TextPosition start) {
          if (word.length() > 0) {
            words.add(new PlacedWord(start.getYDirAdj(),
                new Word(start.getXDirAdj(), word.toString())));
            word.setLength(0);
          }
        }
      };
      stripper.setSortByPosition(true);
      for (int page = 1; page <= document.getNumberOfPages(); page++) {
        words.clear();
        stripper.setStartPage(page);
        stripper.setEndPage(page);
        stripper.getText(document);
        sink.page(lines(words));
      }
    }
  }

  /**
   * Groups words into lines by following each line from left to right: a word joins the line whose
   * rightmost word so far has the nearest baseline, within the tolerance. A scanned page is
   * slightly skewed, so a line's baseline drifts by more than the tolerance from end to end
   * while neighbouring words stay close.
   */
  static List<Line> lines(List<PlacedWord> words) {
    List<PlacedWord> leftToRight = new ArrayList<PlacedWord>(words);
    Collections.sort(leftToRight, new Comparator<PlacedWord>() {
      @Override public int compare(PlacedWord a, PlacedWord b) {
        return Float.compare(a.word.x, b.word.x);
      }
    });
    List<List<PlacedWord>> chains = new ArrayList<List<PlacedWord>>();
    for (PlacedWord placed : leftToRight) {
      List<PlacedWord> nearest = null;
      float distance = LINE_TOLERANCE;
      for (List<PlacedWord> chain : chains) {
        float d = Math.abs(chain.get(chain.size() - 1).y - placed.y);
        if (d <= distance) {
          nearest = chain;
          distance = d;
        }
      }
      if (nearest == null) {
        nearest = new ArrayList<PlacedWord>();
        chains.add(nearest);
      }
      nearest.add(placed);
    }
    List<Line> lines = new ArrayList<Line>();
    for (List<PlacedWord> chain : chains) {
      List<Word> lineWords = new ArrayList<Word>();
      for (PlacedWord placed : chain) {
        lineWords.add(placed.word);
      }
      lines.add(new Line(chain.get(0).y, lineWords));
    }
    Collections.sort(lines, new Comparator<Line>() {
      @Override public int compare(Line a, Line b) {
        return Float.compare(a.y, b.y);
      }
    });
    return lines;
  }
}
