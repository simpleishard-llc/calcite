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

/**
 * Shared reading of a Fiscal Data Daily Treasury Statement (DTS) response: the four balance
 * columns (published in millions of dollars), the fiscal calendar, and the source's literal
 * {@code "null"} strings, which become nulls.
 *
 * <p>The request covers one calendar year, which fits in one page; a response the API split
 * into pages is rejected rather than partly loaded. A year with no statements yet yields no
 * rows.
 */
public abstract class AbstractDtsTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String[] BALANCE_FIELDS = {
      "close_today_bal", "open_today_bal", "open_month_bal", "open_fiscal_year_bal"};

  private static final String[] INTEGER_FIELDS = {
      "src_line_nbr", "record_fiscal_year", "record_fiscal_quarter"};

  @Override public String transform(String response, RequestContext context) {
    JsonNode root;
    try {
      root = MAPPER.readTree(response);
    } catch (IOException e) {
      throw new IllegalStateException("DTS: response is not JSON from " + context.getUrl(), e);
    }
    JsonNode data = root.path("data");
    JsonNode totalPages = root.path("meta").path("total-pages");
    if (!data.isArray() || !totalPages.isNumber()) {
      throw new IllegalStateException("DTS: no data array or meta.total-pages in response from "
          + context.getUrl());
    }
    if (totalPages.asInt() > 1) {
      throw new IllegalStateException("DTS: response is split into " + totalPages.asInt()
          + " pages; page[size] is too small for " + context.getUrl());
    }

    ArrayNode out = MAPPER.createArrayNode();
    for (JsonNode row : data) {
      ObjectNode flat = out.addObject();
      flat.put("record_date", required(row, "record_date"));
      addLabels(row, flat);
      for (String field : BALANCE_FIELDS) {
        String value = text(row, field);
        if (value == null) {
          flat.putNull(field + "_usd_million");
        } else {
          flat.put(field + "_usd_million", Double.parseDouble(value));
        }
      }
      for (String field : INTEGER_FIELDS) {
        flat.put(field, Integer.parseInt(required(row, field)));
      }
    }
    return out.toString();
  }

  /** Copies the table's own label columns and adds the stable code for the line. */
  protected abstract void addLabels(JsonNode row, ObjectNode flat);

  /** The field's value, or null for the source's literal "null" string. */
  protected static String text(JsonNode row, String field) {
    JsonNode node = row.get(field);
    if (node == null) {
      throw new IllegalStateException("DTS: field " + field + " is absent");
    }
    String value = node.asText();
    return node.isNull() || "null".equals(value) ? null : value;
  }

  protected static String required(JsonNode row, String field) {
    String value = text(row, field);
    if (value == null) {
      throw new IllegalStateException("DTS: field " + field + " is null");
    }
    return value;
  }
}
