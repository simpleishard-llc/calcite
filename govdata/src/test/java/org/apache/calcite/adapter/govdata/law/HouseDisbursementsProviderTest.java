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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Listing discovery and CSV row handling for the House Statement of Disbursements. */
@Tag("unit")
class HouseDisbursementsProviderTest {

  private static final String LISTING =
      "<li><a href=\"/sites/default/files/2026-08/books/2026q2_singlevolume_signed.pdf\">"
      + "<strong>Statement of Disbursements of the House, April 1, 2026 to June 30, 2026"
      + "</strong></a> (14.4MB PDF)<ul>"
      + "<li><a href=\"/sites/default/files/2026-08/grids/APRIL-JUNE%202026%20SOD%20DETAIL%20GRID-FINAL.csv\">"
      + "SOD DETAIL TRANSACTIONS</a> (26.2MB CSV)</li>"
      + "<li><a href=\"/sites/default/files/2026-08/grids/APRIL-JUNE%202026%20SOD%20SUMM%20GRID-FINAL.csv\">"
      + "SOD SUMMARY DATA</a> (621KB CSV)</li></ul></li>"
      + "<li><a href=\"/sites/default/files/2026-05/books/2026q1_singlevolume_signed.pdf\">"
      + "<strong>Statement</strong></a><ul>"
      + "<li><a href=\"/sites/default/files/2026-05/grids/JAN-MAR%202026%20SOD%20SUMMARY%20GRID-FINAL.csv\">"
      + "SOD SUMMARY DATA</a></li>"
      + "<li><a href=\"/sites/default/files/2026-05/grids/JAN-MAR%202026%20SOD%20DETAIL%20GRID-FINAL.csv\">"
      + "SOD DETAIL TRANSACTIONS</a></li></ul></li>"
      + "<li><a href=\"/sites/default/files/2026-11/books/2026q3_vol1_signed.pdf\">vol 1</a></li>";

  @Test void listingFindsEachQuartersDetailGrid() {
    List<HouseDisbursementsProvider.Quarter> q = HouseDisbursementsProvider.parseListing(LISTING);
    assertEquals(2, q.size());
    assertEquals(2026, q.get(0).year);
    assertEquals(2, q.get(0).quarter);
    assertEquals("https://www.house.gov/sites/default/files/2026-08/grids/"
        + "APRIL-JUNE%202026%20SOD%20DETAIL%20GRID-FINAL.csv", q.get(0).csvUrl);
    assertEquals(1, q.get(1).quarter);
    assertEquals("https://www.house.gov/sites/default/files/2026-05/grids/"
        + "JAN-MAR%202026%20SOD%20DETAIL%20GRID-FINAL.csv", q.get(1).csvUrl);
  }

  @Test void recordReaderHandlesQuotesAndEmbeddedNewlines() throws IOException {
    BufferedReader in = new BufferedReader(
        new StringReader("a,\"b,\"\"c\"\"\nd\",e\r\nf,,\n"));
    assertEquals(Arrays.asList("a", "b,\"c\"\nd", "e"), HouseDisbursementsProvider.readRecord(in));
    assertEquals(Arrays.asList("f", "", ""), HouseDisbursementsProvider.readRecord(in));
    assertNull(HouseDisbursementsProvider.readRecord(in));
  }

  @Test void paddedHeaderIsTrimmedAndStrayTrailingFieldDropped() throws IOException {
    List<String> header = HouseDisbursementsProvider.trimHeader(
        Arrays.asList("ORGANIZATION", "AMOUNT   ", ""));
    assertEquals(Arrays.asList("ORGANIZATION", "AMOUNT"), header);
    assertEquals(Arrays.asList("X", "1"),
        HouseDisbursementsProvider.fit(Arrays.asList("X", "1", ""), header, "u", 2));
  }

