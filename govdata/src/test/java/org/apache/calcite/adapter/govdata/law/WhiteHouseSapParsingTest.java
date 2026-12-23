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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for {@link WhiteHouseSapListing} and {@link WhiteHouseSapHeader}; the markup is copied from the live pages. */
@Tag("unit")
class WhiteHouseSapParsingTest {

  private static final String PAGE = "https://www.whitehouse.gov/omb/statements-of-administration-policy/";

  @Test void dateAfterLinkAndTitleWithLineBreak() throws IOException {
    String html = "<p><a href=\"https://www.whitehouse.gov/wp-content/uploads/2026/12/SAP-H.-Con.-Res.-126.pdf\">"
        + "H. Con. Res. 126 \u2013 Directing the President to remove United States Armed<br>Forces from Hostilities"
        + "</a> (December 10, 2026)</p>";
    List<WhiteHouseSapListing.Entry> entries = WhiteHouseSapListing.parse(html, PAGE);
    assertEquals(1, entries.size());
    WhiteHouseSapListing.Entry e = entries.get(0);
    assertEquals("H. Con. Res. 126", e.designation);
    assertEquals("Directing the President to remove United States Armed Forces from Hostilities", e.title);
    assertEquals(LocalDate.of(2026, 12, 10), e.listedDate);
    assertEquals("https://www.whitehouse.gov/wp-content/uploads/2026/12/SAP-H.-Con.-Res.-126.pdf", e.pdfUrl);
  }

  @Test void dateInsideLink() throws IOException {
    String html = "<p><a href=\"/wp-content/uploads/2026/11/SAP-S5653.pdf\">S.5653 \u2013 Bipartisan American "
        + "Affordability and Jobs Act of 2026 (November 9, 2026)</a></p>";
    WhiteHouseSapListing.Entry e = WhiteHouseSapListing.parse(html, PAGE).get(0);
    assertEquals("S.5653", e.designation);
    assertEquals("Bipartisan American Affordability and Jobs Act of 2026", e.title);
    assertEquals(LocalDate.of(2026, 11, 9), e.listedDate);
    assertEquals("https://www.whitehouse.gov/wp-content/uploads/2026/11/SAP-S5653.pdf", e.pdfUrl);
  }

  @Test void noDateAndNoDesignation() throws IOException {
    String html = "<p><a href=\"/wp-content/uploads/2026/11/SAP-Impeachment-Resolution.pdf\">"
        + "A Resolution Impeaching Peter Brian Hegseth, Secretary of War</a> </p>";
    WhiteHouseSapListing.Entry e = WhiteHouseSapListing.parse(html, PAGE).get(0);
    assertNull(e.designation);
    assertNull(e.listedDate);
    assertEquals("A Resolution Impeaching Peter Brian Hegseth, Secretary of War", e.title);
  }

  @Test void pageWithoutPdfsIsALayoutChange() {
    assertThrows(IOException.class, () -> WhiteHouseSapListing.parse("<p>nothing</p>", PAGE));
  }

  @Test void headerWithStage() throws IOException {
    String text = "EXECUTIVE OFFICE OF THE PRESIDENT \nOFFICE OF MANAGEMENT AND BUDGET \n"
        + "WASHINGTON, D.C. 20503 \nDecember 14, 2026 \n(House) \nSTATEMENT OF ADMINISTRATION POLICY \n"
        + "S. 3321 \u2013 Fair Access for Individuals to Receive Leave Act \n";
    WhiteHouseSapHeader h = WhiteHouseSapHeader.parse(text, "u");
    assertEquals(LocalDate.of(2026, 12, 14), h.date);
    assertEquals("House", h.stage);
  }

  @Test void headerWithDoubleSpaceAfterComma() throws IOException {
    String text = "WASHINGTON,  D.C.  20503\nJuly 20, 2026\n(House)\nSTATEMENT OF ADMINISTRATION POLICY\n";
    assertEquals(LocalDate.of(2026, 7, 20), WhiteHouseSapHeader.parse(text, "u").date);
  }

  @Test void hyphenSeparatesDesignationFromTitle() throws IOException {
    String html = "<p><a href=\"/a/HConRes-113-SAP.pdf\">H.Con.Res. 113 - Establishing the congressional budget for FY 2027</a> (July 20, 2026)</p>";
    WhiteHouseSapListing.Entry e = WhiteHouseSapListing.parse(html, PAGE).get(0);
    assertEquals("H.Con.Res. 113", e.designation);
    assertEquals("Establishing the congressional budget for FY 2027", e.title);
  }

  @Test void followOnStatementHeader() throws IOException {
    String text = "WASHINGTON, D.C.  20503\nJuly 27, 2023\n(Senate)\nFOLLOW-ON TO STATEMENT OF \nADMINISTRATION POLICY\nS. 2226";
    WhiteHouseSapHeader h = WhiteHouseSapHeader.parse(text, "u");
    assertEquals(LocalDate.of(2023, 7, 27), h.date);
    assertEquals("Senate", h.stage);
  }

  @Test void nonBreakingSpaceBeforeDash() throws IOException {
    String html = "<p><a href=\"/a/x.pdf\">H.R. 4365\u00a0\u00a0\u2014 Department of Defense Appropriations Act, 2024</a> (September 12, 2023)</p>";
    assertEquals("H.R. 4365", WhiteHouseSapListing.parse(html, PAGE).get(0).designation);
  }

  @Test void headerWithoutStage() throws IOException {
    String text = "WASHINGTON, D.C.  20503 \nFebruary 23, 2021 \nSTATEMENT OF ADMINISTRATION POLICY \nH.R. 5 \u2013 Equality Act";
    WhiteHouseSapHeader h = WhiteHouseSapHeader.parse(text, "u");
    assertEquals(LocalDate.of(2021, 2, 23), h.date);
    assertNull(h.stage);
  }

  @Test void headerMissingFails() {
    assertThrows(IOException.class, () -> WhiteHouseSapHeader.parse("no header here", "u"));
  }
}
