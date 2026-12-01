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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests the strict parsing of an Open States current-legislators CSV. */
@Tag("unit")
class StateLegislatorsProviderTest {

  private static final String HEADER =
      String.join(",", StateLegislatorsProvider.HEADERS) + "\n";
  private static final String[] NEW_YORK = {"NY", "36", "New York"};

  private static String row(String id, String party, String chamber, String gender) {
    // biography (column 10) is a quoted field spanning two lines, as in the published files
    return id + ",Pat Example," + party + ",7," + chamber + ",Pat,Example," + gender
        + ",,\"line one,\nline two\",,,,,,,,,,,,,,,,\n";
  }

  private static List<Map<String, Object>> parse(String body) throws IOException {
    return StateLegislatorsProvider.parse(
        new BufferedReader(new StringReader(HEADER + body)), NEW_YORK);
  }

  @Test void mapsFieldsAcrossMultiLineRecords() throws Exception {
    List<Map<String, Object>> rows = parse(
        row("ocd-person/a", "Democratic/Working Families", "upper", "Female")
        + row("ocd-person/b", "Republican/Conservative", "lower", ""));
    assertEquals(2, rows.size());
    Map<String, Object> first = rows.get(0);
    assertEquals("ocd-person/a", first.get("person_id"));
    assertEquals("36", first.get("state_fips"));
    assertEquals("NY", first.get("state_postal"));
    assertEquals("New York", first.get("state_name"));
    assertEquals("upper", first.get("chamber"));
    assertEquals("7", first.get("district"));
    assertEquals("Democratic/Working Families", first.get("party_published"));
    assertEquals("D", first.get("party_major"));
    assertEquals("Female", first.get("gender"));
    assertNull(first.get("birth_date"));
    assertEquals("R", rows.get(1).get("party_major"));
    assertNull(rows.get(1).get("gender"));
  }

  @Test void mapsMajorParty() {
    assertEquals("D", StateLegislatorsProvider.majorParty("Democratic-Farmer-Labor"));
    assertEquals("OTHER", StateLegislatorsProvider.majorParty("Nonpartisan"));
    assertEquals("OTHER", StateLegislatorsProvider.majorParty("Independent"));
  }

  @Test void rejectsUnknownCodesAndEmptyFiles() {
    assertThrows(IOException.class,
        () -> parse(row("ocd-person/a", "Democratic", "joint", "Female")));
    assertThrows(IOException.class,
        () -> parse(row("ocd-person/a", "Democratic", "upper", "F")));
    assertThrows(IOException.class, () -> parse(""));
  }

  @Test void rejectsChangedHeader() {
    assertThrows(IOException.class, () -> StateLegislatorsProvider.parse(
        new BufferedReader(new StringReader("id,name\n")), NEW_YORK));
  }

  @Test void coversFiftyStates() {
    assertEquals(50, StateLegislatorsProvider.STATES.length);
  }
}
