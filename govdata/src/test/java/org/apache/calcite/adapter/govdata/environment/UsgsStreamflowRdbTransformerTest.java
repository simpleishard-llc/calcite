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
package org.apache.calcite.adapter.govdata.environment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link UsgsStreamflowRdbTransformer}. */
@Tag("unit")
class UsgsStreamflowRdbTransformerTest {

  private static JsonNode transform(String rdb) throws Exception {
    return new ObjectMapper()
        .readTree(new UsgsStreamflowRdbTransformer().transform(rdb, null));
  }

  @Test void meanIsReadOverOtherStatistics() throws Exception {
    JsonNode rows =
        transform("# comment\n"
            + "agency_cd\tsite_no\tdatetime\t1_00065_00003\t1_00065_00003_cd"
            + "\t2_00065_00024\t2_00065_00024_cd\n"
            + "5s\t15s\t20d\t14n\t10s\t14n\t10s\n"
            + "USGS\t02480212\t2023-01-01\t0.62\tA\t-0.23\tP\n");
    assertEquals(1, rows.size());
    assertEquals(0.62, rows.get(0).get("gage_height_ft").asDouble(), 1e-9);
    assertEquals("A", rows.get(0).get("gage_height_qual").asText());
  }

  @Test void maximumAloneLeavesTheValueNull() throws Exception {
    JsonNode rows =
        transform("agency_cd\tsite_no\tdatetime\t3_00065_00001\t3_00065_00001_cd\n"
            + "5s\t15s\t20d\t14n\t10s\n"
            + "USGS\t03431500\t2023-01-01\t7.5\tA\n");
    assertEquals(1, rows.size());
    assertTrue(rows.get(0).get("gage_height_ft").isNull());
    assertTrue(rows.get(0).get("gage_height_qual").isNull());
  }

  @Test void fixedHourReadingIsReadWhenThereIsNoMean() throws Exception {
    JsonNode rows =
        transform("agency_cd\tsite_no\tdatetime\t9_00065_30800\t9_00065_30800_cd\n"
            + "USGS\t05495000\t2023-01-01\t4.2\tA\n"
            + "agency_cd\tsite_no\tdatetime\t10_00065_32400\t10_00065_32400_cd"
            + "\t11_00065_00003\t11_00065_00003_cd\n"
            + "USGS\t03335500\t2023-01-01\t9.9\tA\t9.1\tA\n");
    assertEquals(4.2, rows.get(0).get("gage_height_ft").asDouble(), 1e-9);
    assertEquals(9.1, rows.get(1).get("gage_height_ft").asDouble(), 1e-9);
  }

  @Test void oneSeriesIsReadPerSite() throws Exception {
    JsonNode rows =
        transform("agency_cd\tsite_no\tdatetime\t4_00065_00003\t4_00065_00003_cd"
            + "\t5_00065_00003\t5_00065_00003_cd\n"
            + "USGS\t02437100\t2023-01-01\t136.1\tA\t110.2\tA\n"
            + "USGS\t02437100\t2023-01-02\t\t\t110.4\tA\n");
    assertEquals(136.1, rows.get(0).get("gage_height_ft").asDouble(), 1e-9);
    assertTrue(rows.get(1).get("gage_height_ft").isNull());
  }

  @Test void seriesWithNoValuesIsPassedOverAndBlocksAreIndependent() throws Exception {
    JsonNode rows =
        transform("agency_cd\tsite_no\tdatetime\t6_00065_00003\t6_00065_00003_cd"
            + "\t7_00065_00003\t7_00065_00003_cd\n"
            + "USGS\t07380127\t2023-01-01\t\t\t3.4\tA\n"
            + "agency_cd\tsite_no\tdatetime\t8_00060_00003\t8_00060_00003_cd\n"
            + "USGS\t07032000\t2023-01-01\t223000\tA\n");
    assertEquals(2, rows.size());
    assertEquals(3.4, rows.get(0).get("gage_height_ft").asDouble(), 1e-9);
    assertEquals(223000, rows.get(1).get("discharge_cfs").asDouble(), 1e-9);
    assertTrue(rows.get(1).get("gage_height_ft").isNull());
  }
}
