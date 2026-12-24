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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

/** A blank PDF table cell must come out marked, not silently shift its neighbours. */
@Tag("unit")
class PdfTableTextTest {
  private static void put(PDPageContentStream cs, float x, float y, String t) throws Exception {
    cs.beginText();
    cs.newLineAtOffset(x, y);
    cs.showText(t);
    cs.endText();
  }

  @Test void blankCellIsMarkedAndColumnsStayAligned() throws Exception {
    float[] xs = {50, 120, 190, 260};
    String[][] rows = {
        {"July", "August", "September", "October"},
        {"46", "20", "518", "201"},
        {"17", null, "29", "0"},
    };
    try (PDDocument doc = new PDDocument()) {
      PDPage page = new PDPage();
      doc.addPage(page);
      try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
        cs.setFont(PDType1Font.HELVETICA, 10);
        float y = 700;
        for (String[] r : rows) {
          for (int c = 0; c < r.length; c++) {
            if (r[c] != null) {
              put(cs, xs[c], y, r[c]);
            }
          }
          y -= 15;
        }
      }
      List<String> notes = new ArrayList<>();
      String text = PdfTableText.extract(doc, 1, 1, notes);
      assertTrue(text.contains("July | August | September | October"), text);
      assertTrue(text.contains("17 | [blank] | 29 | 0"), text);
      assertTrue(text.contains("46 | 20 | 518 | 201"), text);
      assertTrue(notes.isEmpty(), notes.toString());
    }
  }

  @Test void unplaceableRowIsReported() {
    List<PdfTableText.Cell> header = new ArrayList<>();
    header.add(new PdfTableText.Cell("A", 0, 10));
    header.add(new PdfTableText.Cell("B", 100, 110));
    header.add(new PdfTableText.Cell("C", 200, 210));
    List<PdfTableText.Cell> bad = new ArrayList<>();
    bad.add(new PdfTableText.Cell("x", 0, 10));
    bad.add(new PdfTableText.Cell("y", 5, 15));
    bad.add(new PdfTableText.Cell("z", 6, 16));
    List<List<PdfTableText.Cell>> lines = new ArrayList<>();
    lines.add(header);
    lines.add(bad);
    List<String> notes = new ArrayList<>();
    List<String> out = PdfTableText.alignTables(lines, "page 1", notes);
    assertEquals(2, out.size());
    assertEquals("A | B | C", out.get(0));
  }
}
