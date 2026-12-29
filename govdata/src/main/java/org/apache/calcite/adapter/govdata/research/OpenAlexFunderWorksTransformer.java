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
package org.apache.calcite.adapter.govdata.research;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Flattens the OpenAlex {@code /funders} response into one row per (funder, publication year)
 * from each funder's {@code counts_by_year} array. A funder record with no usable id or name, or
 * a year entry without a year, is a source-shape change and fails the batch.
 */
public class OpenAlexFunderWorksTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String OPENALEX_PREFIX = "https://openalex.org/";

  @Override
  public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      throw new IllegalStateException("OpenAlex funders: empty response for " + context.getUrl());
    }
    try {
      JsonNode results = MAPPER.readTree(response).path("results");
      if (!results.isArray() || results.size() == 0) {
        throw new IllegalStateException("OpenAlex funders: no results array in response for "
            + context.getUrl());
      }
      ArrayNode out = MAPPER.createArrayNode();
      for (JsonNode f : results) {
        String id = text(f, "id");
        String name = text(f, "display_name");
        if (id == null || name == null) {
          throw new IllegalStateException("OpenAlex funders: record without id or display_name: "
              + f);
        }
        String funderId = id.startsWith(OPENALEX_PREFIX) ? id.substring(OPENALEX_PREFIX.length())
            : id;
        JsonNode ids = f.path("ids");
        for (JsonNode c : f.path("counts_by_year")) {
          if (!c.hasNonNull("year")) {
            throw new IllegalStateException("OpenAlex funders: counts_by_year entry without year"
                + " for " + funderId);
          }
          ObjectNode row = MAPPER.createObjectNode();
          row.put("funder_id", funderId);
          row.put("funder_name", name);
          putText(row, "ror_id", text(ids, "ror"));
          putText(row, "crossref_funder_id", text(ids, "crossref"));
          putText(row, "homepage_url", text(f, "homepage_url"));
          row.put("pub_year", c.get("year").asInt());
          putLong(row, "works_count", c, "works_count");
          putLong(row, "oa_works_count", c, "oa_works_count");
          putLong(row, "cited_by_count", c, "cited_by_count");
          out.add(row);
        }
      }
      return out.toString();
    } catch (java.io.IOException e) {
      throw new RuntimeException("OpenAlex funders: failed to parse response for "
          + context.getUrl(), e);
    }
  }

  private static String text(JsonNode n, String field) {
    JsonNode v = n.get(field);
    return v == null || v.isNull() || v.asText().isEmpty() ? null : v.asText();
  }

  private static void putText(ObjectNode out, String field, String value) {
    if (value == null) {
      out.putNull(field);
    } else {
      out.put(field, value);
    }
  }

  private static void putLong(ObjectNode out, String field, JsonNode src, String srcField) {
    if (src.hasNonNull(srcField)) {
      out.put(field, src.get(srcField).asLong());
    } else {
      out.putNull(field);
    }
  }
}