  @Test void vendorNameSplitOnUnquotedCommaIsRejoined() throws IOException {
    List<String> header = Arrays.asList("ORGANIZATION", "VENDOR NAME", "AMOUNT");
    assertEquals(Arrays.asList("O", "ACME, INC", "5"),
        HouseDisbursementsProvider.fit(Arrays.asList("O", "ACME", " INC", "5"), header, "u", 2));
  }

  @Test void otherWidthMismatchThrows() {
    List<String> header = Arrays.asList("ORGANIZATION", "VENDOR NAME", "AMOUNT");
    assertThrows(IOException.class,
        () -> HouseDisbursementsProvider.fit(Arrays.asList("O", "5"), header, "u", 2));
    assertThrows(IOException.class, () -> HouseDisbursementsProvider.fit(
        Arrays.asList("O", "a", "b", "c", "5"), header, "u", 2));
  }

  @Test void detailRowMapsColumnsAndBlanksAreAbsent() throws IOException {
    Map<String, String> r = new HashMap<String, String>();
    r.put("ORGANIZATION", "2021 HON. CAROLYN B. MALONEY");
    r.put("PROGRAM", "OFFICIAL EXPENSES OF MEMBERS");
    r.put("SORT SUBTOTAL DESCRIPTION", "TRAVEL");
    r.put("TRANSACTION DATE", "9-Mar-22");
    r.put("DATA SOURCE", "AP");
    r.put("DOCUMENT", "1532341");
    r.put("VENDOR NAME", "");
    r.put("PERFORM START DT", "20-Jul-21");
    r.put("PERFORM END DT", "20-Jul-21");
    r.put("DESCRIPTION", "UTILITIES");
    r.put("AMOUNT", "-797.84");
    HouseDisbursementsProvider.Quarter q =
        new HouseDisbursementsProvider.Quarter(2022, 1, "u");
    Map<String, Object> row = HouseDisbursementsProvider.buildRow(q, 7, r, "u", 9);
    assertEquals(1, row.get("quarter"));
    assertEquals(7, row.get("row_seq"));
    assertEquals(2021, row.get("organization_year"));
    assertEquals("HON. CAROLYN B. MALONEY", row.get("organization_name"));
    assertEquals("2022-03-09", row.get("transaction_date"));
    assertEquals("2021-07-20", row.get("perform_start_date"));
    assertEquals(-797.84, row.get("amount"));
    assertFalse(row.containsKey("vendor_name"));
    assertFalse(row.containsKey("organization_code"));
  }

  @Test void nonNumericAmountThrows() {
    Map<String, String> r = new HashMap<String, String>();
    r.put("ORGANIZATION", "2022 X");
    r.put("PROGRAM", "P");
    r.put("SORT SUBTOTAL DESCRIPTION", "T");
    r.put("AMOUNT", "UTILITIES");
    assertThrows(IOException.class, () -> HouseDisbursementsProvider.buildRow(
        new HouseDisbursementsProvider.Quarter(2022, 1, "u"), 1, r, "u", 3));
  }

  @Test void fourDigitYearsParseAndTypoYearsAreNull() throws IOException {
    Map<String, String> r = new HashMap<String, String>();
    r.put("ORGANIZATION", "2019 X");
    r.put("PROGRAM", "P");
    r.put("SORT SUBTOTAL DESCRIPTION", "T");
    r.put("TRANSACTION DATE", "03-JAN-2019");
    r.put("PERFORM START DT", "08-MAR-3019");
    r.put("PERFORM END DT", "14-MAR-0019");
    r.put("AMOUNT", "1");
    Map<String, Object> row = HouseDisbursementsProvider.buildRow(
        new HouseDisbursementsProvider.Quarter(2019, 1, "u"), 1, r, "u", 3);
    assertEquals("2019-01-03", row.get("transaction_date"));
    assertFalse(row.containsKey("perform_start_date"));
    assertFalse(row.containsKey("perform_end_date"));
    r.put("PERFORM END DT", "garbage");
    assertThrows(IOException.class, () -> HouseDisbursementsProvider.buildRow(
        new HouseDisbursementsProvider.Quarter(2019, 1, "u"), 1, r, "u", 3));
  }
}
