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

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the OGE index, amount and report parsers. The index entries, word positions and scanned
 * lines are copied from the live collection and PDFs (fetched 2026-11-30).
 */
@Tag("unit")
class OgeDisclosureTest {

  private static final LocalDate LATEST = LocalDate.of(2026, 7, 1);

  @Test void testIndexEntries() throws Exception {
    String json = "{\"draw\":1,\"recordsTotal\":3,\"recordsFiltered\":3,\"data\":["
        + "{\"type\":\"<a href='https://extapps2.oge.gov/201/Presiden.nsf/PAS+Index/"
        + "024D876AAE518C5085258CEB006E7E2E/$FILE/Donald-J-Trump-278T(2) AMENDED.pdf'>"
        + "278 Transaction</a> (Amended 08/12/2025)\",\"name\":\"Trump, Donald J\","
        + "\"agency\":\"White House Office\",\"title\":\"President\",\"level\":\"n/a\","
        + "\"docDate\":\"2025-08-19T16:06:52\",\"amended\":\"2025-08-12T00:00:00\"},"
        + "{\"type\":\"Annual (2024) (<a href='https://extapps2.oge.gov/201/Presiden.nsf/"
        + "201%20Request?OpenForm&Filer=Aber'>Request this Document</a>)\","
        + "\"name\":\"Aber, Jessica D\",\"agency\":\"Department of Justice\","
        + "\"title\":\"U.S. Attorney\",\"level\":\"Level II\","
        + "\"docDate\":\"2025-05-04T04:32:51\",\"amended\":\"\"},"
        + "{\"type\":\"Conflict of Interest Waiver (<a href='https://www.oge.gov/web/oge.nsf/"
        + "about_ethics-contact-list'>Contact agency to request</a>)\",\"name\":\"Doe, Jane\","
        + "\"agency\":\"Department of State\",\"title\":\"Counselor\",\"level\":\"n/a\","
        + "\"docDate\":\"2025-01-02T04:00:00\",\"amended\":\"\"}]}";
    OgeDisclosureIndex.Page page =
        OgeDisclosureIndex.parsePage(json.getBytes(StandardCharsets.UTF_8));
    assertEquals(3, page.matching);

    OgeDisclosureIndex.Entry ptr = page.entries.get(0);
    assertEquals("024D876AAE518C5085258CEB006E7E2E", ptr.documentId);
    assertEquals("download", ptr.availability);
    assertTrue(ptr.pdfUrl.endsWith("Donald-J-Trump-278T(2)%20AMENDED.pdf"), ptr.pdfUrl);
    assertEquals("278 Transaction", ptr.reportType);
    assertEquals("ptr", ptr.reportKind);
    assertEquals("2025-08-19", ptr.dateAdded);
    assertEquals("2025-08-12", ptr.amendedDate);
    assertNull(ptr.payLevel);

    OgeDisclosureIndex.Entry annual = page.entries.get(1);
    assertEquals("request_form_201", annual.availability);
    assertEquals("Annual", annual.reportType);
    assertEquals("annual", annual.reportKind);
    assertEquals(Integer.valueOf(2024), annual.reportYear);
    assertEquals("Level II", annual.payLevel);
    assertNull(annual.documentId);
    assertNull(annual.pdfUrl);

    assertEquals("agency_contact", page.entries.get(2).availability);
    assertEquals("waiver", page.entries.get(2).reportKind);
  }

  @Test void testIndexUrlFiltersByYearAdded() {
    String url = OgeDisclosureProvider.indexUrl("2026", 200);
    assertTrue(url.contains("start=200&length=100"), url);
    assertTrue(url.contains("columns%5B0%5D%5Bsearch%5D%5Bvalue%5D=2026-&"), url);
  }

  @Test void testBrackets() {
    assertEquals(1000001, OgeAmounts.value("$1,000,001 - $5,000,000", true).min);
    // Scanned text: bullets for hyphens, spaces and periods between digit groups, S for $.
    assertEquals(Long.valueOf(5000000),
        OgeAmounts.value("$1 .000.001 • S5 000 000", false).max);
    assertNull(OgeAmounts.value("Over $50,000,000", false).max);
    assertEquals(Long.valueOf(1000), OgeAmounts.value("None (or less than $1,001)", true).max);
    assertEquals(Long.valueOf(200), OgeAmounts.income("None (or less than $201)", true).max);
    assertEquals(201, OgeAmounts.income("$201 - $1,000", true).min);
    assertEquals(5466, OgeAmounts.income("$5,466", true).min);
    // A misread digit makes no bracket, and a scan's single figure is not trusted.
    assertNull(OgeAmounts.value("$1,001 - $18,000", false));
    assertNull(OgeAmounts.value("$1 001", false));
    assertNull(OgeAmounts.income("$1 ,200", false));
    assertNull(OgeAmounts.value(null, true));
  }

