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

/**
 * Reshapes the Treasury Fiscal Data {@code mspd_table_1} response for
 * {@code fiscal.treasury_debt_by_security_class}.
 *
 * <p>Keeps the seven fields the table declares and renames {@code security_type_desc} and
 * {@code security_class_desc} to {@code security_type} and {@code security_class}; the response's
 * fiscal and calendar period fields are dropped. A response without a {@code data} array is an API
 * error and fails the fetch, and so does a row missing a kept field. Returns the array itself:
 * HttpSource does not apply {@code dataPath} to a transformer's output.
 */
public class TreasuryDebtBySecurityClassTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String[][] FIELDS = {
      {"record_date", "record_date"},
      {"src_line_nbr", "src_line_nbr"},
      {"security_type_desc", "security_type"},
      {"security_class_desc", "security_class"},
      {"debt_held_public_mil_amt", "debt_held_public_mil_amt"},
      {"intragov_hold_mil_amt", "intragov_hold_mil_amt"},
      {"total_mil_amt", "total_mil_amt"}};

  @Override public String transform(String response, RequestContext context) {
    try {
      JsonNode root = MAPPER.readTree(response);
      JsonNode data = root.get("data");
      if (data == null || !data.isArray()) {
        throw new IllegalStateException("Treasury MSPD response has no data array: "
            + ResponseText.printable(response.substring(0, Math.min(300, response.length()))));
      }
      ArrayNode out = MAPPER.createArrayNode();
      for (JsonNode row : data) {
        ObjectNode obj = out.addObject();
        for (String[] field : FIELDS) {
          JsonNode value = row.get(field[0]);
          if (value == null) {
            throw new IllegalStateException("Treasury MSPD row has no " + field[0] + ": " + row);
          }
          if (value.isTextual() && "null".equals(value.asText())) {
            obj.putNull(field[1]);
          } else {
            obj.set(field[1], value);
          }
        }
      }
      return MAPPER.writeValueAsString(out);
    } catch (IOException e) {
      throw new IllegalStateException("Treasury MSPD response is not valid JSON", e);
    }
  }
}
