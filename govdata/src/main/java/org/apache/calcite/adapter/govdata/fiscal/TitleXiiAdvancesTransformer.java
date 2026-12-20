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
package org.apache.calcite.adapter.govdata.fiscal;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Collapses repeated lines in the Treasury Fiscal Data {@code title_xii} response for
 * {@code fiscal.state_ui_title_xii_advances}.
 *
 * <p>Treasury sometimes lists a state twice on the same day, as two lines that differ only in
 * {@code src_line_nbr}. The second line is dropped so (record_date, state_nm) is unique. Two
 * lines for one state and day whose figures differ are not a repeat and fail the fetch. A
 * response without a {@code data} array is an API error and fails the fetch. Returns the
 * {@code data} array itself: HttpSource does not apply {@code dataPath} to a transformer's
 * output.
 */
public class TitleXiiAdvancesTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Override public String transform(String response, RequestContext context) {
    try {
      JsonNode root = MAPPER.readTree(response);
      JsonNode data = root.get("data");
      if (data == null || !data.isArray()) {
        throw new IllegalStateException("Title XII response has no data array: "
            + response.substring(0, Math.min(300, response.length())));
      }
      ArrayNode out = MAPPER.createArrayNode();
      Map<String, ObjectNode> seen = new HashMap<String, ObjectNode>();
      for (JsonNode row : data) {
        ObjectNode obj = ((ObjectNode) row).deepCopy();
        obj.remove("src_line_nbr");
        String key = obj.get("record_date").asText() + "|" + obj.get("state_nm").asText();
        ObjectNode first = seen.get(key);
        if (first == null) {
          seen.put(key, obj);
          out.add(obj);
        } else if (!first.equals(obj)) {
          throw new IllegalStateException("Title XII has two different lines for " + key
              + ": " + first + " and " + obj);
        }
      }
      return MAPPER.writeValueAsString(out);
    } catch (IOException e) {
      throw new IllegalStateException("Title XII response is not valid JSON", e);
    }
  }
}
