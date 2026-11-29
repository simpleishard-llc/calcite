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

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link AcsIndustryTransformer}. */
@Tag("unit")
class AcsIndustryTransformerTest {

  /** One state row of all 55 cells, each estimate its line number and each margin 3. */
  private static JsonNode transform(int year, String... overrides) throws Exception {
    StringBuilder header = new StringBuilder("[\"NAME\"");
    StringBuilder values = new StringBuilder("[\"California\"");
    for (int line = 1; line <= 55; line++) {
      for (char suffix : new char[] {'E', 'M'}) {
        String variable = String.format(Locale.ROOT, "C24030_%03d%c", line, suffix);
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
        + "/acs/acs5?get=group(C24030)&for=state:*&key=K";
    RequestContext ctx = RequestContext.builder().url(url).build();
    return new ObjectMapper()
        .readTree(new AcsIndustryTransformer().transform(response, ctx))
        .get(0);
  }

  @Test void totalsEachSectorMaleAndFemaleCells() throws Exception {
    int[][] expected = {{3, 30}, {6, 33}, {7, 34}, {8, 35}, {9, 36}, {10, 37}, {13, 40},
        {14, 41}, {17, 44}, {21, 48}, {24, 51}, {27, 54}, {28, 55}};
    for (int year : new int[] {2009, 2024}) {
      JsonNode row = transform(year);
      for (int i = 0; i < expected.length; i++) {
        String column = AcsIndustryTransformer.CATEGORIES[i];
        assertEquals(expected[i][0] + expected[i][1], row.get(column).asLong(), column);
        // sqrt(3^2 + 3^2) = 4.24
        assertEquals(4, row.get(column + "_moe").asLong(), column);
      }
    }
  }

  @Test void suppressedCellNullsTheSector() throws Exception {
    JsonNode row = transform(2024, "C24030_033E", "null", "C24030_034M", "\"-555555555\"");
    assertTrue(row.get("construction").isNull());
    assertTrue(row.get("construction_moe").isNull());
    assertEquals(7 + 34, row.get("manufacturing").asLong());
    assertTrue(row.get("manufacturing_moe").isNull());
  }

  @Test void earlierVintageFails() {
    assertThrows(IllegalStateException.class, () -> transform(2008));
  }
}
