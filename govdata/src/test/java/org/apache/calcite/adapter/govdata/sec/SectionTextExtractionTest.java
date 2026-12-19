/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.adapter.govdata.sec;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Controls and Procedures, financial statement notes and 10-Q Item 1A extraction. */
@Tag("unit")
class SectionTextExtractionTest {

  private static final String FILLER =
      " The text here is long enough to be kept as a paragraph of the filing by the chunker.";

  private static String p(String text) {
    return "<div><span>" + text + FILLER + "</span></div>";
  }

  private static String tenQ() {
    return "<html><body>"
        + "<div>Table of Contents</div>"
        + "<div>Item 1. Financial Statements 3</div>"
        + "<div>Item 4. Controls and Procedures 20</div>"
        + "<div><b>Item 1. Financial Statements</b></div>"
        + "<div><b>Notes to Condensed Consolidated Financial Statements</b></div>"
        + p("Note 1 Summary of significant accounting policies are described here.")
        + p("Note 2 Commitments and contingencies include export control matters.")
        + repeated("Debt is described.")
        + "<div><b>Item 2. Management's Discussion and Analysis</b></div>"
        + p("MD&A text about results of operations and liquidity.")
        + "<div><b>Item 4. Controls and Procedures</b></div>"
        + p("Disclosure controls were evaluated and concluded to be effective.")
        + p("There were no changes in internal control over financial reporting.")
        + "<div><b>PART II. OTHER INFORMATION</b></div>"
        + "<div><b>Item 1A. Risk Factors</b></div>"
        + p("There have been no material changes to the risk factors in the annual report.")
        + "<div><b>Item 2. Unregistered Sales of Equity Securities</b></div>"
        + p("None of these sales occurred.")
        + "<div><b>Item 4. Mine Safety Disclosures</b></div>"
        + p("Not applicable mine safety text.")
        + "</body></html>";
  }

  private static String text(List<Map<String, Object>> rows) {
    StringBuilder sb = new StringBuilder();
    for (Map<String, Object> row : rows) {
      sb.append(row.get("paragraph_text")).append('\n');
    }
    return sb.toString();
  }

  @Test void tenQControlsIsItem4NotMineSafety() {
    Document doc = Jsoup.parse(tenQ());
    List<Map<String, Object>> rows = new XbrlToParquetConverter(null)
        .extractControlsData(doc, "1", "10-Q", "2026-12-09", "0001-26-000101");
    String t = text(rows);
    assertFalse(rows.isEmpty());
    assertTrue(t.contains("Disclosure controls were evaluated"), t);
    assertTrue(t.contains("no changes in internal control"), t);
    assertFalse(t.contains("mine safety"), t);
    assertFalse(t.contains("risk factors"), t);
    assertEquals("Item 4", rows.get(0).get("section"));
  }

  @Test void tenKControlsIsItem9A() {
    String html = "<html><body><div>Item 9A. Controls and Procedures 80</div>"
        + "<div><b>Item 9. Changes in and Disagreements</b></div>" + p("None apply here.")
        + "<div><b>Item 9A. Controls and Procedures</b></div>"
        + p("Management concluded internal control over financial reporting was effective.")
        + "<div><b>Item 9B. Other Information</b></div>" + p("Other info text.")
        + "</body></html>";
    List<Map<String, Object>> rows = new XbrlToParquetConverter(null)
        .extractControlsData(Jsoup.parse(html), "1", "10-K", "2026-02-20", "0001-26-000001");
    String t = text(rows);
    assertTrue(t.contains("Management concluded"), t);
    assertFalse(t.contains("Other info"), t);
    assertEquals("Item 9A", rows.get(0).get("section"));
  }

  @Test void tenQNotesStopBeforeMdaAndSkipTableOfContents() {
    List<Map<String, Object>> rows = new XbrlToParquetConverter(null)
        .extractFsNotesData(Jsoup.parse(tenQ()), "1", "10-Q", "2026-12-09", "0001-26-000101");
    String t = text(rows);
    assertTrue(t.contains("export control matters"), t);
    assertFalse(t.contains("results of operations and liquidity"), t);
    assertEquals("Notes", rows.get(0).get("section"));
  }

