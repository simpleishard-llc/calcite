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

import java.util.Iterator;

/**
 * Transforms the {@code unitedstates/congress-legislators} {@code legislators-*.json} bodies
 * into one row per (bioguide_id, id_type, id_value): every identifier the source's {@code id}
 * object carries for a person, other than their own bioguide ID. A field holding an array
 * (a member can have several FEC IDs) yields one row per element.
 *
 * <p>A response without that shape fails the batch: an empty result would overwrite the
 * roster partition with nothing.
 */
public class CongressLegislatorIdsTransformer implements ResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(CongressLegislatorIdsTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String BIOGUIDE = "bioguide";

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
      JsonNode ids = person.path("id");
      JsonNode bioguide = ids.get(BIOGUIDE);
      if (bioguide == null || bioguide.asText().isEmpty()) {
        throw new IllegalStateException(
            "Congress Legislators: person without a bioguide ID in " + context.getUrl());
      }
      String bioguideId = bioguide.asText();
      Iterator<String> names = ids.fieldNames();
      while (names.hasNext()) {
        String idType = names.next();
        if (BIOGUIDE.equals(idType)) {
          continue;
        }
        JsonNode value = ids.get(idType);
        if (value.isArray()) {
          for (JsonNode element : value) {
            addRow(result, bioguideId, idType, element);
          }
        } else {
          addRow(result, bioguideId, idType, value);
        }
      }
    }
    if (result.size() == 0) {
      throw new IllegalStateException(
          "Congress Legislators: no identifiers found in " + context.getUrl());
    }

    LOGGER.debug("Congress Legislators: {} people, {} ids", people.size(), result.size());
    return result.toString();
  }

  private static void addRow(ArrayNode result, String bioguideId, String idType, JsonNode value) {
    if (value == null || value.isNull() || value.asText().isEmpty()) {
      return;
    }
    ObjectNode row = result.addObject();
    row.put("bioguide_id", bioguideId);
    row.put("id_type", idType);
    row.put("id_value", value.asText());
  }
}
