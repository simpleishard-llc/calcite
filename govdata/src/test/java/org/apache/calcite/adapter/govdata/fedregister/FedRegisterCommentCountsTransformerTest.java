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
package org.apache.calcite.adapter.govdata.fedregister;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link FedRegisterCommentCountsTransformer}. */
@Tag("unit")
class FedRegisterCommentCountsTransformerTest {

  private final FedRegisterCommentCountsTransformer transformer =
      new FedRegisterCommentCountsTransformer();

  private JsonNode transform(String body) throws IOException {
    RequestContext context = RequestContext.builder()
        .url("https://www.federalregister.gov/api/v1/documents.json")
        .build();
    return new ObjectMapper().readTree(transformer.transform(body, context));
  }

  @Test void flattensMatchedDocumentsAndSkipsUnmatched() throws IOException {
    JsonNode rows = transform("{\"count\":2,\"results\":["
        + "{\"document_number\":\"2026-19072\",\"publication_date\":\"2026-09-17\","
        + "\"type\":\"Proposed Rule\",\"comments_close_on\":\"2026-11-02\","
        + "\"regulations_dot_gov_info\":{\"document_id\":\"EPA-HQ-OAR-2025-0124-2920\","
        + "\"comments_count\":165107,\"agency_id\":\"EPA\",\"title\":\"Repeal\","
        + "\"supporting_documents_count\":166,"
        + "\"checked_regulationsdotgov_at\":\"2026-11-19T09:55:04Z\"}},"
        + "{\"document_number\":\"2026-00001\",\"publication_date\":\"2026-09-17\","
        + "\"type\":\"Notice\",\"comments_close_on\":null,"
        + "\"regulations_dot_gov_info\":{\"checked_regulationsdotgov_at\":\"x\"}}]}");
    assertEquals(1, rows.size());
    JsonNode row = rows.get(0);
    assertEquals("2026-19072", row.get("document_number").asText());
    assertEquals("EPA-HQ-OAR-2025-0124", row.get("docket_id").asText());
    assertEquals(165107L, row.get("comments_count").asLong());
    assertEquals("2026-11-19T09:55:04Z", row.get("comments_checked_at").asText());
  }

  @Test void emptyWindowYieldsNoRows() throws IOException {
    assertTrue(transform("{\"description\":\"Documents\",\"count\":0}").isEmpty());
  }

  @Test void failsOnIncompleteResponses() {
    assertThrows(RuntimeException.class, () -> transform("{\"errors\":{}}"));
    assertThrows(RuntimeException.class, () -> transform("{\"count\":5}"));
    assertThrows(RuntimeException.class, () -> transform("{\"count\":10000,\"results\":[]}"));
    assertThrows(RuntimeException.class, () -> transform("<html>"));
  }
}
