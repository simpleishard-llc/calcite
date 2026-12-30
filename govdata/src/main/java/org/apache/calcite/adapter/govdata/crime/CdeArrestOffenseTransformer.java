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
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Transforms the FBI CDE arrest response for one offense code into demographic rows.
 *
 * <p>The response carries the offense's arrestee sex, race and age-by-sex counts, plus an
 * "Offense Breakdown" object listing every offense with zero for all but the requested one.
 * The demographic sections become rows; "Offense Breakdown" is used to check that the
 * counts belong to the requested offense, because the API answers an unrecognized code with
 * all zeros instead of an error.
 *
 * <p>Output: state_abbr, year, offense_code, offense, offense_group, section, label, count.
 */
public class CdeArrestOffenseTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String OFFENSES_RESOURCE = "/crime/arrest_offense_codes.json";
  private static final String BREAKDOWN = "Offense Breakdown";
  private static final List<String> SECTIONS =
      Arrays.asList("Arrestee Sex", "Arrestee Race",
          "Male Arrests By Age", "Female Arrests By Age");

  private static final JsonNode OFFENSES = loadOffenses();

  private static JsonNode loadOffenses() {
    try (InputStream in =
        CdeArrestOffenseTransformer.class.getResourceAsStream(OFFENSES_RESOURCE)) {
      if (in == null) {
        throw new IllegalStateException("Missing resource " + OFFENSES_RESOURCE);
      }
      return MAPPER.readTree(in);
    } catch (IOException e) {
      throw new IllegalStateException("Cannot read " + OFFENSES_RESOURCE, e);
    }
  }

  @Override public String transform(String response, RequestContext context) {
    String stateAbbr = required(context, "state_abbr");
    int year = Integer.parseInt(required(context, "year"));
    String code = required(context, "offense_code");
    JsonNode offense = OFFENSES.get(code);
    if (offense == null) {
      throw new IllegalStateException("CDE arrests: offense code " + code + " is not in "
          + OFFENSES_RESOURCE);
    }
    String offenseName = offense.get("offense").asText();

    JsonNode root;
    try {
      root = MAPPER.readTree(response);
    } catch (IOException e) {
      throw new IllegalStateException("CDE arrests: unparseable response for "
          + context.getUrl(), e);
    }

    Iterator<Map.Entry<String, JsonNode>> breakdown =
        section(root, BREAKDOWN, context).properties().iterator();
    while (breakdown.hasNext()) {
      Map.Entry<String, JsonNode> entry = breakdown.next();
      if (entry.getValue().asLong() != 0 && !entry.getKey().equals(offenseName)) {
        throw new IllegalStateException("CDE arrests: code " + code + " (" + offenseName
            + ") returned counts for '" + entry.getKey() + "': " + context.getUrl());
      }
    }

    ArrayNode result = MAPPER.createArrayNode();
    for (String name : SECTIONS) {
      Iterator<Map.Entry<String, JsonNode>> labels =
          section(root, name, context).properties().iterator();
      while (labels.hasNext()) {
        Map.Entry<String, JsonNode> entry = labels.next();
        if (!entry.getValue().canConvertToLong()) {
          throw new IllegalStateException("CDE arrests: non-integer count for '"
              + entry.getKey() + "' in " + name + ": " + context.getUrl());
        }
        ObjectNode row = result.addObject();
        row.put("state_abbr", stateAbbr);
        row.put("year", year);
        row.put("offense_code", code);
        row.put("offense", offenseName);
        row.put("offense_group", offense.get("offense_group").asText());
        row.put("section", name);
        row.put("label", entry.getKey());
        row.put("count", entry.getValue().longValue());
      }
    }
    return result.toString();
  }

  private static String required(RequestContext context, String dimension) {
    String value = context.getDimensionValues().get(dimension);
    if (value == null || value.isEmpty()) {
      throw new IllegalStateException("CDE arrests: missing dimension " + dimension
          + " for " + context.getUrl());
    }
    return value;
  }

  private static JsonNode section(JsonNode root, String name, RequestContext context) {
    JsonNode section = root == null ? null : root.get(name);
    if (section == null || !section.isObject()) {
      throw new IllegalStateException("CDE arrests: response has no '" + name
          + "' object: " + context.getUrl());
    }
    return section;
  }
}
