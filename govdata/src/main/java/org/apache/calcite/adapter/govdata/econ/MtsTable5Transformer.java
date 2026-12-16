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
package org.apache.calcite.adapter.govdata.econ;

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
 * Flattens Treasury Monthly Treasury Statement Table 5 (outlays by agency and account).
 *
 * <p>Table 5 is a tree: each row names its parent through {@code parent_id}, and an account
 * label such as "Other" or "Intrabudgetary Transactions" means nothing without its ancestors.
 * This transformer adds {@code agency_name} (the top-level ancestor) and {@code parent_desc}
 * (the immediate parent), and turns the source's literal {@code "null"} strings into nulls.
 *
 * <p>The tree is rebuilt per {@code record_date}, so the response must hold the whole request
 * window: a response the API split into pages is rejected rather than partly loaded.
 */
public class MtsTable5Transformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String[] TEXT_FIELDS = {
      "record_date", "classification_desc", "classification_id", "parent_id",
      "line_code_nbr", "sequence_number_cd", "data_type_cd", "record_type_cd"};

  private static final String[] INTEGER_FIELDS = {
      "src_line_nbr", "sequence_level_nbr", "record_fiscal_year", "record_fiscal_quarter"};

  private static final String[] AMOUNT_FIELDS = {
      "current_month_gross_outly_amt", "current_month_app_rcpt_amt",
      "current_month_net_outly_amt", "current_fytd_gross_outly_amt",
      "current_fytd_app_rcpt_amt", "current_fytd_net_outly_amt",
      "prior_fytd_gross_outly_amt", "prior_fytd_app_rcpt_amt", "prior_fytd_net_outly_amt"};

  @Override public String transform(String response, RequestContext context) {
    JsonNode root;
    try {
      root = MAPPER.readTree(response);
    } catch (IOException e) {
      throw new IllegalStateException("MTS Table 5: response is not JSON from "
          + context.getUrl(), e);
    }
    JsonNode data = root.path("data");
    JsonNode totalPages = root.path("meta").path("total-pages");
    if (!data.isArray() || !totalPages.isNumber()) {
      throw new IllegalStateException("MTS Table 5: no data array or meta.total-pages in "
          + "response from " + context.getUrl());
    }
    if (totalPages.asInt() > 1) {
      throw new IllegalStateException("MTS Table 5: response is split into "
          + totalPages.asInt() + " pages; page[size] is too small for " + context.getUrl());
    }

    Map<String, JsonNode> byId = new HashMap<String, JsonNode>();
    for (JsonNode row : data) {
      byId.put(key(row, text(row, "classification_id")), row);
    }

    ArrayNode out = MAPPER.createArrayNode();
    for (JsonNode row : data) {
      ObjectNode flat = out.addObject();
      for (String field : TEXT_FIELDS) {
        flat.put(field, text(row, field));
      }
      for (String field : INTEGER_FIELDS) {
        flat.put(field, Integer.valueOf(required(row, field)));
      }
      for (String field : AMOUNT_FIELDS) {
        String value = text(row, field);
        if (value == null) {
          flat.putNull(field);
        } else {
          flat.put(field, Double.parseDouble(value));
        }
      }
      JsonNode parent = parentOf(row, byId);
      flat.put("parent_desc", parent == null ? null : label(parent));
      JsonNode top = row;
      for (JsonNode up = parent; up != null; up = parentOf(up, byId)) {
        top = up;
      }
      flat.put("agency_name", label(top));
    }
    return out.toString();
  }

  private static JsonNode parentOf(JsonNode row, Map<String, JsonNode> byId) {
    String parentId = text(row, "parent_id");
    if (parentId == null) {
      return null;
    }
    JsonNode parent = byId.get(key(row, parentId));
    if (parent == null) {
      throw new IllegalStateException("MTS Table 5: parent " + parentId + " of row "
          + text(row, "classification_id") + " is missing on " + text(row, "record_date"));
    }
    return parent;
  }

  private static String key(JsonNode row, String classificationId) {
    return text(row, "record_date") + '|' + classificationId;
  }

  /** A section header's description ends in ':'; the name of the section does not. */
  private static String label(JsonNode row) {
    String desc = required(row, "classification_desc");
    return desc.endsWith(":") ? desc.substring(0, desc.length() - 1) : desc;
  }

  /** The field's value, or null for the source's literal "null" string. */
  private static String text(JsonNode row, String field) {
    JsonNode node = row.get(field);
    if (node == null) {
      throw new IllegalStateException("MTS Table 5: field " + field + " is absent");
    }
    String value = node.asText();
    return node.isNull() || "null".equals(value) ? null : value;
  }

  private static String required(JsonNode row, String field) {
    String value = text(row, field);
    if (value == null) {
      throw new IllegalStateException("MTS Table 5: field " + field + " is null");
    }
    return value;
  }
}
