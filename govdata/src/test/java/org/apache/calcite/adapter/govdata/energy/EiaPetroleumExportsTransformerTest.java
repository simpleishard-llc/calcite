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

/** Tests {@link EiaPetroleumExportsTransformer} on rows as the EIA API publishes them. */
@Tag("unit")
class EiaPetroleumExportsTransformerTest {

  private static final ObjectMapper M = new ObjectMapper();

  private static String row(String area, String areaName, String description, String value,
      String units) {
    return "{\"period\":\"2026-08\",\"duoarea\":\"" + area + "\",\"area-name\":\"" + areaName
        + "\",\"product\":\"EPC0\",\"product-name\":\"Crude Oil\",\"process\":\"EEX\","
        + "\"series\":\"S1\",\"series-description\":\"" + description + "\",\"value\":" + value
        + ",\"units\":\"" + units + "\"}";
  }

  private static JsonNode transform(String row) throws Exception {
    RequestContext context = RequestContext.builder().url("https://api.eia.gov/test").build();
    return M.readTree(new EiaPetroleumExportsTransformer()
        .transform("{\"response\":{\"data\":[" + row + "]}}", context)).get(0);
  }

  @Test void monthlyVolumeFillsVolumeColumn() throws Exception {
    JsonNode out = transform(
        row("NUS-NNL", "NLD",
            "U.S. Exports to Netherlands of Crude Oil (Thousand Barrels)", "\"30793\"", "MBBL"));
    assertEquals(30793.0, out.get("volume_kbbl").asDouble());
    assertTrue(out.get("volume_kbbl_per_day").isNull());
    assertEquals("NLD", out.get("destination_iso3").asText());
    assertEquals("Netherlands", out.get("destination_country").asText());
    assertEquals(false, out.get("is_us_total").asBoolean());
    assertEquals(2026, out.get("export_year").asInt());
    assertEquals(8, out.get("export_month").asInt());
  }

  @Test void perDayVolumeFillsPerDayColumn() throws Exception {
    JsonNode out = transform(
        row("NUS-NNL", "NLD",
            "U.S. Exports to Netherlands of Crude Oil (Thousand Barrels per Day)", "\"993\"",
            "MBBL/D"));
    assertEquals(993.0, out.get("volume_kbbl_per_day").asDouble());
    assertTrue(out.get("volume_kbbl").isNull());
  }

  @Test void destinationWithoutIsoCodeKeepsItsName() throws Exception {
    JsonNode out = transform(
        row("NUS-NCU", "NA",
            "U.S. Exports to Cuba of Crude Oil (Thousand Barrels)", "\"562\"", "MBBL"));
    assertTrue(out.get("destination_iso3").isNull());
    assertEquals("Cuba", out.get("destination_country").asText());
  }

  @Test void countryNameMayContainOf() {
    assertEquals("Federated States of Micronesia",
        EiaPetroleumExportsTransformer.destinationName("U.S. Exports to Federated States of "
            + "Micronesia of Crude Oil and Petroleum Products (Thousand Barrels per Day)"));
  }

  @Test void productFirstWordingNamesTheDestination() {
    assertEquals("Albania",
        EiaPetroleumExportsTransformer.destinationName(
            "U.S. Liquified Petroleum Gases Exports To Albania (Thousand Barrels)"));
    assertEquals("Congo (Kinshasa)",
        EiaPetroleumExportsTransformer.destinationName("U.S. Natural Gas Liquids Exports To "
            + "Congo (Kinshasa) (Thousand Barrels per Day)"));
  }

  @Test void usTotalHasNoDestination() throws Exception {
    // EIA publishes one total series without the "of" ("U.S. Exports Natural Gasoline").
    JsonNode out = transform(
        row("NUS-Z00", "U.S.",
            "U.S. Exports Natural Gasoline (Thousand Barrels per Day)", "\"12\"", "MBBL/D"));
    assertTrue(out.get("is_us_total").asBoolean());
    assertTrue(out.get("destination_iso3").isNull());
    assertTrue(out.get("destination_country").isNull());
  }

  @Test void unpublishedValueStaysNull() throws Exception {
    JsonNode out = transform(
        row("NUS-NBE", "BEL",
            "U.S. Exports to Belgium of Crude Oil (Thousand Barrels)", "null", "MBBL"));
    assertTrue(out.get("volume_kbbl").isNull());
    assertTrue(out.get("volume_kbbl_per_day").isNull());
  }

  @Test void unknownUnitIsAnError() {
    assertThrows(RuntimeException.class, () -> transform(
        row("NUS-NBE", "BEL",
            "U.S. Exports to Belgium of Crude Oil (Barrels)", "\"1\"", "BBL")));
  }

  @Test void unreadableDestinationIsAnError() {
    assertThrows(RuntimeException.class, () -> transform(
        row("NUS-NBE", "BEL", "Belgium crude (Thousand Barrels)", "\"1\"", "MBBL")));
  }
}