  @Test void testScannedDates() {
    assertEquals("2026-09-23", OgeAmounts.date("9/2312026", true, LocalDate.of(2026, 11, 1)));
    assertEquals("2026-05-11", OgeAmounts.date("5111/2026", true, LATEST));
    assertEquals("2026-03-23", OgeAmounts.date("3l23/2026", true, LATEST));
    assertEquals("2026-01-21", OgeAmounts.date("112112026", true, LATEST));
    // Two valid readings (1/11 and 11/1) or a date after publication yields nothing.
    assertNull(OgeAmounts.date("111112026", true, LocalDate.of(2026, 12, 1)));
    assertNull(OgeAmounts.date("2/10/2028", true, LATEST));
    // An electronically filed date is never repaired.
    assertNull(OgeAmounts.date("9/2312026", false, LATEST));
  }

  @Test void testTransactionTypes() {
    for (String word : new String[] {"lourchaso", "ourchaso", "DUrchOSO", "IPUrchaso"}) {
      assertEquals("purchase", OgeAmounts.transactionType(word, true), word);
    }
    for (String word : new String[] {"salo", "solo", "sa-le", "aalo"}) {
      assertEquals("sale", OgeAmounts.transactionType(word, true), word);
    }
    for (String word : new String[] {"INC", "1810", "CLASS", "oun:haso"}) {
      assertNull(OgeAmounts.transactionType(word, true), word);
    }
    assertEquals("exchange", OgeAmounts.transactionType("Exchange", false));
    assertNull(OgeAmounts.transactionType("salo", false));
  }

  /** A line of words, each given as x position and text. */
  private static OgePdfLines.Line line(double y, Object... xAndText) {
    List<OgePdfLines.Word> words = new ArrayList<OgePdfLines.Word>();
    for (int i = 0; i < xAndText.length; i += 2) {
      float x = ((Number) xAndText[i]).floatValue();
      for (String word : ((String) xAndText[i + 1]).split(" ")) {
        words.add(new OgePdfLines.Word(x, word));
        x += 0.1f;
      }
    }
    return new OgePdfLines.Line((float) y, words);
  }

  private static final class Rows implements OgeReportParser.Sink {
    final List<OgeReportParser.Asset> assets = new ArrayList<OgeReportParser.Asset>();
    final List<OgeReportParser.Transaction> transactions =
        new ArrayList<OgeReportParser.Transaction>();

    @Override public void asset(OgeReportParser.Asset asset) {
      assets.add(asset);
    }

    @Override public void transaction(OgeReportParser.Transaction transaction) {
      transactions.add(transaction);
    }
  }

  @Test void testElectronicallyFiledAssets() {
    Rows rows = new Rows();
    OgeReportParser parser = new OgeReportParser(true, false, LATEST, rows);
    parser.page(Arrays.asList(
        line(78, 30, "2. Filer's Employment Assets & Income and Retirement Accounts"),
        line(105, 35, "#", 78.4, "DESCRIPTION", 382.6, "EIF", 469.4, "VALUE", 556.3,
            "INCOME TYPE", 643.2, "INCOME"),
        line(115, 643.2, "AMOUNT"),
        line(135, 35, "1", 78.4, "Key Square Group LP", 382.6, "N/A", 469.4, "None (or less",
            556.3, "Balance of", 643.2, "$5,466"),
        line(145, 469.4, "than $1,001)", 556.3, "Compensation"),
        line(155, 556.3, "Payment"),
        // A line number that wraps: "5.10.1." over "2".
        line(175, 35, "5.10.1.", 78.4, "Great Plains NP Holdings, LLC (multi-family", 329.8,
            "See Endnote", 382.6, "N/A", 469.4, "$1,001 - $15,000"),
        line(185, 35, "2", 78.4, "real estate development)"),
        // A blank row of the form that a scan shows as a dash.
        line(210, 35, "15.", 78.4, "-"),
        line(559, 706.9, "Bessent, Scott - Page 4")));

    assertEquals(2, rows.assets.size());
    OgeReportParser.Asset first = rows.assets.get(0);
    assertEquals(2, first.part);
    assertEquals("1", first.lineNumber);
    assertEquals("Key Square Group LP", first.description);
    assertEquals("N/A", first.eif);
    assertEquals("None (or less than $1,001)", first.valueText);
    assertEquals(0, first.value.min);
    assertEquals("Balance of Compensation Payment", first.incomeType);
    assertEquals(5466, first.income.min);
    OgeReportParser.Asset second = rows.assets.get(1);
    assertEquals("5.10.1.2", second.lineNumber);
    assertEquals("Great Plains NP Holdings, LLC (multi-family real estate development)",
        second.description);
    assertTrue(second.hasEndnote);
    assertEquals(1001, second.value.min);
  }

