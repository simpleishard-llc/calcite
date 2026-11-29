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

/** Tests for {@link AcsDisabilityTransformer}. */
@Tag("unit")
class AcsDisabilityTransformerTest {

  /** One state row of the given C02 lines, each estimate its line number and each margin 3. */
  private static JsonNode transform(int year, int... lines) throws Exception {
    StringBuilder header = new StringBuilder("[\"NAME\"");
    StringBuilder values = new StringBuilder("[\"California\"");
    for (int line : lines) {
      for (char suffix : new char[] {'E', 'M'}) {
        header.append(",\"")
            .append(String.format(Locale.ROOT, "S1810_C02_%03d%c", line, suffix)).append('"');
        values.append(",\"").append(suffix == 'E' ? line : 3).append('"');
      }
    }
    String response = "[" + header + "]," + values + "]]";
    String url = "https://api.census.gov/data/" + year
        + "/acs/acs5/subject?get=NAME&for=state:*&key=K";
    RequestContext ctx = RequestContext.builder().url(url).build();
    return new ObjectMapper()
        .readTree(new AcsDisabilityTransformer().transform(response, ctx))
        .get(0);
  }

  private static void assertColumns(JsonNode row, int[] totals, int[] margins) {
    for (int i = 0; i < totals.length; i++) {
      String column = AcsDisabilityTransformer.CATEGORIES[i];
      assertEquals(totals[i], row.get(column).asLong(), column);
      assertEquals(margins[i], row.get(column + "_moe").asLong(), column);
    }
  }

  @Test void takesThePublishedAllAgesLines() throws Exception {
    for (int year : new int[] {2015, 2024}) {
      assertColumns(transform(year, 19, 29, 39, 47),
          new int[] {19, 29, 39, 47}, new int[] {3, 3, 3, 3});
    }
  }

  @Test void totalsTheAgeGroupLinesBefore2015() throws Exception {
    for (int year : new int[] {2012, 2014}) {
      // sqrt(4 * 3^2) = 6 and sqrt(3 * 3^2) = 5.2
      assertColumns(transform(year, 3, 4, 6, 7, 8, 9, 12, 13, 14, 15, 19, 20, 21, 22),
          new int[] {40, 44, 43, 46}, new int[] {6, 6, 5, 5});
    }
  }

  @Test void earlierVintageFails() {
    assertThrows(IllegalStateException.class, () -> transform(2011, 3));
  }
}
