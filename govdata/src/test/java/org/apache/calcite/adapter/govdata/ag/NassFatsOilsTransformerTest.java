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

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link NassFatsOilsTransformer}. */
@Tag("unit")
class NassFatsOilsTransformerTest {

  private static final RequestContext CONTEXT =
      RequestContext.builder().url("https://quickstats.nass.usda.gov/api/api_GET/").build();

  private static String record(String commodity, String classDesc, String statistic,
      String begin, String end) {
    return "{\"year\":2025,\"commodity_desc\":\"" + commodity + "\",\"class_desc\":\""
        + classDesc + "\",\"statisticcat_desc\":\"" + statistic + "\",\"begin_code\":\""
        + begin + "\",\"end_code\":\"" + end + "\",\"agg_level_desc\":"
        + "\"REGION : MULTI-STATE\",\"region_desc\":\"IOWA\",\"Value\":\"1,461,642\"}";
  }

  private static String transform(String... records) {
    return new NassFatsOilsTransformer()
        .transform("{\"data\":[" + String.join(",", records) + "]}", CONTEXT);
  }

  @Test void keepsProgramSeriesAndDropsOtherPrograms() throws Exception {
    JsonNode out = new ObjectMapper().readTree(
        transform(record("SOYBEANS", "ALL CLASSES", "CRUSHED", "10", "10"),
            record("COTTON", "UPLAND", "PRODUCTION", "10", "10"),
            record("COTTON", "ALL CLASSES", "STOCKS", "10", "10"),
            record("MILLFEED", "WHEAT", "PRODUCTION", "07", "09"),
            record("MILLFEED", "SOYBEAN", "STOCKS", "10", "10"),
            record("OIL", "SOYBEAN", "STOCKS", "01", "01")));
    List<String> kept = new ArrayList<>();
    for (JsonNode row : out) {
      kept.add(row.get("commodity_desc").asText() + " " + row.get("month").asInt());
    }
    assertEquals(Arrays.asList("SOYBEANS 10", "MILLFEED 10", "OIL 1"), kept);
    assertEquals("IOWA", out.get(0).get("region_desc").asText());
    assertEquals("1461642", out.get(0).get("value").asText());
  }

  @Test void rejectsAKeptRecordSpanningSeveralMonths() {
    RuntimeException e = assertThrows(RuntimeException.class,
        () -> transform(record("OIL", "SOYBEAN", "STOCKS", "07", "09")));
    assertTrue(e.getMessage().contains("not a single month"), e.getMessage());
  }
}
