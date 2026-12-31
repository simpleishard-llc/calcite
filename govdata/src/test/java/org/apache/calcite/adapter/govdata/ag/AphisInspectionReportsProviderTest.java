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
package org.apache.calcite.adapter.govdata.ag;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests the parsing of the Data Liberation Project inspections file. */
@Tag("unit")
class AphisInspectionReportsProviderTest {

  private static final String HEADER = "web_certNumber,web_certType,web_city,web_critical,"
      + "web_customerNumber,web_direct,web_inspectionDate,web_legalName,web_nonCritical,"
      + "web_reportLink,web_siteName,web_state,web_teachableMoments,web_zip,hash_id,discovered,"
      + "pdf_customer_addr\n";

  private static String record(String customer, String critical, String link, String hash,
      String discovered) {
    return "93-R-0489,Class R,LOS ANGELES," + critical + "," + customer + ",0,2020-08-21,"
        + "\"Grifols, LLC\",2," + link + ",Grifols,California,1,90032," + hash + "," + discovered
        + ",\"2410 Lillyvale Avenue\nLos Angeles, CA\"\n";
  }

  private static List<Map<String, Object>> parse(String csv) throws IOException {
    return AphisInspectionReportsProvider.parse(new BufferedReader(new StringReader(csv)));
  }

  @Test void parsesQuotedMultiLineRecord() throws IOException {
    List<Map<String, Object>> rows = parse(HEADER
        + record("25422", "3", "https://x/y?oid=1&ids=068abc&asPdf=false", "h1",
            "2024-02-15 13:22:05+00:00"));
    assertEquals(1, rows.size());
    Map<String, Object> row = rows.get(0);
    assertEquals(Integer.valueOf(2020), row.get("year"));
    assertEquals("068abc", row.get("inspection_id"));
    assertEquals("Grifols, LLC", row.get("legal_name"));
    assertEquals(Integer.valueOf(3), row.get("critical"));
    assertEquals(Integer.valueOf(2), row.get("non_critical"));
    assertEquals("2024-02-15", row.get("first_seen_date"));
  }

  @Test void keepsLaterCustomerNumberOfRepeatedReport() throws IOException {
    String seed = "1970-01-01 00:00:00+00:00";
    List<Map<String, Object>> rows = parse(HEADER
        + record("25422", "0", "", "h1", seed)
        + record("6023330", "0", "", "h1", seed)
        + record("147", "0", "", "h1", seed));
    assertEquals(1, rows.size());
    assertEquals("6023330", rows.get(0).get("customer_number"));
    assertNull(rows.get(0).get("first_seen_date"));
    assertNull(rows.get(0).get("inspection_id"));
  }

  @Test void readsPlaceholderLinkAsNoReportAndRejectsOtherText() throws IOException {
    String seed = "1970-01-01 00:00:00+00:00";
    Map<String, Object> row = parse(HEADER + record("1", "0", "placeholder", "", seed)).get(0);
    assertNull(row.get("report_url"));
    assertNull(row.get("inspection_id"));
    assertThrows(IOException.class,
        () -> parse(HEADER + record("1", "0", "pending", "", seed)));
  }

  @Test void keepsEveryRowWithoutHashId() throws IOException {
    String row = record("1", "0", "", "", "1970-01-01 00:00:00+00:00");
    assertEquals(2, parse(HEADER + row + row).size());
  }

  @Test void failsOnRepeatedHashIdWithDifferentCounts() {
    String seed = "1970-01-01 00:00:00+00:00";
    assertThrows(IOException.class, () -> parse(HEADER
        + record("1", "0", "", "h1", seed) + record("2", "1", "", "h1", seed)));
  }

  @Test void failsOnCutShortRecord() {
    String whole = record("1", "0", "", "h1", "1970-01-01 00:00:00+00:00");
    assertThrows(IOException.class,
        () -> parse(HEADER + whole.substring(0, whole.length() / 2)));
  }

  @Test void failsOnEmptyFileAndMissingColumn() {
    assertThrows(IOException.class, () -> parse(""));
    assertThrows(IOException.class, () -> parse("web_certNumber\nx\n"));
  }
}
