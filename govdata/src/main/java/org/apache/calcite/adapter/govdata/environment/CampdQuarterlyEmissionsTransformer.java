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
package org.apache.calcite.adapter.govdata.environment;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseText;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;

/**
 * Maps the EPA CAMPD streaming-services {@code emissions/apportioned/quarterly} response
 * (a JSON array, one object per unit and quarter) to snake_case rows for
 * {@code campd_facility_emissions_quarterly}. Mass values are short tons; load is MWh and
 * heat input is mmBtu, as published by CAMPD.
 */
public class CampdQuarterlyEmissionsTransformer implements ResponseTransformer {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Override public String transform(String response, RequestContext context) {
    try {
      JsonNode in = MAPPER.readTree(response);
      if (!in.isArray()) {
        throw new IOException("expected a JSON array, got: "
            + ResponseText.printable(response.substring(0, Math.min(200, response.length()))));
      }
      ArrayNode out = MAPPER.createArrayNode();
      for (JsonNode r : in) {
        ObjectNode o = MAPPER.createObjectNode();
        o.put("year", r.path("year").asInt());
        o.put("quarter", r.path("quarter").asInt());
        o.put("facility_id", r.path("facilityId").asInt());
        o.put("unit_id", r.path("unitId").asText());
        o.put("facility_name", r.path("facilityName").asText());
        o.put("state", r.path("stateCode").asText());
        copy(r, "primaryFuelInfo", o, "primary_fuel");
        copy(r, "secondaryFuelInfo", o, "secondary_fuel");
        copy(r, "unitType", o, "unit_type");
        copy(r, "so2ControlInfo", o, "so2_controls");
        copy(r, "noxControlInfo", o, "nox_controls");
        copy(r, "programCodeInfo", o, "programs");
        copy(r, "countOpTime", o, "operating_hours_count");
        copy(r, "sumOpTime", o, "operating_hours");
        copy(r, "grossLoad", o, "gross_load_mwh");
        copy(r, "so2Mass", o, "so2_tons");
        copy(r, "noxMass", o, "nox_tons");
        copy(r, "co2Mass", o, "co2_tons");
        copy(r, "heatInput", o, "heat_input_mmbtu");
        out.add(o);
      }
      return MAPPER.writeValueAsString(out);
    } catch (IOException e) {
      throw new RuntimeException("campd_facility_emissions_quarterly transform failed: "
          + e.getMessage(), e);
    }
  }

  private static void copy(JsonNode src, String from, ObjectNode dst, String to) {
    JsonNode v = src.path(from);
    if (v.isNull() || v.isMissingNode()) {
      dst.putNull(to);
    } else {
      dst.set(to, v);
    }
  }
}
