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
package org.apache.calcite.adapter.govdata.disasters;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the {@code HmaSubapplications} mapping of {@link FemaHazardMitigationTransformer}. */
@Tag("unit")
class FemaHazardMitigationTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static JsonNode transform(String program, String state, String counties)
      throws Exception {
    String json = "{\"HmaSubapplications\":[{"
        + "\"subapplicationIdentifier\":\"FM-5552-0045\",\"program\":\"" + program + "\","
        + "\"disasterNumber\":\"5552\",\"region\":9,"
        + "\"subapplicantStateAbbreviation\":\"" + state + "\","
        + "\"benefitingCounties\":" + (counties == null ? "null" : "\"" + counties + "\"") + ","
        + "\"primaryActivity\":\"Acquisition\",\"totalSubapplicationAmount\":100.5,"
        + "\"totalObligatedAmount\":null,\"federalSharePercentage\":0.75}]}";
    return MAPPER.readTree(new FemaHazardMitigationTransformer().transform(json, null)).get(0);
  }

  private static JsonNode county(String state, String counties) throws Exception {
    return transform("Hazard Mitigation Grant Program", state, counties).get("county_fips");
  }

  @Test void mapsFields() throws Exception {
    JsonNode row = transform("Hazard Mitigation Grant Program Post Fire", "CA", "Inyo");
    assertEquals("FM-5552-0045", row.get("project_identifier").asText());
    assertEquals("HMGP", row.get("program_area").asText());
    assertEquals("Hazard Mitigation Grant Program Post Fire", row.get("program_name").asText());
    assertEquals(5552, row.get("disaster_number").asInt());
    assertEquals("06", row.get("state_fips").asText());
    assertEquals("06027", row.get("county_fips").asText());
    assertEquals(100.5, row.get("project_amount").asDouble());
    assertTrue(row.get("federal_share_obligated").isNull());
    assertTrue(row.get("project_subtype").isNull());
  }

  @Test void resolvesCountyNameForms() throws Exception {
    assertEquals("22051", county("LA", "JEFFERSON PARISH").asText());
    assertEquals("24510", county("MD", "Baltimore (city)").asText());
    assertEquals("48000", county("TX", "Statewide").asText());
  }

  @Test void leavesAmbiguousOrMultipleCountiesNull() throws Exception {
    assertTrue(county("MD", "Baltimore").isNull());
    assertTrue(county("WA", "THURSTON; COLUMBIA").isNull());
    assertTrue(county("CA", null).isNull());
  }

  @Test void unknownProgramFails() {
    assertThrows(RuntimeException.class, () -> transform("New Program", "CA", "Inyo"));
  }

  @Test void indexesDeclaredTerritoryAreas() {
    Map<String, Set<String>> declared = new HashMap<String, Set<String>>();
    declared.put("1|VI|St. Croix (Island) (County-equivalent)", Collections.singleton("78010"));
    declared.put("1|VI|Statewide", Collections.singleton("78000"));
    Map<String, Set<String>> index = FemaDeclaredCountyFips.indexByAreaName(declared);
    assertEquals(Collections.singleton("78010"),
        index.get(FemaDeclaredCountyFips.areaNameKey("VI", "ST CROIX")));
    assertEquals(1, index.size());
  }
}
