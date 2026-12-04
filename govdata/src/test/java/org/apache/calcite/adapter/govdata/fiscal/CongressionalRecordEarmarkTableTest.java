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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for the Congressional Record fixed-width earmark tables. */
@Tag("unit")
class CongressionalRecordEarmarkTableTest {

  private static final String RULE =
      "----------------------------------------------------------------------------------";

  private static String fsgg(String... tableLines) {
    String header = RULE + "\n State             Account                    Project Name        "
        + "      Recipient       Amount ($)  Requestor(s)\n" + RULE + "\n";
    // An earlier table under the same header, before the disclosure title, is not read.
    StringBuilder s = new StringBuilder("[[Page H816]]\n\n").append(header)
        .append("TITLE III\n\n[[Page H829]]\n\n")
        .append("   DISCLOSURE OF EARMARKS AND CONGRESSIONALLY DIRECTED SPENDING ITEMS\n\n")
        .append(header);
    for (String line : tableLines) {
      s.append(line).append('\n');
    }
    return s.toString();
  }

  private static final String[] ROW = {
      "CO       National Archives and        History Preservation--and    University of        "
          + "348,000     Bennet,",
      "          Records Administration       Education                    Colorado Colorado   "
          + "             Hickenloope",
      "          (NARA)                                                    Springs             "
          + "             r",
      RULE};

  @Test void readsWrappedCellsAndPageNumbers() throws IOException {
    List<Map<String, Object>> rows =
        CongressionalRecordEarmarkTable.parse(
            fsgg(ROW[0], ROW[1], ROW[2], ROW[3], "", "[[Page H830]]", "", " ", ROW[0], ROW[1],
                ROW[2], ROW[3], "", "[[Page H831]]", "", "[GRAPHIC] [TIFF OMITTED] T.001"),
            CongressionalRecordEarmarkTable.FSGG);
    assertEquals(2, rows.size());
    Map<String, Object> row = rows.get(0);
    assertEquals("fsgg", row.get("bill_code"));
    assertEquals("119-75", row.get("public_law"));
    assertEquals(829, row.get("source_page"));
    assertEquals(1, row.get("source_row_on_page"));
    assertEquals("National Archives and Records Administration (NARA)", row.get("account"));
    assertEquals(row.get("account"), row.get("agency"));
    assertEquals("History Preservation—and Education", row.get("project"));
    assertEquals("University of Colorado Colorado Springs", row.get("recipient"));
    assertEquals("CO", row.get("state_abbr"));
    assertEquals(348000.0, row.get("amount_usd"));
    assertEquals("Bennet, Hickenlooper", row.get("senate_requestors"));
    assertNull(row.get("house_requestors"));
    assertEquals("S", row.get("origination"));
    assertEquals(830, rows.get(1).get("source_page"));
    assertEquals(1, rows.get(1).get("source_row_on_page"));
  }

  @Test void failsOnTextAcrossAColumn() {
    assertThrows(IOException.class,
        () -> CongressionalRecordEarmarkTable.parse(
            fsgg("CO       National Archives and Records Administration and more", RULE,
                "[GRAPHIC]"),
            CongressionalRecordEarmarkTable.FSGG));
  }

  @Test void failsWhenTheTableDoesNotEndInAGraphic() {
    assertThrows(IOException.class,
        () -> CongressionalRecordEarmarkTable.parse(
            fsgg(ROW[0], ROW[1], ROW[2], ROW[3]), CongressionalRecordEarmarkTable.FSGG));
  }

  private static String homeland(boolean withMisprints) {
    String coffee = withMisprints
        ? "FEMA     Federal Assistance-    Coffee County Emergency      AL                      "
            + "     977,000..  Moore (AL)    ...........  H\n"
            + "          EOC                    Operation Center}Coffee\n"
            + "                                 County, Alabama\n" + RULE + "\n"
            + "FEMA-    Federal Assistance-    Covington County Emergency   Covington County "
            + "Emergency   MS.......  1,303,000     Guest        ...........  H\n"
            + "          EOC                    Operations Center            Management Agency\n"
        : "FEMA     Federal Assistance-    Acushnet Office of           Acushnet Office of    "
            + "       MA.......  $2,140,000    ...........  Markey,      S\n"
            + "          EOC                    Emergency Management         Emergency "
            + "Management                                               Warren\n";
    return "[[Page H1684]]\n\n          HOMELAND SECURITY\n" + RULE + "\n"
        + "                                                                    "
        + "                                                  House        Senate\n"
        + RULE + "\n" + coffee + RULE + "\n\n[[Page H1725]]\n\n[GRAPHIC]\n";
  }

  @Test void correctsTheTwoMisprintedHomelandRows() throws IOException {
    List<Map<String, Object>> rows =
        CongressionalRecordEarmarkTable.parse(homeland(true), CongressionalRecordEarmarkTable.HLS);
    assertEquals(2, rows.size());
    assertEquals("Coffee County Emergency Operation Center", rows.get(0).get("project"));
    assertEquals("Coffee County, Alabama", rows.get(0).get("recipient"));
    assertEquals("AL", rows.get(0).get("state_abbr"));
    assertEquals(977000.0, rows.get(0).get("amount_usd"));
    assertEquals("Moore (AL)", rows.get(0).get("house_requestors"));
    assertNull(rows.get(0).get("senate_requestors"));
    assertEquals("FEMA", rows.get(1).get("agency"));
    assertEquals("Federal Assistance-EOC", rows.get(1).get("account"));
  }

  @Test void failsWhenAnExpectedMisprintIsGone() {
    assertThrows(IOException.class,
        () -> CongressionalRecordEarmarkTable.parse(
            homeland(false), CongressionalRecordEarmarkTable.HLS));
  }
}
