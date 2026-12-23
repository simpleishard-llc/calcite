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

import org.apache.calcite.adapter.govdata.GovDataException;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests {@link NlrbCasesCsv} on rows taken from the NLRB's own export. */
@Tag("unit")
class NlrbCasesCsvTest {

  private static final String HEADER = "Name,\"Case Number\",City,\"States & Territories\","
      + "\"Date Filed\",\"Region Assigned\",Status,\"Date Closed\",\"Reason Closed\","
      + "\"No. of Eligible Voters\",\"No. of Employees\",\"Certified Representative\","
      + "\"Unit Sought\"\n";

  private static List<Map<String, Object>> parse(String body) throws IOException {
    return NlrbCasesCsv.toRows(NlrbCasesCsv.readRecords(new StringReader(HEADER + body)));
  }

  @Test void closedChargeKeepsClosureAndNullsEmptyFields() throws IOException {
    List<Map<String, Object>> rows = parse(
        "\"Libbey Glass\",15-CA-254012,Shreveport,LA,01/02/2020,"
        + "\"Region 15, New Orleans, Louisiana\",Closed,04/07/2020,\"Dismissal Non-adjusted\","
        + ",400,,\n");
    assertEquals(1, rows.size());
    Map<String, Object> r = rows.get(0);
    assertEquals("15-CA-254012", r.get("case_number"));
    assertEquals("CA", r.get("case_type"));
    assertEquals(Integer.valueOf(15), r.get("region_number"));
    assertEquals("Libbey Glass", r.get("case_name"));
    assertEquals("2020-01-02", r.get("date_filed"));
    assertEquals("Region 15, New Orleans, Louisiana", r.get("region_assigned"));
    assertEquals("2020-04-07", r.get("date_closed"));
    assertEquals(Integer.valueOf(400), r.get("employees"));
    assertNull(r.get("eligible_voters"));
    assertNull(r.get("unit_sought"));
  }

  @Test void quotedFieldsKeepCommasQuotesAndNewlines() throws IOException {
    List<Map<String, Object>> rows = parse(
        "\"Acme \"\"Co\"\", Inc.\",21-RC-255498,Whittier,CA,01/31/2020,\"Region 21\",Open,,,59,60,"
        + "\"SEIU Local 265\",\"Included: all drivers\nExcluded: guards\"\r\n");
    Map<String, Object> r = rows.get(0);
    assertEquals("Acme \"Co\", Inc.", r.get("case_name"));
    assertEquals("Included: all drivers\nExcluded: guards", r.get("unit_sought"));
    assertEquals(Integer.valueOf(59), r.get("eligible_voters"));
    assertNull(r.get("date_closed"));
  }

  @Test void changedHeaderFails() {
    assertThrows(GovDataException.class, () -> NlrbCasesCsv.toRows(
        NlrbCasesCsv.readRecords(new StringReader("Name,Case\nx,y\n"))));
  }

  @Test void badCaseNumberFails() {
    assertThrows(GovDataException.class, () -> parse(
        "x,notacase,c,CA,01/02/2020,r,Open,,,,,,\n"));
  }

  @Test void truncatedQuotedFieldFails() {
    assertThrows(IOException.class, () -> parse("\"unterminated,15-CA-254012,"));
  }

  @Test void cacheIdIsReadFromThePage() {
    assertEquals("recent_filings_data___ab12",
        NlrbCasesProvider.cacheId("<a data-cacheid=\"recent_filings_data___ab12\">", "u"));
    assertThrows(GovDataException.class, () -> NlrbCasesProvider.cacheId("<html>", "u"));
  }
}
