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
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.govdata.GovDataException;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests the mapping of Congress.gov API bill responses to {@code bills} rows. */
@Tag("unit")
class CongressApiBillsTest {

  private static Map<String, Object> row(String json) throws IOException {
    return CongressApiBills.row("104", "3019", new ObjectMapper().readTree(json));
  }

  @Test void mapsADetailResponse() throws IOException {
    Map<String, Object> row = row("{\"bill\":{\"congress\":104,\"number\":\"3019\","
        + "\"introducedDate\":\"1996-03-05\",\"originChamber\":\"House\",\"title\":\"T\","
        + "\"policyArea\":{\"name\":\"Economics and Public Finance\"},"
        + "\"sponsors\":[{\"bioguideId\":\"L000371\",\"district\":4,\"isByRequest\":\"N\"}],"
        + "\"laws\":[{\"number\":\"104-134\",\"type\":\"Public Law\"}],"
        + "\"latestAction\":{\"actionDate\":\"1996-04-30\",\"text\":\"Done.\"},"
        + "\"onBehalfOfSponsor\":[{\"bioguideId\":\"D000563\","
        + "\"type\":\"Introduced on behalf of\"}],"
        + "\"actions\":{\"count\":264},"
        + "\"cosponsors\":{\"count\":1,\"countIncludingWithdrawnCosponsors\":2}}}");
    assertEquals(104, row.get("congress"));
    assertEquals(3019, row.get("bill_number"));
    assertEquals("Economics and Public Finance", row.get("policy_area"));
    assertEquals("L000371", row.get("sponsor_bioguide_id"));
    assertEquals("4", row.get("sponsor_district"));
    assertEquals(Boolean.FALSE, row.get("sponsor_is_by_request"));
    assertEquals("104-134", row.get("law_number"));
    assertEquals("Public Law", row.get("law_type"));
    assertEquals("D000563", row.get("on_behalf_of_bioguide_id"));
    assertEquals("Introduced on behalf of", row.get("on_behalf_of_type"));
    assertEquals(264, row.get("action_count"));
    assertEquals(2, row.get("cosponsor_count"));
  }

  @Test void absentBlocksAreNullAndZeroCounts() throws IOException {
    Map<String, Object> row = row("{\"bill\":{\"congress\":104,\"number\":\"3019\"}}");
    assertNull(row.get("law_number"));
    assertNull(row.get("policy_area"));
    assertNull(row.get("sponsor_is_by_request"));
    assertEquals(0, row.get("action_count"));
    assertEquals(0, row.get("cosponsor_count"));
  }

  @Test void rejectsAResponseForAnotherBill() {
    assertThrows(GovDataException.class,
        () -> row("{\"bill\":{\"congress\":104,\"number\":\"1\"}}"));
    assertThrows(GovDataException.class, () -> row("{\"error\":\"nope\"}"));
  }
}
