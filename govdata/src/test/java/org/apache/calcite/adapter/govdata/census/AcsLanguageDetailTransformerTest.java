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

/** Tests for {@link AcsLanguageDetailTransformer}. */
@Tag("unit")
class AcsLanguageDetailTransformerTest {

  /**
   * One response row in which each estimate cell is its line number and each margin is 3.
   * Overrides are pairs of variable name and raw JSON value.
   */
  private static JsonNode transform(int year, int lastLine, String geoHeader, String geoValue,
      String... overrides) throws Exception {
    StringBuilder header = new StringBuilder("[\"NAME\"");
    StringBuilder values = new StringBuilder("[\"Somewhere\"");
    for (int line = 1; line <= lastLine; line++) {
      for (char suffix : new char[] {'E', 'M'}) {
        String variable = String.format(Locale.ROOT, "B16001_%03d%c", line, suffix);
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
    String response = "[" + header + "," + geoHeader + "]," + values + "," + geoValue + "]]";
    String url = "https://api.census.gov/data/" + year
        + "/acs/acs1?get=NAME,group(B16001)&for=state:*&key=K";
    RequestContext ctx = RequestContext.builder().url(url).build();
    return new ObjectMapper()
        .readTree(new AcsLanguageDetailTransformer().transform(response, ctx));
  }

  private static JsonNode language(JsonNode rows, String key) {
    for (JsonNode row : rows) {
      if (key.equals(row.get("language_key").asText())) {
        return row;
      }
    }
    throw new AssertionError("no row for " + key);
  }

  @Test void layoutFrom2016PutsNavajoOnLine120() throws Exception {
    JsonNode rows = transform(2025, 128, "\"state\"", "\"04\"");
    assertEquals(42, rows.size());
    JsonNode navajo = language(rows, "navajo");
    assertEquals(120, navajo.get("speakers").asLong());
    assertEquals(121, navajo.get("speaks_english_very_well").asLong());
    assertEquals(122, navajo.get("speaks_english_less_than_very_well").asLong());
    assertEquals("B16001_120E", navajo.get("census_variable").asText());
    assertEquals("2016-present", navajo.get("category_scheme").asText());
    assertEquals(1, navajo.get("population_5_plus").asLong());
    assertEquals("04", navajo.get("state").asText());
    assertTrue(navajo.get("county_fips").isNull());
    assertTrue(navajo.get("cbsa_code").isNull());
    assertEquals("Other Native languages of North America",
        language(rows, "other_native_north_american").get("language").asText());
  }

  @Test void layoutThrough2015PutsNavajoOnLine99() throws Exception {
    JsonNode rows = transform(2015, 119, "\"state\",\"county\"", "\"04\",\"001\"");
    assertEquals(39, rows.size());
    assertEquals(99, language(rows, "navajo").get("speakers").asLong());
    assertEquals(102, language(rows, "other_native_north_american").get("speakers").asLong());
    assertEquals("04001", language(rows, "navajo").get("county_fips").asText());
    assertEquals("2005-2015", language(rows, "navajo").get("category_scheme").asText());
  }

  @Test void metroRowCarriesCbsaCode() throws Exception {
    JsonNode rows = transform(2016, 128,
        "\"metropolitan statistical area/micropolitan statistical area\"", "\"22380\"");
    assertEquals("22380", rows.get(0).get("cbsa_code").asText());
    assertTrue(rows.get(0).get("state").isNull());
  }

  @Test void unpublishedLanguageYieldsNoRowAndPublishedZeroIsKept() throws Exception {
    JsonNode rows = transform(2025, 128, "\"us\"", "\"1\"",
        "B16001_120E", "null", "B16001_123E", "\"0\"");
    assertEquals(41, rows.size());
    assertThrows(AssertionError.class, () -> language(rows, "navajo"));
    assertEquals(0, language(rows, "other_native_north_american").get("speakers").asLong());
  }

  @Test void negativeAnnotationCodesBecomeNull() throws Exception {
    JsonNode rows = transform(2025, 128, "\"us\"", "\"1\"",
        "B16001_001M", "\"-555555555\"", "B16001_120M", "\"-222222222\"");
    assertTrue(language(rows, "navajo").get("population_5_plus_moe").isNull());
    assertTrue(language(rows, "navajo").get("speakers_moe").isNull());
  }

  @Test void missingVariableFails() {
    assertThrows(IllegalStateException.class,
        () -> transform(2025, 119, "\"us\"", "\"1\""));
  }
}
