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
package org.apache.calcite.adapter.govdata.census;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;
import org.apache.calcite.adapter.govdata.geo.CensusResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;

/**
 * Shapes the ACS 1-Year vacancy status (B25004) and tenure (B25003) cells of one request into one
 * row per geography, and computes the two ACS vacancy rates in percent:
 *
 * <ul>
 *   <li>rental: for rent / (renter occupied + rented not occupied + for rent)</li>
 *   <li>homeowner: for sale only / (owner occupied + sold not occupied + for sale only)</li>
 * </ul>
 *
 * <p>A requested variable missing from a response is an error. A cell the Census Bureau returns as
 * null or as a negative annotation code is null, and so is a rate with a null term or a zero
 * denominator.
 */
public class AcsHousingVacancyTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final String METRO_FIELD =
      "metropolitan statistical area/micropolitan statistical area";

  /** {column, Census cell}. */
  private static final String[][] CELLS = {
      {"total_vacant", "B25004_001"},
      {"for_rent", "B25004_002"},
      {"rented_not_occupied", "B25004_003"},
      {"for_sale_only", "B25004_004"},
      {"sold_not_occupied", "B25004_005"},
      {"seasonal", "B25004_006"},
      {"migrant_workers", "B25004_007"},
      {"other_vacant", "B25004_008"},
      {"occupied_units", "B25003_001"},
      {"owner_occupied", "B25003_002"},
      {"renter_occupied", "B25003_003"}
  };

  private final CensusResponseTransformer census = new CensusResponseTransformer();

  @Override public String transform(String response, RequestContext context) {
    String objects = census.transform(response, context);
    try {
      JsonNode rows = MAPPER.readTree(objects);
      if (!rows.isArray()) {
        throw new IllegalStateException("B25004: response is not an array of rows");
      }
      ArrayNode out = MAPPER.createArrayNode();
      for (JsonNode row : rows) {
        addRow(out.addObject(), row);
      }
      return MAPPER.writeValueAsString(out);
    } catch (IOException e) {
      throw new IllegalStateException("B25004: unparsable response", e);
    }
  }

  private static void addRow(ObjectNode record, JsonNode row) {
    record.put("geo_name", text(row, "NAME"));
    record.put("state", row.has("state") ? text(row, "state") : null);
    record.put("cbsa_code", row.has(METRO_FIELD) ? text(row, METRO_FIELD) : null);
    for (String[] cell : CELLS) {
      record.put(cell[0], value(row, cell[1] + "E"));
      record.put(cell[0] + "_moe", value(row, cell[1] + "M"));
    }
    record.put("rental_vacancy_rate",
        rate(record, "for_rent", "renter_occupied", "rented_not_occupied"));
    record.put("homeowner_vacancy_rate",
        rate(record, "for_sale_only", "owner_occupied", "sold_not_occupied"));
  }

  private static Double rate(ObjectNode record, String vacant, String occupied, String pending) {
    if (record.get(vacant).isNull() || record.get(occupied).isNull()
        || record.get(pending).isNull()) {
      return null;
    }
    long numerator = record.get(vacant).asLong();
    long denominator = numerator + record.get(occupied).asLong() + record.get(pending).asLong();
    return denominator == 0 ? null : Double.valueOf(100.0 * numerator / denominator);
  }

  private static String text(JsonNode row, String field) {
    JsonNode v = row.get(field);
    if (v == null || v.isNull()) {
      throw new IllegalStateException("B25004: row without '" + field + "'");
    }
    return v.asText();
  }

  private static Long value(JsonNode row, String variable) {
    JsonNode v = row.get(variable);
    if (v == null) {
      throw new IllegalStateException("B25004: response lacks variable " + variable);
    }
    if (v.isNull()) {
      return null;
    }
    long n = Long.parseLong(v.asText());
    return n < 0 ? null : Long.valueOf(n);
  }
}
