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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link LlcIncidentReviewTransformer}. */
@Tag("unit")
class LlcIncidentReviewTransformerTest {

  private final LlcIncidentReviewTransformer transformer = new LlcIncidentReviewTransformer();

  @Test void flattensFlagsAgencySumsAndNulls() throws Exception {
    String page = "{\"features\":[{\"attributes\":{\"globalid\":\"g1\",\"Year\":\"2013\","
        + "\"incidentdate\":1372618800000,\"SymbologyName\":\"Entrapment/Burnover\","
        + "\"EntrapmentType\":\"Shelter_Deployment,Escape_Route_Compromised\","
        + "\"FatalityCount\":19,\"CountyLocalFatalityCount\":19,\"BORInjuryCount\":1,"
        + "\"DODInjuryCount\":2,\"BurnInjury\":null}}]}";
    JsonNode row = new ObjectMapper().readTree(transformer.transform(page, null)).get(0);
    assertEquals("2013-06-30", row.get("incident_date").asText());
    assertEquals(2013, row.get("incident_year").asInt());
    assertTrue(row.get("is_entrapment_classified").asBoolean());
    assertTrue(row.get("shelter_deployed").asBoolean());
    assertTrue(row.get("escape_route_compromised").asBoolean());
    assertFalse(row.get("shelter_in_vehicle").asBoolean());
    assertEquals(19, row.get("county_local_fatalities").asInt());
    assertEquals(3, row.get("other_federal_injuries").asInt());
    assertTrue(row.get("usfs_fatalities").isNull());
    assertTrue(row.get("burn_injury").isNull());
  }

  @Test void rejectsAnArcGisErrorBody() {
    assertThrows(RuntimeException.class,
        () -> transformer.transform("{\"error\":{\"code\":400}}", null));
  }
}
