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

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for the ruled-table PDF reader and the enacted FY2026 earmark provider. */
@Tag("unit")
class SenateEarmarkPublicLawProviderTest {

  private static final float[] COLUMNS = {50, 150, 250, 350};
  private static final String HEADER = "NameAmountChamber";

  /** Draws one page; {@code ruledTop} is false for a continuation page with no top rule. */
  private static void page(PDDocument doc, boolean ruledTop, String[]... rows)
      throws IOException {
    PDPage page = new PDPage();
    doc.addPage(page);
    try (PDPageContentStream out = new PDPageContentStream(doc, page)) {
      float y = 700;
      for (int r = 0; r < rows.length; r++) {
        if (r > 0 || ruledTop) {
          line(out, COLUMNS[0], y, COLUMNS[3], y);
        }
        for (int c = 0; c < rows[r].length; c++) {
          String[] lines = rows[r][c].split("\n");
          for (int i = 0; i < lines.length; i++) {
            out.beginText();
            out.setFont(PDType1Font.HELVETICA, 6);
            out.newLineAtOffset(COLUMNS[c] + 3, y - 10 - 7 * i);
            out.showText(lines[i]);
            out.endText();
          }
        }
        line(out, COLUMNS[1], y, COLUMNS[1], y - 30);
        line(out, COLUMNS[2], y, COLUMNS[2], y - 30);
        y -= 30;
      }
      line(out, COLUMNS[0], y, COLUMNS[3], y);
    }
  }

  private static void line(PDPageContentStream out, float x1, float y1, float x2, float y2)
      throws IOException {
    out.moveTo(x1, y1);
    out.lineTo(x2, y2);
    out.stroke();
  }

  private static byte[] bytes(PDDocument doc) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    doc.save(out);
    doc.close();
    return out.toByteArray();
  }

  @Test void readsCellsFromRulesIncludingContinuationPage() throws IOException {
    PDDocument doc = new PDDocument();
    page(doc, true, new String[] {"Name", "Amount", "Chamber"},
        new String[] {"Salina Airport Au-\nthority", "1,000,000", "S"});
    page(doc, false, new String[] {"City of Rock\nSprings", "2,000,000", "H"});
    List<EarmarkPdfGrid.GridRow> rows = EarmarkPdfGrid.read(bytes(doc), 3, HEADER, "test");
    assertEquals(2, rows.size());
    assertEquals("Salina Airport Authority", rows.get(0).cells[0]);
    assertEquals("1,000,000", rows.get(0).cells[1]);
    assertEquals(2, rows.get(1).page);
    assertEquals(1, rows.get(1).rowOnPage);
    assertEquals("City of Rock Springs", rows.get(1).cells[0]);
  }

  @Test void changedHeaderFails() throws IOException {
    PDDocument doc = new PDDocument();
    page(doc, true, new String[] {"Name", "Dollars", "Chamber"},
        new String[] {"A", "1,000", "S"});
    byte[] pdf = bytes(doc);
    assertThrows(IOException.class, () -> EarmarkPdfGrid.read(pdf, 3, HEADER, "test"));
  }

  @Test void joinsWrappedLines() {
    assertEquals("Texas A&M—Central",
        EarmarkPdfGrid.join(Arrays.asList("Texas A&M—", "Central"),
            Collections.<String>emptySet()));
    assertEquals("Hyde-Smith",
        EarmarkPdfGrid.join(Arrays.asList("Hyde-", "Smith"), Collections.<String>emptySet()));
    assertEquals("Quality-based",
        EarmarkPdfGrid.join(Arrays.asList("Quality-", "based"),
            new HashSet<String>(Collections.singletonList("quality-based"))));
  }

  @Test void composesGpoAccents() {
    assertEquals("Luján", EarmarkPdfGrid.composeAccents("Luja´n"));
    assertEquals("Doña", EarmarkPdfGrid.composeAccents("Don˜a"));
    assertEquals("Díaz", EarmarkPdfGrid.composeAccents("D´ıaz"));
    assertEquals("García", EarmarkPdfGrid.composeAccents("Garcı´a"));
  }

  @Test void convertsThousandsAndDerivesState() throws IOException {
    SenateEarmarkPublicLawProvider.Bill mcva = SenateEarmarkPublicLawProvider.BILLS.get(1);
    Map<String, Object> row = SenateEarmarkPublicLawProvider.toRow(
        new EarmarkPdfGrid.GridRow(1, 1, new String[] {"Army", "Alabama", "Anniston Army Depot",
            "Access Control Point (INC)", "50,000", "Rogers", null, "H"}), mcva, "u", "test");
    assertEquals(50000000d, (Double) row.get("amount_usd"));
    assertEquals("AL", row.get("state_abbr"));
    assertNull(row.get("senate_requestors"));
  }

  @Test void unexpectedOriginationFails() {
    SenateEarmarkPublicLawProvider.Bill mcva = SenateEarmarkPublicLawProvider.BILLS.get(1);
    EarmarkPdfGrid.GridRow bad = new EarmarkPdfGrid.GridRow(1, 1,
        new String[] {"Army", "Alabama", "x", "y", "1", null, null, "Total"});
    assertThrows(IOException.class,
        () -> SenateEarmarkPublicLawProvider.toRow(bad, mcva, "u", "test"));
  }
}
