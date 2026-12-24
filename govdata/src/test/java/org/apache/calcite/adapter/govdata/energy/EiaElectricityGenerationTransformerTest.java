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
package org.apache.calcite.adapter.govdata.energy;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests fuel_is_rollup on EIA electric-power-operational-data rows. */
class EiaElectricityGenerationTransformerTest {

  private static final ObjectMapper M = new ObjectMapper();

  private static boolean isRollup(String fuel) throws Exception {
    String rows = "{\"response\":{\"data\":[{\"period\":\"2025-01\",\"location\":\"TX\","
        + "\"sectorid\":\"99\",\"fueltypeid\":\"" + fuel + "\",\"generation\":\"1\"}]}}";
    RequestContext ctx = RequestContext.builder().url("https://api.eia.gov/v2/test").build();
    JsonNode out = M.readTree(new EiaElectricityGenerationTransformer().transform(rows, ctx));
    return out.get(0).get("fuel_is_rollup").asBoolean();
  }

  @Test @Tag("unit") void nestedCodesAreRollups() throws Exception {
    for (String code : Arrays.asList("ALL", "FOS", "REN", "AOR", "COW", "COL", "BIS", "PET",
        "PEL", "NGO", "WND", "SUN", "TPV", "TSN", "BIO", "WAS", "MLG")) {
      assertEquals(true, isRollup(code), code);
    }
  }

  @Test @Tag("unit") void leafCodesAreNotRollups() throws Exception {
    Set<String> leaves = new HashSet<>(Arrays.asList("BIT", "SUB", "LIG", "ANT", "WOC", "RC",
        "NG", "OOG", "DFO", "RFO", "WOO", "PC", "NUC", "HYC", "HPS", "GEO", "WNT", "WNS", "SPV",
        "STH", "DPV", "WWW", "LFG", "MSB", "OBW", "OB2", "ORW", "OTH"));
    for (String code : leaves) {
      assertEquals(false, isRollup(code), code);
    }
  }
}
