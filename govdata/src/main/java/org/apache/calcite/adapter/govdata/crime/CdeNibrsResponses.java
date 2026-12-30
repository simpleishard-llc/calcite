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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.RequestContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;

/** Parsing helpers shared by the FBI CDE {@code /nibrs/} response transformers. */
final class CdeNibrsResponses {

  static final ObjectMapper MAPPER = new ObjectMapper();

  private CdeNibrsResponses() {
  }

  static JsonNode parse(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      throw new IllegalStateException("CDE NIBRS: empty response for " + context.getUrl());
    }
    try {
      return MAPPER.readTree(response);
    } catch (IOException e) {
      throw new IllegalStateException(
          "CDE NIBRS: unparseable response for " + context.getUrl(), e);
    }
  }

  static String dimension(RequestContext context, String name) {
    String value = context.getDimensionValues().get(name);
    if (value == null || value.isEmpty()) {
      throw new IllegalStateException(
          "CDE NIBRS: dimension '" + name + "' missing for " + context.getUrl());
    }
    return value;
  }

  /** Returns the object at {@code path} under {@code root}, failing if it is not there. */
  static JsonNode requireObject(JsonNode root, RequestContext context, String... path) {
    JsonNode node = root;
    for (String key : path) {
      node = node.path(key);
      if (!node.isObject()) {
        throw new IllegalStateException("CDE NIBRS: no object '" + String.join(".", path)
            + "' in response for " + context.getUrl());
      }
    }
    return node;
  }
}
