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

/**
 * Maps New Orleans Open Data "Electronic Police Report" responses (one Socrata resource per
 * year, data.nola.gov) into {@code nopd_police_reports} rows. Every resource carries the same
 * report-level fields; later years add offender and victim fields (for example
 * {@code offender_age}, {@code offenderid}, {@code report_type}), so the row is the union and
 * a field a given year does not publish is null. Values are copied as the source publishes
 * them; only {@code year} and {@code occurred_date} are derived from
 * {@code occurred_date_time}, and {@code dataset_id} records the resource.
 */
public class NopdPoliceReportsTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String[] PASS_THROUGH = {
      "item_number", "district", "location", "disposition", "signal_type", "signal_description",
      "charge_code", "charge_description", "offender_number", "offenderid", "offenderstatus",
      "offender_race", "offender_gender", "offender_age", "victim_number", "persontype",
      "victim_race", "victim_gender", "victim_age", "victim_fatal_status", "report_type"
  };

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      return "[]";
    }
    String datasetId = context.getDimensionValues().get("epr_dataset");
    try {
      JsonNode root = MAPPER.readTree(response);
      // A live page is a bare array; a raw-cache hit is the merged {"results":[...]} envelope.
      JsonNode records = root.isObject() && root.has("results") ? root.get("results") : root;
      if (!records.isArray()) {
        throw new IllegalStateException("NOPD response is not a JSON array for " + datasetId);
      }
      ArrayNode out = MAPPER.createArrayNode();
      for (JsonNode rec : records) {
        String occurred = text(rec, "occurred_date_time");
        if (occurred == null || occurred.length() < 10) {
          throw new IllegalStateException("NOPD record without occurred_date_time in "
              + datasetId + ": item_number=" + text(rec, "item_number"));
        }
        ObjectNode row = MAPPER.createObjectNode();
        row.put("dataset_id", datasetId);
        row.put("year", Integer.parseInt(occurred.substring(0, 4)));
        row.put("occurred_date", occurred.substring(0, 10));
        row.put("occurred_date_time", occurred.replace(' ', 'T'));
        for (String f : PASS_THROUGH) {
          String v = text(rec, f);
          if (v == null) {
            row.putNull(f);
          } else {
            row.put(f, v);
          }
        }
        out.add(row);
      }
      return MAPPER.writeValueAsString(out);
    } catch (Exception e) {
      throw new RuntimeException("NopdPoliceReportsTransformer transform failed: "
          + e.getMessage(), e);
    }
  }

  private static String text(JsonNode rec, String field) {
    JsonNode v = rec.path(field);
    return v.isMissingNode() || v.isNull() ? null : v.asText();
  }
}