  @Test void tenKNotesKeepTheLongestSectionNotAnIndexHeading() {
    String html = "<html><body>"
        + "<div><b>Item 8. Financial Statements and Supplementary Data</b></div>"
        + "<div>Notes to Consolidated Financial Statements</div>"
        + "<div><b>Item 9. Changes in and Disagreements with Accountants</b></div>"
        + "<div><b>Notes to Consolidated Financial Statements</b></div>"
        + p("Note 1 Description of business and accounting policies are described here.")
        + p("Note 2 Revenue recognition is described in this note to the statements.")
        + repeated("Debt is described.")
        + "<div><b>Item 9. Changes in and Disagreements with Accountants</b></div>"
        + p("None for this item.")
        + "</body></html>";
    List<Map<String, Object>> rows = new XbrlToParquetConverter(null)
        .extractFsNotesData(Jsoup.parse(html), "1", "10-K", "2026-02-01", "0001-26-000001");
    String t = text(rows);
    assertTrue(t.contains("Revenue recognition"), t);
    assertFalse(t.contains("None for this item"), t);
  }

  private static String controls(String html, String form) {
    return text(new XbrlToParquetConverter(null)
        .extractControlsData(Jsoup.parse(html), "1", form, "2026-02-20", "0001-26-000001"));
  }

  @Test void controlsHeadingSplitAcrossTableCells() {
    String t = controls("<html><body><table><tr><td><p>Item 4.</p></td>"
        + "<td><p>Controls and Procedures</p></td></tr></table>"
        + p("Disclosure controls were not effective.")
        + "<div>PART II</div>" + p("Other matters.") + "</body></html>", "10-Q");
    assertTrue(t.contains("were not effective"), t);
    assertFalse(t.contains("Other matters"), t);
  }

  @Test void controlsHeadingWordSplitAcrossSpansWithTypographicSpace() {
    String t = controls("<html><body>"
        + "<div><span>It</span><span>em\u20099A. Contro</span><span>ls and Procedures</span></div>"
        + p("Management concluded controls were effective.")
        + "<div>Item 9B. Other Information</div></body></html>", "10-K");
    assertTrue(t.contains("Management concluded"), t);
  }

  @Test void controlsDisclosureTitleWithPageFooterAfterHeading() {
    String t = controls("<html><body><div>Item 4T. Disclosure Controls and Procedures.</div>"
        + "<div>34</div>" + p("Our officers evaluated the controls.")
        + "<div>Item 5. Other Information</div></body></html>", "10-Q");
    assertTrue(t.contains("officers evaluated"), t);
  }

  @Test void controlsHeadingSeparatedBySlash() {
    String t = controls("<html><body><div>ITEM 9A / CONTROLS AND PROCEDURES</div>"
        + p("Disclosure controls were evaluated by management.")
        + "<div>Item 9B. Other Information</div></body></html>", "10-K");
    assertTrue(t.contains("evaluated by management"), t);
  }

  @Test void controlsCrossReferenceIsNotTheSection() {
    String t = controls("<html><body>"
        + "<div>Item 9A, \"Controls and Procedures\" of our annual report describes this.</div>"
        + p("Unrelated discussion of liquidity.") + "</body></html>", "10-K");
    assertTrue(t.isEmpty(), t);
  }

  private static String quarterlyRisk(String html) {
    return text(new XbrlToParquetConverter(null)
        .extractQuarterlyRiskFactorData(Jsoup.parse(html), "1", "2026-12-09", "0001-26-000101"));
  }

  @Test void tenQRiskFactorsOnlyFromPartIiHeading() {
    String t = quarterlyRisk(tenQ());
    assertTrue(t.contains("no material changes to the risk factors"), t);
    assertFalse(t.contains("None of these sales"), t);
  }

  @Test void tenQRiskFactorsHeadingSplitAcrossBlocksWithoutBoldSpans() {
    String t = quarterlyRisk("<html><body>"
        + "<div>See Item 1A, \"Risk Factors\" in our annual report.</div>"
        + "<table><tr><td>Item 1A.</td></tr></table><div>RISK FACTORS.</div>"
        + p("Not required of smaller reporting companies.")
        + "<div>ITEM 2. UNREGISTERED SALES OF EQUITY SECURITIES</div>" + p("Sales text.")
        + "</body></html>");
    assertTrue(t.contains("Not required of smaller reporting companies"), t);
    assertFalse(t.contains("Sales text"), t);
  }

