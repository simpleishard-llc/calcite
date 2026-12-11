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

import org.apache.calcite.adapter.govdata.GovDataException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for {@link RegulationsCommentHeadersProvider#rowOf}. */
@Tag("unit")
class RegulationsCommentHeadersProviderTest {

  private static JsonNode json(String s) throws IOException {
    return new ObjectMapper().readTree(s);
  }

  @Test void mapsAListItemToARow() throws IOException {
    Map<String, Object> row = RegulationsCommentHeadersProvider.rowOf(json(
        "{\"id\":\"EPA-HQ-OAR-2025-0124-2999\",\"attributes\":{\"agencyId\":\"EPA\","
        + "\"objectId\":\"09000064b957e416\",\"documentType\":\"Public Submission\","
        + "\"withdrawn\":false,\"postedDate\":\"2025-01-01T05:00:00Z\","
        + "\"lastModifiedDate\":\"2025-01-01T11:05:26Z\",\"title\":\"Comment from X\"}}"));
    assertEquals("EPA-HQ-OAR-2025-0124-2999", row.get("comment_id"));
    assertEquals("EPA-HQ-OAR-2025-0124", row.get("docket_id"));
    assertEquals("EPA", row.get("agency_id"));
    assertEquals(Boolean.FALSE, row.get("withdrawn"));
    assertEquals("Comment from X", row.get("title"));
  }

  @Test void rejectsAnIdWithoutASequenceNumber() throws IOException {
    assertThrows(GovDataException.class, () -> RegulationsCommentHeadersProvider.rowOf(
        json("{\"id\":\"NOSEQUENCE\",\"attributes\":{}}")));
  }

  @Test void rejectsAnItemWithoutAttributes() throws IOException {
    assertThrows(GovDataException.class, () -> RegulationsCommentHeadersProvider.rowOf(
        json("{\"id\":\"A-1\"}")));
  }
}
