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
package org.apache.calcite.adapter.govdata.crime;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.pdfbox.contentstream.PDFGraphicsStreamEngine;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.graphics.image.PDImage;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.awt.geom.Point2D;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses ICE's "List of Deaths in ICE Custody" (10/01/2003 - 06/05/2017), a ruled table on
 * landscape pages. Cells are bounded by the page's drawn rules, so each glyph is assigned to the
 * cell it falls in. In the page's own (unrotated) coordinates, row rules are tall thin rectangles
 * at increasing x and column rules are wide thin rectangles at increasing y.
 */
final class IceDeathListParser {
  private IceDeathListParser() {
  }

  private static final int COLUMNS = 10;
  private static final float THIN = 2.5f;
  private static final float LONG = 300f;
  private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("M/d/yyyy");
  /** The list numbers its rows; the number sits in the name cell. */
  private static final Pattern ROW_NUMBER = Pattern.compile("(?:^|\\s)(\\d{1,3})(?=\\s|$)");
  private static final Pattern TRAILING_STATE = Pattern.compile("^(.*?),\\s*([A-Z]{2})$");

  static void parse(byte[] bytes, String url, ArrayNode out) throws IOException {
    try (PDDocument pdf = PDDocument.load(bytes)) {
      List<Integer> numbers = new ArrayList<>();
      for (int p = 0; p < pdf.getNumberOfPages(); p++) {
        for (String[] cells : rows(pdf, p)) {
          Matcher number = ROW_NUMBER.matcher(cells[0]);
          if (!number.find()) {
            continue; // header and blank rows
          }
          numbers.add(Integer.valueOf(number.group(1)));
          LocalDate death = LocalDate.parse(cells[4], DATE);
          ObjectNode row = out.addObject();
          IceDetentionDeathsTransformer.putDate(row, death);
          row.put("detainee_name", IceDetentionDeathsTransformer.clean(
              ROW_NUMBER.matcher(cells[0]).replaceAll(" ")).replace("- ", "-"));
          putAge(row, cells[2], death);
          row.put("sex", "M".equals(cells[1]) ? "Male" : "F".equals(cells[1]) ? "Female" : null);
          row.putNull("country_of_citizenship");
          row.put("country_of_birth", emptyToNull(cells[3]));
          Matcher at = TRAILING_STATE.matcher(cells[6]);
          row.put("facility_status",
              cells[6].isEmpty() ? "not_named_in_report" : "detention_facility");
          row.put("facility_name", emptyToNull(at.matches() ? at.group(1) : cells[6]));
          row.putNull("facility_city");
          row.put("facility_state", at.matches() ? at.group(2) : null);
          row.putNull("facility_key");
          row.put("death_location", emptyToNull(cells[5]));
          row.put("cause_of_death", emptyToNull(cells[9]));
          row.put("source_series", "death_list_fy2004_2017");
          row.put("report_url", url);
        }
      }
      requireEveryRow(numbers, url);
    }
  }

  /** Fails unless the parsed row numbers are exactly 1..n, so no row was dropped or doubled. */
  private static void requireEveryRow(List<Integer> numbers, String url) throws IOException {
    TreeSet<Integer> distinct = new TreeSet<>(numbers);
    if (numbers.isEmpty() || distinct.size() != numbers.size() || distinct.first() != 1
        || distinct.last() != numbers.size()) {
      throw new IOException("row numbers in " + url + " are not 1..n: " + numbers);
    }
  }

  private static void putAge(ObjectNode row, String birth, LocalDate death) {
    if (birth.matches("\\d{1,2}/\\d{1,2}/\\d{4}")) {
      row.put("age", java.time.Period.between(LocalDate.parse(birth, DATE), death).getYears());
    } else {
      row.putNull("age");
    }
  }

  private static String emptyToNull(String s) {
    return s.isEmpty() ? null : s;
  }

