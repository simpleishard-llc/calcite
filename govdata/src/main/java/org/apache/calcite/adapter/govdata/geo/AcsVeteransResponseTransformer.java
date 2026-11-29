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
package org.apache.calcite.adapter.govdata.geo;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Transforms ACS table B21001 (veteran status by sex by age) responses into one set of
 * variable codes for every vintage.
 *
 * <p>From the 2010 vintage on, B21001 carries all-sex and per-sex veteran subtotals ahead of
 * the sex-by-age cells, and the response passes through {@link CensusResponseTransformer}
 * unchanged. The 2009 vintage numbers the same table as sex by age only, so the same code
 * means a different cell. Its rows are rewritten to the later codes: age cells are copied,
 * and the subtotals are the sums of those cells. The survey publishes no margin of error for
 * those subtotals in 2009, so their margin fields are null.
 */
public class AcsVeteransResponseTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String SEX_BY_AGE_ONLY_VINTAGE = "2009";

  /** Male then female veteran cells by ascending age band, 2009 numbering. */
  private static final List<String> VETERAN_CELLS_2009 =
      Collections.unmodifiableList(
          Arrays.asList("004", "007", "010", "013", "016",
              "020", "023", "026", "029", "032"));

  /** The same cells as {@link #VETERAN_CELLS_2009}, in the 2010-and-later numbering. */
  private static final List<String> VETERAN_CELLS =
      Collections.unmodifiableList(
          Arrays.asList("008", "011", "014", "017", "020",
              "026", "029", "032", "035", "038"));

  /** Nonveteran cells, 2009 numbering. */
  private static final List<String> NONVETERAN_CELLS_2009 =
      Collections.unmodifiableList(
          Arrays.asList("005", "008", "011", "014", "017",
              "021", "024", "027", "030", "033"));

  private final CensusResponseTransformer census = new CensusResponseTransformer();

  @Override public String transform(String response, RequestContext context) {
    String vintage = context.getDimensionValues().get("effective_year");
    if (vintage == null) {
      throw new IllegalStateException("ACS veterans request has no effective_year: "
          + context.getDimensionValues());
    }
    String rows = census.transform(response, context);
    if (!SEX_BY_AGE_ONLY_VINTAGE.equals(vintage)) {
      return rows;
    }
    try {
      ArrayNode out = MAPPER.createArrayNode();
      for (JsonNode row : MAPPER.readTree(rows)) {
        out.add(toLaterCodes(row));
      }
      return MAPPER.writeValueAsString(out);
    } catch (IOException e) {
      throw new IllegalStateException(
          "Failed to rewrite 2009 B21001 response: " + e.getMessage(), e);
    }
  }

  private static ObjectNode toLaterCodes(JsonNode row) {
    ObjectNode out = MAPPER.createObjectNode();
    // Geography fields and the table total keep their codes.
    for (String field : new String[] {"NAME", "state", "county", "B21001_001E",
        "B21001_001M"}) {
      if (row.has(field)) {
        out.set(field, row.get(field));
      }
    }
    for (int i = 0; i < VETERAN_CELLS.size(); i++) {
      for (String suffix : new String[] {"E", "M"}) {
        out.set("B21001_" + VETERAN_CELLS.get(i) + suffix,
            required(row, "B21001_" + VETERAN_CELLS_2009.get(i) + suffix));
      }
    }
    putSum(out, "B21001_002", row, VETERAN_CELLS_2009);
    putSum(out, "B21001_003", row, NONVETERAN_CELLS_2009);
    putSum(out, "B21001_005", row, VETERAN_CELLS_2009.subList(0, 5));
    putSum(out, "B21001_023", row, VETERAN_CELLS_2009.subList(5, 10));
    return out;
  }

  /** Writes the estimate summed over {@code cells}, null if any is null, and a null margin. */
  private static void putSum(ObjectNode out, String code, JsonNode row, List<String> cells) {
    long sum = 0;
    boolean complete = true;
    for (String cell : cells) {
      JsonNode value = required(row, "B21001_" + cell + "E");
      if (value.isNull()) {
        complete = false;
      } else {
        sum += Long.parseLong(value.asText());
      }
    }
    if (complete) {
      out.put(code + "E", Long.toString(sum));
    } else {
      out.putNull(code + "E");
    }
    out.putNull(code + "M");
  }

  private static JsonNode required(JsonNode row, String field) {
    JsonNode value = row.get(field);
    if (value == null) {
      throw new IllegalStateException("2009 B21001 response row has no " + field + ": " + row);
    }
    return value;
  }
}
