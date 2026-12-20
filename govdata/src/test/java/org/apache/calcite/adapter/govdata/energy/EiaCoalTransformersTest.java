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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the EIA coal price transformers on rows as the EIA API returns them. */
class EiaCoalTransformersTest {

  private static final ObjectMapper M = new ObjectMapper();

  private static RequestContext ctx() {
    return RequestContext.builder().url("https://api.eia.gov/v2/coal/").build();
  }

  @Test @Tag("unit") void priceByRankMapsPriceAndWithheldMarker() throws Exception {
    String rows = "{\"response\":{\"data\":["
        + "{\"period\":\"2023\",\"stateRegionId\":\"AL\",\"stateRegionDescription\":\"Alabama\","
        + "\"coalRankId\":\"BIT\",\"coalRankDescription\":\"Bituminous\",\"price\":\"201.95\"},"
        + "{\"period\":\"2023\",\"stateRegionId\":\"AK\",\"stateRegionDescription\":\"Alaska\","
        + "\"coalRankId\":\"SUB\",\"coalRankDescription\":\"Subbituminous\",\"price\":\"w\"}]}}";
    JsonNode out = M.readTree(new EiaCoalPriceByRankTransformer().transform(rows, ctx()));

    assertEquals(2023, out.get(0).get("year").asInt());
    assertEquals("AL", out.get(0).get("region_code").asText());
    assertEquals(201.95, out.get(0).get("price_dollars_per_short_ton").asDouble());
    assertTrue(out.get(0).get("price_note").isNull());
    assertTrue(out.get(1).get("price_dollars_per_short_ton").isNull());
    assertEquals("w", out.get(1).get("price_note").asText());
  }

  @Test @Tag("unit") void tradeMapsQuarterDirectionAndNullPrice() throws Exception {
    String rows = "{\"response\":{\"data\":["
        + "{\"period\":\"2022-Q2\",\"exportImportType\":\"Exports\",\"coalRankId\":\"MET\","
        + "\"coalRankDescription\":\"Metallurgical\",\"countryId\":\"JP\","
        + "\"countryDescription\":\"Japan\",\"customsDistrictId\":\"BA_MD\","
        + "\"customsDistrictDescription\":\"Baltimore, MD\",\"price\":\"325.76\","
        + "\"quantity\":\"603773\"},"
        + "{\"period\":\"2022-Q3\",\"exportImportType\":\"Imports\",\"coalRankId\":\"STM\","
        + "\"countryId\":\"FI\",\"customsDistrictId\":\"BA_MD\",\"price\":null,"
        + "\"quantity\":\"0\"}]}}";
    JsonNode out = M.readTree(new EiaCoalTradePriceTransformer().transform(rows, ctx()));

    assertEquals(2022, out.get(0).get("year").asInt());
    assertEquals(2, out.get(0).get("quarter").asInt());
    assertEquals("export", out.get(0).get("direction").asText());
    assertEquals("MET", out.get(0).get("coal_type_code").asText());
    assertEquals(325.76, out.get(0).get("price_dollars_per_short_ton").asDouble());
    assertEquals(603773L, out.get(0).get("quantity_short_tons").asLong());
    assertEquals("import", out.get(1).get("direction").asText());
    assertEquals(3, out.get(1).get("quarter").asInt());
    assertTrue(out.get(1).get("price_dollars_per_short_ton").isNull());
    assertEquals(0L, out.get(1).get("quantity_short_tons").asLong());
  }

  @Test @Tag("unit") void tradeRejectsUnknownDirection() {
    String rows = "{\"response\":{\"data\":[{\"period\":\"2022-Q2\","
        + "\"exportImportType\":\"Reexports\",\"coalRankId\":\"MET\"}]}}";
    assertThrows(RuntimeException.class,
        () -> new EiaCoalTradePriceTransformer().transform(rows, ctx()));
  }
}
