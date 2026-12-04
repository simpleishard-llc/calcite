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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link CdcWonderCancerIncidenceBySiteResponseTransformer}. */
@Tag("unit")
class CdcWonderCancerIncidenceBySiteResponseTransformerTest {

  /** Rows in the shape D210 returned for West Virginia and Alabama. */
  private static final String RESPONSE = "<?xml version=\"1.0\"?><page>"
      + "<request-parameters><parameter>\n<name>V_D210.V1</name>\n<value>2022</value>\n"
      + "</parameter></request-parameters><response><data-table show-all-labels=\"true\">"
      + "<r><c l=\"West Virginia\" cd=\"54\" cf=\"f\"/><c l=\"Lung and Bronchus\" h=\"3\"/>"
      + "<c v=\"2,201\"/><c v=\"1,774,122\"/>"
      + "<c v=\"79.6\" a=\"c\"><l v=\"(76.2 - 83.1)\"/></c></r>"
      + "<r><c l=\"Alabama\" cd=\"01\" cf=\"f\"/><c l=\"Pleura\" h=\"3\"/>"
      + "<c v=\"Suppressed\"/><c v=\"5,117,673\"/><c v=\"Suppressed\" a=\"c\"></c></r>"
      + "</data-table></response></page>";

  private static RequestContext context(String year) {
    return RequestContext.builder()
        .url("https://wonder.cdc.gov/controller/datarequest/D210")
        .dimensionValues(Collections.singletonMap("year", year))
        .build();
  }

  private static String transform(String response, String year) {
    return new CdcWonderCancerIncidenceBySiteResponseTransformer()
        .transform(response, context(year));
  }

  @Test void parsesRateAndConfidenceInterval() throws IOException {
    JsonNode row = new ObjectMapper().readTree(transform(RESPONSE, "2022")).get(0);
    assertEquals(2022, row.get("year").asInt());
    assertEquals("West Virginia", row.get("state").asText());
    assertEquals("54", row.get("state_fips").asText());
    assertEquals("Lung and Bronchus", row.get("cancer_site").asText());
    assertEquals(3, row.get("site_hierarchy_level").asInt());
    assertEquals(2201L, row.get("cases").asLong());
    assertEquals(1774122L, row.get("population").asLong());
    assertEquals(79.6, row.get("age_adjusted_rate").asDouble());
    assertEquals(76.2, row.get("age_adjusted_rate_lower_ci").asDouble());
    assertEquals(83.1, row.get("age_adjusted_rate_upper_ci").asDouble());
    assertEquals(false, row.get("is_suppressed").asBoolean());
  }

  @Test void suppressedCellKeepsItsPopulationOnly() throws IOException {
    JsonNode row = new ObjectMapper().readTree(transform(RESPONSE, "2022")).get(1);
    assertTrue(row.get("is_suppressed").asBoolean());
    assertTrue(row.get("cases").isNull());
    assertTrue(row.get("age_adjusted_rate").isNull());
    assertTrue(row.get("age_adjusted_rate_lower_ci").isNull());
    assertEquals(5117673L, row.get("population").asLong());
  }

  @Test void rejectsAResponseForAnotherYear() {
    assertThrows(IllegalStateException.class, () -> transform(RESPONSE, "2021"));
  }

  @Test void rejectsAnErrorPage() {
    assertThrows(IllegalStateException.class,
        () -> transform("<page><title>Processing Error</title></page>", "2022"));
  }
}
