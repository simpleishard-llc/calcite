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
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Parses two published Table F-2 workbooks, one of each layout. */
@Tag("unit")
class FederalBankruptcyFilingsProviderTest {

  private static List<Map<String, Object>> parse(String file, LocalDate period) throws IOException {
    try (InputStream in = FederalBankruptcyFilingsProviderTest.class
        .getResourceAsStream("/law/bankruptcy/" + file)) {
      assertNotNull(in, file);
      return FederalBankruptcyFilingsProvider.parse(in, period);
    }
  }

  private static Map<String, Object> district(List<Map<String, Object>> rows, String code) {
    for (Map<String, Object> row : rows) {
      if (code.equals(row.get("district_code"))) {
        return row;
      }
    }
    throw new AssertionError("No district " + code);
  }

  private static long sum(List<Map<String, Object>> rows, String column) {
    long total = 0;
    for (Map<String, Object> row : rows) {
      total += (Long) row.get(column);
    }
    return total;
  }

  @Test void singleSheetLayout() throws IOException {
    List<Map<String, Object>> rows = parse("2015-12-31.xls", LocalDate.of(2015, 12, 31));
    assertEquals(94, rows.size());
    assertEquals(844495L, sum(rows, "total_filings"));
    assertEquals(407L, sum(rows, "chapter_12_filings"));
    Map<String, Object> maine = district(rows, "ME");
    assertEquals("1", maine.get("circuit"));
    assertEquals("ME", maine.get("state_abbr"));
    assertEquals("2015-12-31", maine.get("period_end"));
    assertEquals(1867L, maine.get("total_filings"));
    assertEquals(7L, maine.get("chapter_12_filings"));
    assertEquals(128L, maine.get("business_filings"));
    assertEquals(1739L, maine.get("nonbusiness_filings"));
    assertNull(maine.get("chapter_9_filings"));
    assertEquals("DC", district(rows, "DC").get("circuit"));
  }

  @Test void twoSheetLayout() throws IOException {
    List<Map<String, Object>> rows = parse("2025-12-31.xlsx", LocalDate.of(2025, 12, 31));
    assertEquals(93, rows.size());
    assertEquals(574314L, sum(rows, "total_filings"));
    assertEquals(315L, sum(rows, "chapter_12_filings"));
    assertEquals(2L, sum(rows, "chapter_9_filings"));
    assertEquals(183L, sum(rows, "chapter_15_filings"));
    Map<String, Object> maine = district(rows, "ME");
    assertEquals(595L, maine.get("total_filings"));
    assertEquals(2L, maine.get("chapter_12_filings"));
    assertEquals("NY", district(rows, "NY,S").get("state_abbr"));
    assertEquals("MP", district(rows, "NMI").get("state_abbr"));
  }

  @Test void linkMustBeTheOneSpreadsheet() throws IOException {
    String html = "<a href=\"/sites/default/files/document/bf_f2_1231.2025.pdf\">p</a>"
        + "<a href=\"/sites/default/files/document/bf_f2_1231.2025.xlsx\">x</a>";
    assertEquals("https://www.uscourts.gov/sites/default/files/document/bf_f2_1231.2025.xlsx",
        FederalBankruptcyFilingsProvider.fileUrl(html, "page"));
    assertThrows(IOException.class,
        () -> FederalBankruptcyFilingsProvider.fileUrl("<a href=\"/x.pdf\">p</a>", "page"));
  }
}
