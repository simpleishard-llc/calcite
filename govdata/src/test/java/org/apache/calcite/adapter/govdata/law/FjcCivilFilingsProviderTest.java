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
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for {@link FjcCivilFilingsProvider}. */
@Tag("unit")
class FjcCivilFilingsProviderTest {

  private static final String HEADER =
      "CIRCUIT\tDISTRICT\tOFFICE\tDOCKET\tORIGIN\tFILEDATE\tFDATEUSE\tJURIS\tNOS\tTITL\n";

  private static String record(String circuit, String district, String origin, String dateUsed,
      String nos) {
    return circuit + "\t" + district + "\t1\t2500001\t" + origin + "\t01/05/2020\t" + dateUsed
        + "\t3\t" + nos + "\tDOE\t\"\tROE\n";
  }

  private static List<Map<String, Object>> rows(String body) throws IOException {
    Iterator<Map<String, Object>> it = FjcCivilFilingsProvider.rows(
        FjcCivilFilingsProvider.aggregate(new BufferedReader(new StringReader(HEADER + body))));
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    while (it.hasNext()) {
      out.add(it.next());
    }
    return out;
  }

  @Test void countsByMonthDistrictAndNatureOfSuitUsingTheAoDate() throws IOException {
    List<Map<String, Object>> rows = rows(
        record("2", "08", "1", "10/01/2025", "463")
        + record("2", "08", "2", "10/01/2025", "463")
        + record("2", "08", "4", "10/01/2025", "463")
        + record("0", "90", "-8", "09/01/1988", "610")
        + record("9", "94", "1", "12/01/1987", "440"));

    assertEquals(2, rows.size(), "the 1987 record is before the first complete year");
    Map<String, Object> dc = rows.get(0);
    assertEquals(1988, dc.get("year"));
    assertEquals(1988, dc.get("fiscal_year"));
    assertEquals("DC", dc.get("circuit"));
    assertEquals("DC", dc.get("district_code"));
    assertNull(dc.get("nature_of_suit"), "610 is not in the codebook");

    Map<String, Object> ny = rows.get(1);
    assertEquals(2025, ny.get("year"));
    assertEquals(10, ny.get("month"));
    assertEquals(2026, ny.get("fiscal_year"));
    assertEquals("NY,S", ny.get("district_code"));
    assertEquals("NY", ny.get("state_abbr"));
    assertEquals("463", ny.get("nature_of_suit_code"));
    assertEquals("Habeas Corpus - Alien Detainee", ny.get("nature_of_suit"));
    assertEquals(3L, ny.get("filings"));
    assertEquals(1L, ny.get("original_proceeding_filings"));
    assertEquals(1L, ny.get("removed_filings"));
  }

  @Test void failsOnAnUnknownDistrictOrAMismatchedCircuit() {
    assertThrows(IOException.class, () -> rows(record("2", "ZZ", "1", "10/01/2025", "463")));
    assertThrows(IOException.class, () -> rows(record("3", "08", "1", "10/01/2025", "463")));
  }

  @Test void failsOnABadNatureOfSuitDateOrShortRecord() {
    assertThrows(IOException.class, () -> rows(record("2", "08", "1", "10/01/2025", "-8")));
    assertThrows(IOException.class, () -> rows(record("2", "08", "1", "-8", "463")));
    assertThrows(IOException.class, () -> rows("2\t08\t1\n"));
  }

  @Test void readsTheOneCivilFileFromThePage() throws IOException {
    String link = "<a href=\"https://www.fjc.gov/sites/default/files/idb/textfiles/cv88on_0.zip\">";
    assertEquals("/sites/default/files/idb/textfiles/cv88on_0.zip",
        FjcCivilFilingsProvider.filePath(link + link, "page"));
    assertThrows(IOException.class, () -> FjcCivilFilingsProvider.filePath("<a>", "page"));
    assertThrows(IOException.class,
        () -> FjcCivilFilingsProvider.filePath(link + link.replace("_0", "_1"), "page"));
  }
}
