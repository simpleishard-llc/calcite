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

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link EiaNaturalGasSectorPricesTransformer} on rows as the EIA API returns them. */
class EiaNaturalGasSectorPricesTransformerTest {

  private static final ObjectMapper M = new ObjectMapper();

  private static JsonNode transform(String frequency, String rows) throws Exception {
    RequestContext ctx = RequestContext.builder()
        .url("https://api.eia.gov/v2/natural-gas/pri/sum/data/")
        .dimensionValues(Collections.singletonMap("frequency", frequency))
        .build();
    return M.readTree(new EiaNaturalGasSectorPricesTransformer().transform(rows, ctx));
  }

  private static String row(String period, String area, String process, String series,
      String value, String units) {
    return "{\"period\":\"" + period + "\",\"duoarea\":\"" + area + "\",\"process\":\""
        + process + "\",\"series\":\"" + series + "\",\"value\":" + value
        + ",\"units\":\"" + units + "\"}";
  }

  @Test @Tag("unit") void mapsStatePriceRow() throws Exception {
    JsonNode out = transform("monthly",
        "[" + row("2026-09", "SNY", "PRS", "N3010NY3", "\"28.7\"", "$/MCF") + "]").get(0);

    assertEquals("NY", out.get("state_abbr").asText());
    assertEquals("state", out.get("geo_level").asText());
    assertEquals("residential", out.get("sector").asText());
    assertEquals("price", out.get("measure").asText());
    assertEquals(28.7, out.get("price_dollars_per_mcf").asDouble());
    assertTrue(out.get("percent_of_deliveries").isNull());
    assertEquals(2026, out.get("year").asInt());
    assertEquals(9, out.get("month").asInt());
  }

  @Test @Tag("unit") void mapsAnnualNationalPercentAndWithheldValue() throws Exception {
    JsonNode out = transform("annual",
        "[" + row("2025", "NUS", "VFC", "N3020US4", "\"54.7\"", "%") + ","
            + row("2025", "NUS-Z00", "PML", "N9103US3", "null", "$/MCF") + "]");

    assertEquals("commercial", out.get(0).get("sector").asText());
    assertEquals(54.7, out.get(0).get("percent_of_deliveries").asDouble());
    assertTrue(out.get(0).get("price_dollars_per_mcf").isNull());
    assertTrue(out.get(0).get("month").isNull());
    assertTrue(out.get(0).get("state_abbr").isNull());
    assertEquals("national", out.get(1).get("geo_level").asText());
    assertTrue(out.get(1).get("price_dollars_per_mcf").isNull());
  }

  @Test @Tag("unit") void mapsAnnualOnlySectorsAndStateTradeArea() throws Exception {
    JsonNode out = transform("annual",
        "[" + row("2025", "STX-Z00", "PEX", "NA1284_STX_3", "\"4.94\"", "$/MCF") + ","
            + row("2012", "SAL", "PDV", "NA1570_SAL_3", "\"8.04\"", "$/MCF") + ","
            + row("2005", "SWY", "PGP", "NA1480_SWY_3", "null", "$/MCF") + "]");

    assertEquals("TX", out.get(0).get("state_abbr").asText());
    assertEquals("state", out.get(0).get("geo_level").asText());
    assertEquals("vehicle_fuel", out.get(1).get("sector").asText());
    assertEquals("pipeline_fuel", out.get(2).get("sector").asText());
  }

  @Test @Tag("unit") void rejectsUnknownCodes() {
    assertThrows(RuntimeException.class, () -> transform("monthly",
        "[" + row("2026-09", "SNY", "ZZZ", "X", "\"1\"", "$/MCF") + "]"));
    assertThrows(RuntimeException.class, () -> transform("monthly",
        "[" + row("2026-09", "R10", "PRS", "X", "\"1\"", "$/MCF") + "]"));
    assertThrows(IllegalStateException.class, () -> transform("weekly", "[]"));
  }
}
