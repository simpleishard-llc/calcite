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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests {@link HateCrimeIncidentTransformer}. */
@Tag("unit")
class HateCrimeIncidentTransformerTest {

  private static Map<String, Object> record(String state) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("incident_id", 43L);
    row.put("data_year", 1991L);
    row.put("pug_agency_name", "Omaha");
    row.put("state_abbr", state);
    row.put("victim_types", "Individual;Business");
    return row;
  }

  private static Map<String, Object> run(Map<String, Object> row) {
    return new HateCrimeIncidentTransformer()
        .transform(row, RowContext.builder().rowNumber(0).build()).get(0);
  }

  @Test void renamesSourceColumnsAndKeepsTheRest() {
    Map<String, Object> out = run(record("AR"));
    assertEquals(1991L, out.get("year"));
    assertEquals("Omaha", out.get("agency_name"));
    assertEquals("AR", out.get("state_abbr"));
    assertEquals("Individual;Business", out.get("victim_types"));
    assertFalse(out.containsKey("data_year"));
    assertFalse(out.containsKey("pug_agency_name"));
  }

  @Test void mapsFbiStateCodesToPostalAbbreviations() {
    assertEquals("NE", run(record("NB")).get("state_abbr"));
    assertEquals("GU", run(record("GM")).get("state_abbr"));
  }

  @Test void failsOnARecordWithoutAYear() {
    Map<String, Object> row = record("AR");
    row.remove("data_year");
    assertThrows(IllegalStateException.class, () -> run(row));
  }
}
