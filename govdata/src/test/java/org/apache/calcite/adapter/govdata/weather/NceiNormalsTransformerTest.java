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
package org.apache.calcite.adapter.govdata.weather;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Unit conversions of the NCEI 1991-2020 normals transformers, on records captured live. */
@Tag("unit")
class NceiNormalsTransformerTest {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Test void monthlyConvertsStandardUnits() throws Exception {
    Map<String, Object> row = new NceiNormalsMonthlyTransformer().toRow(MAPPER.readTree(
        "{\"DATE\":\"01\",\"MLY-TAVG-NORMAL\":\"    27.1\",\"MLY-TMIN-NORMAL\":\"18.8\","
        + "\"STATION\":\"USW00014740\",\"MLY-SNOW-NORMAL\":\"14.20\",\"MLY-PRCP-NORMAL\":\"3.28\","
        + "\"MLY-TMIN-STDDEV\":\"4.7\",\"MLY-TMAX-NORMAL\":\"35.3\",\"MLY-TMAX-STDDEV\":\"4.2\","
        + "\"MLY-HTDD-NORMAL\":\"1100.5\",\"MLY-CLDD-NORMAL\":\"0.0\"}"), "09");
    assertEquals("USW00014740", row.get("station_id"));
    assertEquals("1991-2020", row.get("normals_period"));
    assertEquals(1, row.get("month"));
    assertEquals((35.3 - 32.0) * 5.0 / 9.0, (Double) row.get("normal_tmax_c"), 1e-9);
    assertEquals(4.2 * 5.0 / 9.0, (Double) row.get("tmax_stddev"), 1e-9);
    assertEquals(3.28 * 25.4, (Double) row.get("normal_prcp_mm"), 1e-9);
    assertEquals(14.2 * 25.4, (Double) row.get("normal_snow_mm"), 1e-9);
  }

  @Test void monthlyAbsentSnowIsNull() throws Exception {
    Map<String, Object> row = new NceiNormalsMonthlyTransformer().toRow(MAPPER.readTree(
        "{\"DATE\":\"06\",\"STATION\":\"USW00023183\",\"MLY-PRCP-NORMAL\":\"0.02\"}"), "04");
    assertNull(row.get("normal_snow_mm"));
  }

  @Test void dailyMissingAccumulationIsNullAndTraceIsZero() throws Exception {
    Map<String, Object> row = new NceiNormalsDailyTransformer().toRow(MAPPER.readTree(
        "{\"DLY-TAVG-NORMAL\":\"33.0\",\"DATE\":\"02-29\",\"MTD-PRCP-NORMAL\":\"-9999.00\","
        + "\"STATION\":\"USW00014740\",\"MTD-SNOW-NORMAL\":\"-7777.00\","
        + "\"YTD-PRCP-NORMAL\":\"-9999.00\"}"), "09");
    assertEquals(2, row.get("month"));
    assertEquals(29, row.get("day"));
    assertNull(row.get("mtd_prcp_mm"));
    assertNull(row.get("ytd_prcp_mm"));
    assertEquals(0.0, (Double) row.get("mtd_snow_mm"), 0.0);
    assertEquals((33.0 - 32.0) * 5.0 / 9.0, (Double) row.get("normal_tavg_c"), 1e-9);
  }
}
