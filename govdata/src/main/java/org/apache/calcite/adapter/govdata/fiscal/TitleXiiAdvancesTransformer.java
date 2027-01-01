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
import org.apache.calcite.adapter.file.etl.ResponseText;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reduces the Treasury Fiscal Data {@code title_xii} response to one line per
 * (record_date, state_nm) for {@code fiscal.state_ui_title_xii_advances}.
 *
 * <p>Each {@code src_line_nbr} is a position in that day's schedule, not a stable identity. The
 * source lists a state on two lines in these ways:
 *
 * <ul>
 * <li>Two lines with the same figures: a repeat, and one is kept.
 * <li>Illinois labelled as Indiana, on 2020-04-03 and 2020-04-06: line 6, in Illinois's place in
 * the alphabetical order, carries the authorization that the next day's schedule shows for
 * Illinois. It is relabelled.
 * <li>Virgin Islands with two running interest calculations, within 2022-05-16 to 2022-07-11 and
 * on 2023-10-02: the lower line continues the interest accrual of the days before and after, and
 * is kept. On 2022-05-18 the lower line's balance alone differs from the days on both sides, so
 * the balance comes from the higher line.
 * </ul>
 *
 * <p>Any other pair with different figures fails the fetch, as does a response without a
 * {@code data} array. Returns the {@code data} array itself: HttpSource does not apply
 * {@code dataPath} to a transformer's output.
 */
public class TitleXiiAdvancesTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String LINE = "src_line_nbr";
  private static final String BALANCE = "outstanding_advance_bal";

  @Override public String transform(String response, RequestContext context) {
    try {
      JsonNode root = MAPPER.readTree(response);
      JsonNode data = root.get("data");
      if (data == null || !data.isArray()) {
        throw new IllegalStateException("Title XII response has no data array: "
            + ResponseText.printable(response.substring(0, Math.min(300, response.length()))));
      }
      Map<String, List<ObjectNode>> lines = new LinkedHashMap<String, List<ObjectNode>>();
      for (JsonNode row : data) {
        ObjectNode obj = ((ObjectNode) row).deepCopy();
        relabelIllinois(obj);
        String key = obj.get("record_date").asText() + "|" + obj.get("state_nm").asText();
        List<ObjectNode> group = lines.get(key);
        if (group == null) {
          group = new ArrayList<ObjectNode>();
          lines.put(key, group);
        }
        group.add(obj);
      }
      ArrayNode out = MAPPER.createArrayNode();
      for (Map.Entry<String, List<ObjectNode>> group : lines.entrySet()) {
        out.add(resolve(group.getKey(), group.getValue()));
      }
      return MAPPER.writeValueAsString(out);
    } catch (IOException e) {
      throw new IllegalStateException("Title XII response is not valid JSON", e);
    }
  }

  private static void relabelIllinois(ObjectNode row) {
    String date = row.get("record_date").asText();
    if (("2020-04-03".equals(date) || "2020-04-06".equals(date))
        && "Indiana".equals(row.get("state_nm").asText())
        && "6".equals(row.get(LINE).asText())
        && "1200000000.00".equals(row.get("advance_auth_month_amt").asText())) {
      row.put("state_nm", "Illinois");
    }
  }

  private static ObjectNode resolve(String key, List<ObjectNode> group) {
    ObjectNode lowest = group.get(0);
    ObjectNode highest = group.get(0);
    for (ObjectNode row : group) {
      if (row.get(LINE).asInt() < lowest.get(LINE).asInt()) {
        lowest = row;
      }
      if (row.get(LINE).asInt() > highest.get(LINE).asInt()) {
        highest = row;
      }
    }
    ObjectNode kept = lowest.deepCopy();
    kept.remove(LINE);
    for (ObjectNode row : group) {
      ObjectNode other = row.deepCopy();
      other.remove(LINE);
      if (!kept.equals(other) && !hasTwoAccruals(row)) {
        throw new IllegalStateException("Title XII has two different lines for " + key
            + ": " + lowest + " and " + row);
      }
    }
    if ("2022-05-18|Virgin Islands".equals(key)) {
      kept.set(BALANCE, highest.get(BALANCE));
    }
    return kept;
  }

  private static boolean hasTwoAccruals(ObjectNode row) {
    String date = row.get("record_date").asText();
    return "Virgin Islands".equals(row.get("state_nm").asText())
        && (date.compareTo("2022-05-16") >= 0 && date.compareTo("2022-07-11") <= 0
            || "2023-10-02".equals(date));
  }
}
