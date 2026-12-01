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

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Totals rows of a CDC WONDER data table are not records, whether the totals cell opens the row
 * (grand total) or follows the label of the group it closes (group subtotal).
 */
@Tag("unit")
class CdcWonderTotalsRowTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Test void groupSubtotalAndGrandTotalRowsAreDropped() throws Exception {
    String xml = "<page><data-table>"
        + "<r><c l=\"2022\" r=\"3\"/><c l=\"Alabama\" cd=\"01\"/><c v=\"19,894\"/></r>"
        + "<r><c l=\"Alaska\" cd=\"02\"/><c v=\"2,045\"/></r>"
        + "<r><c c=\"1\"/><c dt=\"21,939\"/></r>"
        + "<r><c l=\"2023\"/><c l=\"Alabama\" cd=\"01\"/><c v=\"20,462\"/></r>"
        + "<r><c l=\"2023\"/><c c=\"1\"/><c dt=\"20,462\"/></r>"
        + "<r><c c=\"2\"/><c dt=\"42,401\"/></r>"
        + "</data-table></page>";

    JsonNode rows = MAPPER.readTree(
        new CdcWonderCancerIncidenceResponseTransformer().transform(xml,
            RequestContext.builder()
                .url("https://wonder.cdc.gov/controller/datarequest/D210")
                .build()));

    assertEquals(3, rows.size());
    assertEquals("2022", rows.get(1).get("year").asText());
    assertEquals("Alaska", rows.get(1).get("state").asText());
    assertEquals("02", rows.get(1).get("state_fips").asText());
    assertEquals("2045", rows.get(1).get("cases").asText());
    assertEquals("2023", rows.get(2).get("year").asText());
    assertEquals("20462", rows.get(2).get("cases").asText());
  }
}
