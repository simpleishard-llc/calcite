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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.RowContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link ShrIncidentTransformer} against records in the SHR master-file layout. */
@Tag("unit")
class ShrIncidentTransformerTest {

  /** Header through situation code for a Nevada agency in October 2017. */
  private static final String HEADER =
      "627NV002011B 17001600000  3900 LAS VEGAS METRO PD      Nevada10      0A015D";

  private static final String BLANK_VICTIM_SLOTS = pad("", 50);

  private static String pad(String value, int width) {
    StringBuilder sb = new StringBuilder(value);
    while (sb.length() < width) {
      sb.append(' ');
    }
    return sb.toString();
  }

  /** Cuts a record into fields with the layout resource, as the fixed-width reader does. */
  private static Map<String, Object> cut(String line) throws IOException {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    try (InputStream in = ShrIncidentTransformerTest.class
        .getResourceAsStream("/crime/shr_layout.json")) {
      for (JsonNode col : new ObjectMapper().readTree(in)) {
        int start = col.get("start").asInt();
        int end = Math.min(start + col.get("length").asInt(), line.length());
        row.put(col.get("name").asText(),
            start >= line.length() ? "" : line.substring(start, end).trim());
      }
    }
    return row;
  }

  private static List<Map<String, Object>> run(String line, String year) throws IOException {
    return new ShrIncidentTransformer().transform(cut(line),
        RowContext.builder()
            .dimensionValues(Collections.singletonMap("year", year))
            .rowNumber(4)
            .build());
  }

  @Test void singleOffenderRecord() throws IOException {
    Map<String, Object> out = run(HEADER + "22FWN" + "64MWN13ST99 " + "009000", "2017").get(0);
    assertEquals("NV", out.get("state_abbr"));
    assertEquals(10, out.get("month"));
    assertEquals(5L, out.get("record_number"));
    assertEquals("015", out.get("incident_number"));
    assertEquals(10, out.get("victim_count"));
    assertEquals(1, out.get("offender_count"));
    assertEquals(22, out.get("victim_age"));
    assertEquals(64, out.get("offender_age"));
    assertEquals("Rifle", out.get("weapon"));
    assertEquals("rifle", out.get("firearm_type"));
    assertEquals(true, out.get("rifle_used"));
    assertEquals(false, out.get("handgun_used"));
    assertEquals(false, out.get("is_justifiable"));
  }

  @Test void offenderListedOnlyInALaterSlot() throws IOException {
    String line = HEADER + "22FWN" + pad("", 12) + "000000" + BLANK_VICTIM_SLOTS + "64MWN13ST99";
    Map<String, Object> out = run(line, "2017").get(0);
    assertEquals(1, out.get("offender_count"));
    assertEquals(64, out.get("offender_age"));
    assertEquals("rifle", out.get("firearm_type"));
  }

  @Test void offendersWithDifferentFirearms() throws IOException {
    String line = HEADER + "BBMBN" + "30MBN12GF80A" + "000001" + BLANK_VICTIM_SLOTS
        + "00UUU14UN80 ";
    Map<String, Object> out = run(line, "2017").get(0);
    assertEquals(0, out.get("victim_age"));
    assertEquals(2, out.get("offender_count"));
    assertEquals("multiple_types", out.get("firearm_type"));
    assertEquals(true, out.get("handgun_used"));
    assertEquals(true, out.get("shotgun_used"));
    assertEquals(true, out.get("is_justifiable"));
  }

  @Test void nonFirearmRecord() throws IOException {
    Map<String, Object> out = run(HEADER + "00UUU" + "00UUU20UN99" + " 000000", "2017").get(0);
    assertNull(out.get("victim_age"));
    assertNull(out.get("offender_age"));
    assertNull(out.get("firearm_type"));
    assertEquals(false, out.get("firearm_used"));
  }

  @Test void notSpecifiedAndNeonatalAges() throws IOException {
    Map<String, Object> out = run(HEADER + "NNMBN" + "NSXU 90UN99 " + "000000", "2017").get(0);
    assertEquals(0, out.get("victim_age"));
    assertNull(out.get("offender_age"));
    assertEquals("X", out.get("offender_sex"));
  }

  @Test void undefinedWeaponCodeKeepsTheCode() throws IOException {
    Map<String, Object> out = run(HEADER + "47MWN" + "00UUU35UN53 " + "000000", "2017").get(0);
    assertEquals("35", out.get("weapon_code"));
    assertNull(out.get("weapon"));
    assertEquals(false, out.get("firearm_used"));
  }

  @Test void unknownWeaponCodeFails() {
    assertThrows(IllegalStateException.class,
        () -> run(HEADER + "47MWN" + "00UUU99UN53 " + "000000", "2017"));
  }

  @Test void endOfFileMarkerIsDropped() throws IOException {
    assertTrue(run("\u001a", "2017").isEmpty());
  }

  @Test void yearMismatchFails() {
    assertThrows(IllegalStateException.class,
        () -> run(HEADER + "22FWN" + "64MWN13ST99 " + "000000", "2018"));
  }
}