  /** The cell texts of every ruled row on one page. */
  static List<String[]> rows(PDDocument pdf, int pageIndex) throws IOException {
    PDPage page = pdf.getPage(pageIndex);
    Rules rules = new Rules(page);
    rules.processPage(page);
    final List<Float> rowRules = merge(rules.rowRules);
    final List<Float> columnRules = merge(rules.columnRules);
    if (columnRules.isEmpty()) {
      return new ArrayList<>(); // the glossary and blank pages that follow the table
    }
    if (rowRules.size() < 2 || columnRules.size() != COLUMNS + 1) {
      throw new IOException("page " + (pageIndex + 1) + " has " + rowRules.size()
          + " row rules and " + columnRules.size() + " column rules");
    }
    final List<Glyph> glyphs = new ArrayList<>();
    PDFTextStripper stripper = new PDFTextStripper() {
      @Override protected void processTextPosition(TextPosition t) {
        glyphs.add(new Glyph(t.getTextMatrix().getTranslateX(),
            t.getTextMatrix().getTranslateY(), t.getWidthDirAdj(), t.getUnicode()));
      }
    };
    stripper.setStartPage(pageIndex + 1);
    stripper.setEndPage(pageIndex + 1);
    stripper.getText(pdf);
    Collections.sort(glyphs);

    List<String[]> rows = new ArrayList<>();
    for (int r = 0; r + 1 < rowRules.size(); r++) {
      String[] cells = new String[COLUMNS];
      for (int c = 0; c < COLUMNS; c++) {
        StringBuilder text = new StringBuilder();
        Glyph previous = null;
        for (Glyph g : glyphs) {
          if (g.line < rowRules.get(r) || g.line >= rowRules.get(r + 1)
              || g.along < columnRules.get(c) || g.along >= columnRules.get(c + 1)) {
            continue;
          }
          if (previous != null && (g.line - previous.line > THIN
              || g.along - previous.along - previous.width > 1.5f)) {
            text.append(' ');
          }
          text.append(g.text);
          previous = g;
        }
        cells[c] = IceDetentionDeathsTransformer.clean(text.toString().replace('‐', '-'));
      }
      rows.add(cells);
    }
    return rows;
  }

  /** Collapses rules drawn twice (or as both edges of a border) into one boundary. */
  private static List<Float> merge(TreeSet<Float> values) {
    List<Float> merged = new ArrayList<>();
    for (Float v : values) {
      if (merged.isEmpty() || v - merged.get(merged.size() - 1) > 4f) {
        merged.add(v);
      }
    }
    return merged;
  }

  /** One character at its position in unrotated page coordinates. */
  private static final class Glyph implements Comparable<Glyph> {
    private final float line;
    private final float along;
    private final float width;
    private final String text;

    Glyph(float line, float along, float width, String text) {
      this.line = line;
      this.along = along;
      this.width = width;
      this.text = text;
    }

    @Override public int compareTo(Glyph o) {
      int byLine = Integer.compare(Math.round(line), Math.round(o.line));
      return byLine != 0 ? byLine : Float.compare(along, o.along);
    }

    @Override public boolean equals(Object o) {
      return this == o;
    }

    @Override public int hashCode() {
      return System.identityHashCode(this);
    }
  }

  /** Collects the table's drawn rules. */
  private static final class Rules extends PDFGraphicsStreamEngine {
    private final TreeSet<Float> rowRules = new TreeSet<>();
    private final TreeSet<Float> columnRules = new TreeSet<>();

    Rules(PDPage page) {
      super(page);
    }

    @Override public void appendRectangle(Point2D p0, Point2D p1, Point2D p2, Point2D p3) {
      double w = Math.abs(p2.getX() - p0.getX());
      double h = Math.abs(p2.getY() - p0.getY());
      if (w <= THIN && h > LONG) {
        rowRules.add((float) Math.min(p0.getX(), p2.getX()));
      } else if (h <= THIN && w > LONG) {
        columnRules.add((float) Math.min(p0.getY(), p2.getY()));
        // The table's top and bottom borders are drawn in short pieces; column rules span them.
        rowRules.add((float) Math.min(p0.getX(), p2.getX()));
        rowRules.add((float) Math.max(p0.getX(), p2.getX()));
      }
    }

    @Override public void drawImage(PDImage image) {
    }

    @Override public void clip(int windingRule) {
    }

    @Override public void moveTo(float x, float y) {
    }

    @Override public void lineTo(float x, float y) {
    }

    @Override public void curveTo(float x1, float y1, float x2, float y2, float x3, float y3) {
    }

    @Override public Point2D getCurrentPoint() {
      return new Point2D.Float();
    }

    @Override public void closePath() {
    }

    @Override public void endPath() {
    }

    @Override public void strokePath() {
    }

    @Override public void fillPath(int windingRule) {
    }

    @Override public void fillAndStrokePath(int windingRule) {
    }

    @Override public void shadingFill(COSName shadingName) {
    }
  }
}
