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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Iterator;
import java.util.Map;

/**
 * Transforms FBI CDE police employment responses into flat rows.
 *
 * <p>The CDE /pe/{state} endpoint returns nested data keyed by year with
 * rates and actual counts for officers and civilians.
 *
 * <p>Output: One row per year with officers_per_1000 (sworn officers only), male/female officer
 * and civilian counts, and participated_population.
 */
public class CdePoliceEmploymentTransformer implements ResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(CdePoliceEmploymentTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      LOGGER.warn("CDE PE: Empty response for {}", context.getUrl());
      return "[]";
    }

    try {
      JsonNode root = MAPPER.readTree(response);
      String stateAbbr = context.getDimensionValues().get("state_abbr");
      String yearDim = context.getDimensionValues().get("year");

      ArrayNode result = MAPPER.createArrayNode();

      if (root.isArray()) {
        for (JsonNode item : root) {
          result.add(buildRow(item, stateAbbr));
        }
      } else if (root.isObject()) {
        // Section-based response: rates / actuals / populations / tooltips / cde_properties
        if (root.has("rates") || root.has("actuals")) {
          ObjectNode row = MAPPER.createObjectNode();
          row.put("state_abbr", stateAbbr != null ? stateAbbr : "");
          if (yearDim != null) {
            try {
              row.put("year", Integer.parseInt(yearDim));
            } catch (NumberFormatException e) {
              // year stays absent; injected by partition
            }
          }
          extractSectionedFields(row, root, yearDim);
          result.add(row);
        } else {
          JsonNode results = root.get("results");
          if (results != null && results.isArray()) {
            for (JsonNode item : results) {
              result.add(buildRow(item, stateAbbr));
            }
          } else {
            Iterator<Map.Entry<String, JsonNode>> fields = root.properties().iterator();
            while (fields.hasNext()) {
              Map.Entry<String, JsonNode> entry = fields.next();
              String key = entry.getKey();
              JsonNode value = entry.getValue();
              if ("pagination".equals(key) || "message".equals(key)) {
                continue;
              }
              if (value.isObject()) {
                ObjectNode row = MAPPER.createObjectNode();
                row.put("state_abbr", stateAbbr != null ? stateAbbr : "");
                try {
                  row.put("year", Integer.parseInt(key));
                } catch (NumberFormatException e) {
                  if (yearDim != null) {
                    try {
                      row.put("year", Integer.parseInt(yearDim));
                    } catch (NumberFormatException e2) {
                      // omit
                    }
                  }
                }
                extractFlatFields(row, value);
                result.add(row);
              }
            }
          }
        }
      }

      LOGGER.debug("CDE PE: Transformed {} records for state={}",
          result.size(), stateAbbr);
      return result.toString();

    } catch (Exception e) {
      throw new RuntimeException("CDE PE: Failed to parse response for " + context.getUrl(), e);
    }
  }

  private ObjectNode buildRow(JsonNode item, String stateAbbr) {
    ObjectNode row = MAPPER.createObjectNode();
    row.put("state_abbr", stateAbbr != null ? stateAbbr : "");

    JsonNode yearNode = item.get("data_year");
    if (yearNode == null) {
      yearNode = item.get("year");
    }
    if (yearNode != null) {
      row.put("year", yearNode.asInt());
    }

    extractFlatFields(row, item);
    return row;
  }

  /** Handles section-based response: rates/actuals/populations keyed by label → year → value. */
  private void extractSectionedFields(ObjectNode row, JsonNode root, String year) {
    JsonNode actuals = root.get("actuals");
    extractLongFromSection(row, "male_officers", actuals, "Male Officers", year);
    extractLongFromSection(row, "female_officers", actuals, "Female Officers", year);
    extractLongFromSection(row, "male_civilians", actuals, "Male Civilians", year);
    extractLongFromSection(row, "female_civilians", actuals, "Female Civilians", year);

    JsonNode populations = root.get("populations");
    extractLongFromSection(row, "participated_population", populations,
        "Participated Population", year);
    putSwornPer1000(row);
  }

  /**
   * Sworn officers per 1,000 people covered. The source's own rate counts civilian employees
   * too, so the column is derived from the sworn counts and the covered population.
   */
  static void putSwornPer1000(ObjectNode row) {
    JsonNode male = row.get("male_officers");
    JsonNode female = row.get("female_officers");
    JsonNode pop = row.get("participated_population");
    boolean haveOfficers = (male != null && male.isNumber()) || (female != null && female.isNumber());
    if (!haveOfficers || pop == null || !pop.isNumber() || pop.longValue() <= 0) {
      row.putNull("officers_per_1000");
      return;
    }
    long sworn = (male != null && male.isNumber() ? male.longValue() : 0L)
        + (female != null && female.isNumber() ? female.longValue() : 0L);
    row.put("officers_per_1000", sworn * 1000.0 / pop.longValue());
  }

  private static void extractLongFromSection(ObjectNode row, String targetKey,
      JsonNode section, String label, String year) {
    if (section != null && section.isObject() && year != null) {
      JsonNode labelNode = section.get(label);
      if (labelNode != null && labelNode.isObject() && labelNode.has(year)) {
        row.put(targetKey, labelNode.get(year).longValue());
        return;
      }
    }
    row.putNull(targetKey);
  }

  /** Handles flat key-value source (original flat API format). */
  private void extractFlatFields(ObjectNode row, JsonNode source) {
    putLongOrNull(row, "male_officers", source,
        "male_officer_ct", "male_officers", "male_total_officers");
    putLongOrNull(row, "female_officers", source,
        "female_officer_ct", "female_officers", "female_total_officers");
    putLongOrNull(row, "male_civilians", source,
        "male_civilian_ct", "male_civilians", "male_total_civilians");
    putLongOrNull(row, "female_civilians", source,
        "female_civilian_ct", "female_civilians", "female_total_civilians");
    putLongOrNull(row, "participated_population", source,
        "pe_ct_pop", "participated_population", "population");
    putSwornPer1000(row);
  }

  private static void putLongOrNull(ObjectNode row, String key,
      JsonNode source, String... sourceKeys) {
    for (String sk : sourceKeys) {
      JsonNode value = source.get(sk);
      if (value != null && !value.isNull()) {
        if (value.isNumber()) {
          row.put(key, value.longValue());
          return;
        }
        try {
          row.put(key, Long.parseLong(value.asText()));
          return;
        } catch (NumberFormatException e) {
          // continue
        }
      }
    }
    row.putNull(key);
  }
}
