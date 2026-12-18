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

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for {@link FpaFodOwnerYearTransformer}. */
@Tag("unit")
public class FpaFodOwnerYearTransformerTest {

  private final FpaFodOwnerYearTransformer transformer = new FpaFodOwnerYearTransformer();

  private static final RequestContext CONTEXT = RequestContext.builder()
      .url("https://example.invalid")
      .dimensionValues(Collections.singletonMap("fire_year", "2000"))
      .build();

  private static String feature(String state, String owner, int count, double acres) {
    return "{\"attributes\":{\"state\":\"" + state + "\",\"owner_descr\":\"" + owner
        + "\",\"fire_count\":" + count + ",\"fire_size_acres\":" + acres + "}}";
  }

  @Test void sumsGroupsThatDifferOnlyInCase() throws IOException {
    String response = "{\"features\":[" + feature("CA", "PRIVATE", 10, 17.5) + ","
        + feature("ca", "Private", 2, 100d) + "," + feature("ID", "BLM", 3, 9d) + "]}";
    JsonNode rows = new ObjectMapper().readTree(transformer.transform(response, CONTEXT));
    assertEquals(2, rows.size());
    assertEquals(2000, rows.get(0).get("fire_year").asInt());
    assertEquals("06", rows.get(0).get("state_fips").asText());
    assertEquals("PRIVATE", rows.get(0).get("owner_descr").asText());
    assertEquals(12, rows.get(0).get("fire_count").asInt());
    assertEquals(117.5, rows.get(0).get("fire_size_acres").asDouble(), 1e-9);
    assertEquals("BLM", rows.get(1).get("owner_descr").asText());
  }

  @Test void rejectsIncompleteResponses() {
    assertThrows(RuntimeException.class,
        () -> transformer.transform("{\"features\":[]}", CONTEXT));
    assertThrows(RuntimeException.class,
        () -> transformer.transform("{\"exceededTransferLimit\":true,\"features\":["
            + feature("CA", "BLM", 1, 1d) + "]}", CONTEXT));
    assertThrows(RuntimeException.class,
        () -> transformer.transform("{\"error\":{\"code\":400}}", CONTEXT));
    assertThrows(RuntimeException.class,
        () -> transformer.transform("{\"features\":[" + feature("ZZ", "BLM", 1, 1d) + "]}",
            CONTEXT));
  }
}
