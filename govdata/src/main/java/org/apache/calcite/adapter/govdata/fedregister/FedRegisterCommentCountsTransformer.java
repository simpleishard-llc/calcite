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
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;

/**
 * Flattens a page of Federal Register API documents into {@code fr_comment_counts} rows.
 *
 * <p>Each document carries a nested {@code regulations_dot_gov_info} object holding what
 * FederalRegister.gov last read from Regulations.gov. A row is emitted for each document that
 * object matches to a Regulations.gov document ({@code document_id}); the other documents have no
 * comment count to report.
 *
 * <p>The docket id is the Regulations.gov document id without its final sequence number
 * ({@code EPA-HQ-OAR-2025-0124-2920} belongs to docket {@code EPA-HQ-OAR-2025-0124}).
 *
 * <p>A response without a record count or results array fails the fetch, as does a window holding
 * more documents than the API will page through, so a partial month is never stored.
 */
public class FedRegisterCommentCountsTransformer implements ResponseTransformer {

  /** The API refuses to page past this many results for one query. */
  static final int API_RESULT_CEILING = 10000;

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Override public String transform(String response, RequestContext context) {
    JsonNode root;
    try {
      root = MAPPER.readTree(response);
    } catch (IOException e) {
      throw new RuntimeException("Federal Register: unparseable response for "
          + context.getUrl(), e);
    }
    if (root == null || !root.path("count").isInt()) {
      throw new RuntimeException("Federal Register: response without a record count for "
          + context.getUrl());
    }
    int count = root.get("count").intValue();
    if (count >= API_RESULT_CEILING) {
      throw new RuntimeException("Federal Register: " + count + " documents exceed the API's "
          + API_RESULT_CEILING + "-result paging limit for " + context.getUrl());
    }
    ArrayNode rows = MAPPER.createArrayNode();
    JsonNode results = root.get("results");
    if (results == null) {
      if (count != 0) {
        throw new RuntimeException("Federal Register: no results array for a window of " + count
            + " documents: " + context.getUrl());
      }
      return rows.toString();
    }
    for (JsonNode document : results) {
      JsonNode info = document.path("regulations_dot_gov_info");
      JsonNode regulationsId = info.path("document_id");
      if (!regulationsId.isTextual()) {
        continue;
      }
      String id = regulationsId.asText();
      int sequenceStart = id.lastIndexOf('-');
      if (sequenceStart <= 0) {
        throw new RuntimeException("Federal Register: Regulations.gov document id '" + id
            + "' has no sequence number: " + context.getUrl());
      }
      ObjectNode row = rows.addObject();
      row.set("document_number", document.get("document_number"));
      row.set("publication_date", document.get("publication_date"));
      row.set("type", document.get("type"));
      row.set("comments_close_on", document.get("comments_close_on"));
      row.put("regulations_gov_document_id", id);
      row.put("docket_id", id.substring(0, sequenceStart));
      row.set("docket_title", info.get("title"));
      row.set("agency_id", info.get("agency_id"));
      row.set("comments_count", info.get("comments_count"));
      row.set("comments_checked_at", info.get("checked_regulationsdotgov_at"));
      row.set("supporting_documents_count", info.get("supporting_documents_count"));
    }
    return rows.toString();
  }
}
