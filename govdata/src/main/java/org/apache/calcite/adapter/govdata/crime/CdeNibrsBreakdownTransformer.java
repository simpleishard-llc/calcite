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
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Iterator;
import java.util.Map;

/**
 * Flattens an FBI CDE {@code /nibrs/{area}/{offense}?type=totals} response into one row per
 * section, category and label.
 *
 * <p>The response has three sections ({@code victim}, {@code offender}, {@code offense}), each
 * holding categories (age, sex, race, location, ...) of label-to-count maps. The source sends
 * null counts for an area and period with no records; those labels emit no row.
 */
public class CdeNibrsBreakdownTransformer implements ResponseTransformer {

  private static final String[] SECTIONS = {"victim", "offender", "offense"};

  @Override public String transform(String response, RequestContext context) {
    JsonNode root = CdeNibrsResponses.parse(response, context);
    String stateAbbr = CdeNibrsResponses.dimension(context, "state_abbr");
    String offenseCode = CdeNibrsResponses.dimension(context, "offense");
    int year = Integer.parseInt(CdeNibrsResponses.dimension(context, "year"));

    ArrayNode result = CdeNibrsResponses.MAPPER.createArrayNode();
    for (String section : SECTIONS) {
      JsonNode categories = CdeNibrsResponses.requireObject(root, context, section);
      Iterator<Map.Entry<String, JsonNode>> categoryIt = categories.properties().iterator();
      while (categoryIt.hasNext()) {
        String category = categoryIt.next().getKey();
        JsonNode labels = CdeNibrsResponses.requireObject(categories, context, category);
        Iterator<Map.Entry<String, JsonNode>> labelIt = labels.properties().iterator();
        while (labelIt.hasNext()) {
          Map.Entry<String, JsonNode> label = labelIt.next();
          if (!label.getValue().isNumber()) {
            continue;
          }
          ObjectNode row = result.addObject();
          row.put("state_abbr", stateAbbr);
          row.put("offense_code", offenseCode);
          row.put("year", year);
          row.put("section", section);
          row.put("category", category);
          row.put("label", label.getKey());
          row.put("count", label.getValue().longValue());
        }
      }
    }
    return result.toString();
  }
}
