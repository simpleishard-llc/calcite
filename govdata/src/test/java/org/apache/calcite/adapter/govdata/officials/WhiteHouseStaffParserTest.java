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
package org.apache.calcite.adapter.govdata.officials;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the strict parsing of the White House Office personnel reports. */
@Tag("unit")
class WhiteHouseStaffParserTest {

  private static final WhiteHouseStaffParser.Report REPORT =
      new WhiteHouseStaffParser.Report(2019, "https://example.test/report.pdf");
  private static final String HEAD = "For Official Use Only\n"
      + "EXECUTIVE OFFICE OF THE PRESIDENT\n"
      + "ANNUAL REPORT TO CONGRESS ON WHITE HOUSE OFFICE PERSONNEL\n"
      + "WHITE HOUSE OFFICE\nAs of Date: Friday, June 28, 2019\n"
      + "NAME STATUS SALARY PAY BASIS POSITION TITLE\n";

  private static List<Map<String, Object>> parse(String body) throws IOException {
    return WhiteHouseStaffParser.parseText(HEAD + body, REPORT);
  }

  @Test void parsesRowsWrappedTitlesAndTotal() throws IOException {
    List<Map<String, Object>> rows = parse(
        "Alexander, Monica K. Employee $56,000.00 Per  Annum EXECUTIVE  ASSISTANT\n"
            + "Ambrosini, Michael J. Employee $95,000.00 Per Annum SPECIAL ASSISTANT TO THE"
            + " PRESIDENT AND DIRECTOR OF THE OFFICE OF\nADMINISTRATION\n"
            + "For Official Use Only\nPage 1 of 1\nTotal Count: 2\n");
    assertEquals(2, rows.size());
    assertEquals("Alexander, Monica K.", rows.get(0).get("name"));
    assertEquals("Employee", rows.get(0).get("status"));
    assertEquals(Double.valueOf(56000.0), rows.get(0).get("salary"));
    assertEquals("EXECUTIVE ASSISTANT", rows.get(0).get("position_title"));
    assertTrue(((String) rows.get(1).get("position_title")).endsWith("OFFICE OF ADMINISTRATION"));
    assertEquals(Integer.valueOf(2019), rows.get(1).get("year"));
  }

  @Test void rejectsRowSplitAcrossLines() {
    // a row broken across lines is not repaired: it must fail rather than load a wrong row
    assertThrows(IOException.class, () -> parse(
        "GRANITO, CATHERINE R. Detai\nlee $161,486.00 Pe\nr Annum SENIOR POLICY ADVISOR\n"));
  }

  @Test void rejoinsSplitPayBasisWithinALine() throws IOException {
    List<Map<String, Object>> rows = parse(
        "ADAMS, PATRICK M. Employee $110,500.00 Pe r Annum COMMUNICATIONS MANAGER\n");
    assertEquals("Per Annum", rows.get(0).get("pay_basis"));
  }

  @Test void parsesNoSpaceBetweenColumns() throws IOException {
    List<Map<String, Object>> rows = parse(
        "Adiga, Mala EMPLOYEE$155,000.00Per AnnumDEPUTY ASSISTANT TO THE PRESIDENT\n"
            + "Cumming-Meininger, IV, John H.EMPLOYEE $62,500.00 Per AnnumASSOCIATE DIRECTOR\n"
            + "2\n");
    assertEquals("Adiga, Mala", rows.get(0).get("name"));
    assertEquals("Cumming-Meininger, IV, John H.", rows.get(1).get("name"));
    assertEquals("ASSOCIATE DIRECTOR", rows.get(1).get("position_title"));
  }

  @Test void detaileeWithoutSalaryHasNullPay() throws IOException {
    List<Map<String, Object>> rows = parse(
        "Coghlan, John V. Detailee * --------------- ASSOCIATE COUNSEL\n");
    assertNull(rows.get(0).get("salary"));
    assertNull(rows.get(0).get("pay_basis"));
    assertEquals("Detailee", rows.get(0).get("status"));
  }

  @Test void rejectsUnclassifiedLine() {
    assertThrows(IOException.class, () -> parse(
        "Alexander, Monica K. Employee $56,000.00 Per Annum EXECUTIVE ASSISTANT\n"
            + "something unexpected here 123\n"));
  }

  @Test void rejectsTotalMismatch() {
    assertThrows(IOException.class, () -> parse(
        "Alexander, Monica K. Employee $56,000.00 Per Annum EXECUTIVE ASSISTANT\n"
            + "Total Count: 5\n"));
  }
}
