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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.util.List;
import java.util.Map;

/**
 * Transforms the {@code unitedstates/congress-legislators}
 * {@code legislators-current.yaml} / {@code legislators-historical.yaml} bodies (a YAML list of
 * one entry per person) into one row per person, keyed on {@code bioguide_id}.
 */
public class CongressLegislatorsTransformer implements ResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(CongressLegislatorsTransformer.class);
  private static final ObjectMapper JSON_MAPPER = new ObjectMapper();
  /** The historical file is about 9 MB, above SnakeYAML's 3 MB default. */
  private static final int CODE_POINT_LIMIT = 64 * 1024 * 1024;

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      throw new IllegalStateException(
          "Congress Legislators: empty response for " + context.getUrl());
    }

    LoaderOptions loaderOptions = new LoaderOptions();
    loaderOptions.setCodePointLimit(CODE_POINT_LIMIT);
    Object parsed = new Yaml(loaderOptions).load(response);
    if (!(parsed instanceof List)) {
      throw new IllegalStateException(
          "Congress Legislators: expected a YAML list at the document root");
    }

    ArrayNode result = JSON_MAPPER.createArrayNode();
    for (Object entry : (List<?>) parsed) {
      Map<?, ?> person = (Map<?, ?>) entry;
      Map<?, ?> id = (Map<?, ?>) person.get("id");
      Map<?, ?> name = (Map<?, ?>) person.get("name");
      Map<?, ?> bio = (Map<?, ?>) person.get("bio");
      ObjectNode row = JSON_MAPPER.createObjectNode();
      row.put("bioguide_id", asString(id.get("bioguide")));
      row.put("first_name", asString(name.get("first")));
      row.put("last_name", asString(name.get("last")));
      row.put("gender", asString(bio.get("gender")));
      row.put("birth_date", asString(bio.get("birthday")));
      result.add(row);
    }

    LOGGER.debug("Congress Legislators: Transformed {} rows", result.size());
    return result.toString();
  }

  private static String asString(Object value) {
    return value == null ? null : value.toString();
  }
}