  private static String repeated(String text) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < 12; i++) {
      sb.append(p(text));
    }
    return sb.toString();
  }

  private static List<Map<String, Object>> notes(String body, String form) {
    return new XbrlToParquetConverter(null).extractFsNotesData(
        Jsoup.parse("<html><body>" + body + "</body></html>"), "1", form, "2026-02-20",
        "0001-26-000001");
  }

  @Test void notesHeadingVariantsAndContinuationHeaders() {
    for (String heading : new String[] {
        "NOTES TO UNAUDITED INTERIM CONDENSED CONSOLIDATED FINANCIAL STATEMENTS",
        "Notes to Consolidated Financial Statements (Unaudited)",
        "Combined Notes to Consolidated Financial Statements",
        "NOTES TO (UNAUDITED) CONDENSED CONSOLIDATED FINANCIAL STATEMENTS",
        "Condensed Notes to Consolidated Financial Statements",
        "Notes to Consolidated Financial Statements \u2014 September 30, 2010"}) {
      String t = text(
          notes("<div>" + heading + "</div>" + repeated("Debt covenants are described.")
              + "<div>" + heading + " - Continued</div>" + repeated("Lease terms are described.")
              + "<div>Item 2. Management's Discussion</div>" + p("Liquidity outlook."), "10-Q"));
      assertTrue(t.contains("Debt covenants") && t.contains("Lease terms"), heading + ": " + t);
      assertFalse(t.contains("Liquidity outlook"), heading);
      assertFalse(t.contains("Continued"), heading);
    }
  }

  @Test void noteHeadingBecomesSubsection() {
    List<Map<String, Object>> rows = notes("<div>Notes to Financial Statements</div>"
        + "<div>NOTE 7 \u2013 CONTINGENCIES</div>" + repeated("A claim is pending."), "10-K");
    assertEquals("NOTE 7 \u2013 CONTINGENCIES", rows.get(0).get("subsection"));
  }

  @Test void notesWithoutANotesHeadingStartAtTheFirstNoteAfterTheBalanceSheet() {
    String t = text(
        notes("<div>Notes to Financial Statements 5</div>"
            + "<div>Notes to Financial Statements</div><div>Item 2. Discussion</div>"
            + "<div>Item 1. Financial Statements</div><div>BALANCE SHEETS</div>"
            + p("Cash and equivalents.")
            + "<div>NOTE 1 \u2013 ORGANIZATION</div>" + repeated("The company was formed.")
            + "<div>Item 2. Management's Discussion</div>", "10-Q"));
    assertTrue(t.contains("The company was formed"), t);
    assertFalse(t.contains("Cash and equivalents"), t);
  }

  @Test void notesWithoutANotesHeadingWhenTheFirstNoteNumberStandsAlone() {
    String t = text(
        notes("<div>BALANCE SHEETS</div>" + p("Cash and equivalents.")
            + "<div>1.</div><div>Basis of Presentation</div>"
            + repeated("The company was formed."), "10-Q"));
    assertTrue(t.contains("The company was formed"), t);
    assertFalse(t.contains("Cash and equivalents"), t);
  }

  @Test void omittedFinancialStatementsYieldNoNotes() {
    assertTrue(notes("<div>Item 8. Financial Statements and Supplementary Data. Omitted.</div>"
        + "<div>Item 9. Changes in and Disagreements</div>" + repeated("Servicer report."),
        "10-K").isEmpty());
  }

  @Test void otherFormTypesYieldNothing() {
    XbrlToParquetConverter c = new XbrlToParquetConverter(null);
    assertTrue(c.extractControlsData(Jsoup.parse(tenQ()), "1", "8-K", "2026-01-01", "a").isEmpty());
    assertTrue(c.extractFsNotesData(Jsoup.parse(tenQ()), "1", "8-K", "2026-01-01", "a").isEmpty());
  }
}
