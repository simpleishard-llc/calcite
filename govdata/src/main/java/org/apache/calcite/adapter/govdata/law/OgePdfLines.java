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

  /** Words whose baselines differ by no more than this many points are on one line. */
  private static final float LINE_TOLERANCE = 3f;

  /** A word and the horizontal position it starts at. */
  static final class Word {
    final float x;
    final String text;

    Word(float x, String text) {
      this.x = x;
      this.text = text;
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
      final List<float[]> ys = new ArrayList<float[]>();
      final List<Word> words = new ArrayList<Word>();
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
            ys.add(new float[] {start.getYDirAdj(), words.size()});
            words.add(new Word(start.getXDirAdj(), word.toString()));
            word.setLength(0);
          }
        }
      };
      stripper.setSortByPosition(true);
      for (int page = 1; page <= document.getNumberOfPages(); page++) {
        ys.clear();
        words.clear();
        stripper.setStartPage(page);
        stripper.setEndPage(page);
        stripper.getText(document);
        sink.page(lines(ys, words));
      }
    }
  }

  private static List<Line> lines(List<float[]> ys, List<Word> words) {
    List<float[]> sorted = new ArrayList<float[]>(ys);
    Collections.sort(sorted, new Comparator<float[]>() {
      @Override public int compare(float[] a, float[] b) {
        return Float.compare(a[0], b[0]);
      }
    });
    List<Line> lines = new ArrayList<Line>();
    List<Word> current = new ArrayList<Word>();
    float y = 0;
    for (float[] entry : sorted) {
      if (!current.isEmpty() && entry[0] - y > LINE_TOLERANCE) {
        lines.add(line(y, current));
        current = new ArrayList<Word>();
      }
      if (current.isEmpty()) {
        y = entry[0];
      }
      current.add(words.get((int) entry[1]));
    }
    if (!current.isEmpty()) {
      lines.add(line(y, current));
    }
    return lines;
  }

  private static Line line(float y, List<Word> words) {
    Collections.sort(words, new Comparator<Word>() {
      @Override public int compare(Word a, Word b) {
        return Float.compare(a.x, b.x);
      }
    });
    return new Line(y, words);
  }
}
