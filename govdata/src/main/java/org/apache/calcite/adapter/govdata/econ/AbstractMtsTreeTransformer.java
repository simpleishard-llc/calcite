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
 * Flattens a Treasury Monthly Treasury Statement table that is printed as a tree.
 *
 * <p>Each row names its parent through {@code parent_id}, and a label such as "Other" means
 * nothing without its ancestors. This transformer adds the label of the top-level ancestor (in
 * the column the subclass names) and {@code parent_desc} (the immediate parent), and turns the
 * source's literal {@code "null"} strings into nulls.
 *
 * <p>The tree is rebuilt per {@code record_date}, so the response must hold the whole request
 * window: a response the API split into pages is rejected rather than partly loaded.
 */
abstract class AbstractMtsTreeTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String[] TEXT_FIELDS = {
      "record_date", "classification_desc", "classification_id", "parent_id",
      "line_code_nbr", "sequence_number_cd", "data_type_cd", "record_type_cd"};

  private static final String[] INTEGER_FIELDS = {
      "src_line_nbr", "sequence_level_nbr", "record_fiscal_year", "record_fiscal_quarter"};

  private final String tableName;
  private final String topColumn;
  private final String[] amountFields;

  AbstractMtsTreeTransformer(String tableName, String topColumn, String[] amountFields) {
    this.tableName = tableName;
    this.topColumn = topColumn;
    this.amountFields = amountFields.clone();
  }

  @Override public String transform(String response, RequestContext context) {
    JsonNode root;
    try {
      root = MAPPER.readTree(response);
    } catch (IOException e) {
      throw new IllegalStateException(tableName + ": response is not JSON from "
          + context.getUrl(), e);
    }
    JsonNode data = root.path("data");
    JsonNode totalPages = root.path("meta").path("total-pages");
    if (!data.isArray() || !totalPages.isNumber()) {
      throw new IllegalStateException(tableName + ": no data array or meta.total-pages in "
          + "response from " + context.getUrl());
    }
    if (totalPages.asInt() > 1) {
      throw new IllegalStateException(tableName + ": response is split into "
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
      for (String field : amountFields) {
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
      flat.put(topColumn, label(top));
    }
    return out.toString();
  }

  private JsonNode parentOf(JsonNode row, Map<String, JsonNode> byId) {
    String parentId = text(row, "parent_id");
    if (parentId == null) {
      return null;
    }
    JsonNode parent = byId.get(key(row, parentId));
    if (parent == null) {
      throw new IllegalStateException(tableName + ": parent " + parentId + " of row "
          + text(row, "classification_id") + " is missing on " + text(row, "record_date"));
    }
    return parent;
  }

  private String key(JsonNode row, String classificationId) {
    return text(row, "record_date") + '|' + classificationId;
  }

  /** A section header's description ends in ':'; the name of the section does not. */
  private String label(JsonNode row) {
    String desc = required(row, "classification_desc");
    return desc.endsWith(":") ? desc.substring(0, desc.length() - 1) : desc;
  }

  /** The field's value, or null for the source's literal "null" string. */
  private String text(JsonNode row, String field) {
    JsonNode node = row.get(field);
    if (node == null) {
      throw new IllegalStateException(tableName + ": field " + field + " is absent");
    }
    String value = node.asText();
    return node.isNull() || "null".equals(value) ? null : value;
  }

  private String required(JsonNode row, String field) {
    String value = text(row, field);
    if (value == null) {
      throw new IllegalStateException(tableName + ": field " + field + " is null");
    }
    return value;
  }
}
