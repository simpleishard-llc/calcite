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
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link AcsOccupationTransformer}. */
@Tag("unit")
class AcsOccupationTransformerTest {

  private static final int[] LINES =
      {1, 3, 18, 19, 26, 27, 29, 30, 33, 34, 39, 40, 55, 63, 66, 67, 70};

  /** One state row where each cell's estimate is its line number and its margin is 3. */
  private static JsonNode transform(int year, String... overrides) throws Exception {
    StringBuilder header = new StringBuilder("[\"NAME\"");
    StringBuilder values = new StringBuilder("[\"California\"");
    for (int line : LINES) {
      for (char suffix : new char[] {'E', 'M'}) {
        String variable = String.format("C24010_%03d%c", line, suffix);
        String value = "\"" + (suffix == 'E' ? line : 3) + "\"";
        for (int i = 0; i < overrides.length; i += 2) {
          if (overrides[i].equals(variable)) {
            value = overrides[i + 1];
          }
        }
        header.append(",\"").append(variable).append('"');
        values.append(',').append(value);
      }
    }
    String response = "[" + header + "]," + values + "]]";
    String url = "https://api.census.gov/data/" + year
        + "/acs/acs5?get=NAME,C24010_001E&for=state:*&key=K";
    RequestContext ctx = RequestContext.builder().url(url).build();
    return new ObjectMapper()
        .readTree(new AcsOccupationTransformer().transform(response, ctx))
        .get(0);
  }

  private static long value(JsonNode row, String field) {
    return row.get(field).asLong();
  }

  @Test void totalsMaleAndFemaleCells() throws Exception {
    JsonNode row = transform(2024);
    assertEquals(3 + 39, value(row, "management_business_science_arts"));
    assertEquals(19 + 55, value(row, "service_occupations"));
    assertEquals(27 + 63, value(row, "sales_office"));
    assertEquals(30 + 66, value(row, "natural_resources_construction_maintenance"));
    assertEquals(34 + 70, value(row, "production_transportation_moving"));
    // sqrt(3^2 + 3^2) = 4.24
    assertEquals(4, value(row, "service_occupations_moe"));
  }

  @Test void vintage2009UsesItsOwnNumberingAndAddsFarming() throws Exception {
    JsonNode row = transform(2009);
    assertEquals(3 + 40, value(row, "management_business_science_arts"));
    assertEquals(18 + 55, value(row, "service_occupations"));
    assertEquals(26 + 63, value(row, "sales_office"));
    assertEquals(29 + 30 + 66 + 67, value(row, "natural_resources_construction_maintenance"));
    assertEquals(33 + 70, value(row, "production_transportation_moving"));
    // sqrt(4 * 3^2) = 6
    assertEquals(6, value(row, "natural_resources_construction_maintenance_moe"));
  }

  @Test void marginCountsOnlyTheLargestZeroEstimate() throws Exception {
    JsonNode row = transform(2009,
        "C24010_029E", "\"0\"", "C24010_029M", "\"12\"",
        "C24010_066E", "\"0\"", "C24010_066M", "\"4\"");
    // sqrt(3^2 + 3^2 + 12^2) = 12.73
    assertEquals(13, value(row, "natural_resources_construction_maintenance_moe"));
  }

  @Test void suppressedCellNullsTheTotal() throws Exception {
    JsonNode row = transform(2024, "C24010_019E", "null", "C24010_027M", "\"-555555555\"");
    assertTrue(row.get("service_occupations").isNull());
    assertTrue(row.get("service_occupations_moe").isNull());
    assertEquals(27 + 63, value(row, "sales_office"));
    assertTrue(row.get("sales_office_moe").isNull());
  }

  @Test void missingVariableFails() {
    String url = "https://api.census.gov/data/2024/acs/acs5?get=NAME&for=state:*&key=K";
    RequestContext ctx = RequestContext.builder().url(url).build();
    assertThrows(IllegalStateException.class, () -> new AcsOccupationTransformer()
        .transform("[[\"NAME\",\"state\"],[\"California\",\"06\"]]", ctx));
  }
}
