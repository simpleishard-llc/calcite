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
package org.apache.calcite.adapter.govdata.officials;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Transforms the {@code unitedstates/congress-legislators} {@code legislators-historical.json}
 * and {@code legislators-current.json} bodies (a JSON array of people, each holding
 * {@code id}, {@code name}, {@code bio} and a {@code terms} array) into one flat row per
 * person per term of service.
 *
 * <p>A response without that shape fails the batch: an empty result would overwrite the
 * roster partition with nothing.
 */
public class CongressLegislatorTermsTransformer implements ResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(CongressLegislatorTermsTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** The source's documented marker for a House district that is not known. */
  private static final int UNKNOWN_DISTRICT = -1;

  @Override public String transform(String response, RequestContext context) {
    JsonNode people;
    try {
      people = MAPPER.readTree(response);
    } catch (Exception e) {
      throw new IllegalStateException(
          "Congress Legislators: response is not JSON for " + context.getUrl(), e);
    }
    if (people == null || !people.isArray() || people.size() == 0) {
      throw new IllegalStateException(
          "Congress Legislators: expected a non-empty JSON array for " + context.getUrl());
    }

    ArrayNode result = MAPPER.createArrayNode();
    for (JsonNode person : people) {
      String bioguideId = required(person.path("id"), "bioguide", context);
      JsonNode terms = person.path("terms");
      if (!terms.isArray() || terms.size() == 0) {
        throw new IllegalStateException(
            "Congress Legislators: no terms for " + bioguideId + " in " + context.getUrl());
      }
      JsonNode name = person.path("name");
      JsonNode bio = person.path("bio");
      int termNumber = 0;
      for (JsonNode term : terms) {
        termNumber++;
        ObjectNode row = result.addObject();
        row.put("bioguide_id", bioguideId);
        row.put("term_number", termNumber);
        row.put("chamber", chamber(required(term, "type", context), context));
        row.put("term_start", required(term, "start", context));
        row.put("term_end", required(term, "end", context));
        row.put("first_name", text(name, "first"));
        row.put("middle_name", text(name, "middle"));
        row.put("last_name", text(name, "last"));
        row.put("suffix", text(name, "suffix"));
        row.put("nickname", text(name, "nickname"));
        row.put("official_full_name", text(name, "official_full"));
        row.put("birth_date", text(bio, "birthday"));
        row.put("gender", text(bio, "gender"));
        row.put("state_abbr", required(term, "state", context));
        JsonNode district = term.get("district");
        if (district == null || district.isNull() || district.asInt() == UNKNOWN_DISTRICT) {
          row.putNull("district");
        } else {
          row.put("district", district.asInt());
        }
        JsonNode senateClass = term.get("class");
        if (senateClass == null || senateClass.isNull()) {
          row.putNull("senate_class");
        } else {
          row.put("senate_class", senateClass.asInt());
        }
        row.put("state_rank", text(term, "state_rank"));
        row.put("party", text(term, "party"));
        row.put("caucus", text(term, "caucus"));
        JsonNode affiliations = term.get("party_affiliations");
        row.put("party_affiliations_json",
            affiliations == null || affiliations.isNull() ? null : affiliations.toString());
        row.put("how_seated", text(term, "how"));
        row.put("end_type", text(term, "end-type"));
      }
    }

    LOGGER.debug("Congress Legislators: {} people, {} terms", people.size(), result.size());
    return result.toString();
  }

  private static String chamber(String type, RequestContext context) {
    if ("sen".equals(type)) {
      return "Senate";
    }
    if ("rep".equals(type)) {
      return "House";
    }
    throw new IllegalStateException(
        "Congress Legislators: unknown term type '" + type + "' in " + context.getUrl());
  }

  private static String required(JsonNode node, String field, RequestContext context) {
    String value = text(node, field);
    if (value == null) {
      throw new IllegalStateException(
          "Congress Legislators: missing '" + field + "' in " + context.getUrl());
    }
    return value;
  }

  private static String text(JsonNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || value.isNull() || value.asText().isEmpty()) {
      return null;
    }
    return value.asText();
  }
}