  @Test void testElectronicallyFiledTransactions() {
    Rows rows = new Rows();
    OgeReportParser parser = new OgeReportParser(true, true, LATEST, rows);
    parser.page(Arrays.asList(
        line(87, 36, "Transactions"),
        line(114, 41, "#", 89.1, "DESCRIPTION", 426, "TYPE", 522.3, "DATE", 618.5,
            "NOTIFICATION", 714.8, "AMOUNT"),
        line(124, 618.5, "RECEIVED OVER"),
        line(134, 618.5, "30 DAYS AGO"),
        line(154, 41, "1", 89.1, "Republic Airways Holdings Inc", 426, "Sale", 522.3,
            "10/21/2025", 618.5, "Yes", 714.8, "$1,000,001 -"),
        line(164, 714.8, "$5,000,000"),
        line(434, 36, "Endnotes"),
        line(450, 41, "1", 89.1, "an endnote, not a transaction")));

    assertEquals(1, rows.transactions.size());
    OgeReportParser.Transaction t = rows.transactions.get(0);
    assertEquals("Republic Airways Holdings Inc", t.description);
    assertEquals("sale", t.type);
    assertEquals("2025-10-21", t.date);
    assertEquals(Boolean.TRUE, t.notifiedOver30Days);
    assertEquals(1000001, t.amount.min);
    assertNull(t.sourceText);
  }

  @Test void testScannedTransactionLines() {
    Rows rows = new Rows();
    OgeReportParser parser = new OgeReportParser(false, true, LocalDate.of(2026, 11, 19), rows);
    parser.page(Arrays.asList(
        line(10, 90, "Filer's Name Page"),
        line(20, 90, "76 NVIDIA CORP salo 9/24/2026 No $1 001 - $15 000"),
        line(30, 90, "2031 TALEN ENERGY CORP purchase 9/23/2026xx $1 ,001-$15,000"),
        line(40, 90, "If you need more pages follow these instructions")));

    assertEquals(2, rows.transactions.size());
    OgeReportParser.Transaction read = rows.transactions.get(0);
    assertEquals("76", read.rowNumber);
    assertEquals("NVIDIA CORP", read.description);
    assertEquals("sale", read.type);
    assertEquals("salo", read.typeText);
    assertEquals("2026-09-24", read.date);
    assertEquals(Boolean.FALSE, read.notifiedOver30Days);
    assertEquals(Long.valueOf(15000), read.amount.max);
    // A row that cannot be split keeps its text and claims nothing else.
    OgeReportParser.Transaction unread = rows.transactions.get(1);
    assertEquals("2031", unread.rowNumber);
    assertTrue(unread.description.startsWith("TALEN ENERGY CORP"), unread.description);
    assertNull(unread.type);
    assertNull(unread.date);
    assertNull(unread.amount);
    assertEquals(1, parser.unreadableRows());
  }

  @Test void testSkewedScanLineStaysWhole() {
    // Word positions from a skewed page of a scanned 278-T: one row drifting 3.6 points, and the
    // next row 14 points below it.
    List<OgePdfLines.PlacedWord> words = new ArrayList<OgePdfLines.PlacedWord>();
    double[][] at = {{117.0, 92.3}, {119.5, 464.7}, {120.6, 647.9}, {131.0, 91.8},
        {134.6, 644.7}};
    String[] text = {"199", "purchase", "$250,000", "200", "$50,000"};
    for (int i = 0; i < at.length; i++) {
      words.add(
          new OgePdfLines.PlacedWord((float) at[i][0],
          new OgePdfLines.Word((float) at[i][1], text[i])));
    }
    List<OgePdfLines.Line> lines = OgePdfLines.lines(words);
    assertEquals(2, lines.size());
    assertEquals("199 purchase $250,000", lines.get(0).text());
    assertEquals("200 $50,000", lines.get(1).text());
  }

  @Test void testSchedulePagesAreSkipped() {
    Rows rows = new Rows();
    OgeReportParser parser = new OgeReportParser(false, false, LATEST, rows);
    parser.page(Arrays.asList(
        line(10, 90, "Schedule 1 for Part 2"),
        line(20, 15, "#", 37, "Description", 400, "EIF", 475, "Value", 560, "Income Type", 611,
            "Income Amount"),
        line(30, 15, "1", 37, "1125 South Ocean LLC", 400, "N/A")));
    assertTrue(rows.assets.isEmpty());
    assertEquals(1, parser.skippedSchedulePages());
  }
}
