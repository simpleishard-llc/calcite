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
package org.apache.calcite.adapter.govdata.disasters;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseText;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Flattens one page of the Wildland Fire Lessons Learned Center incident review ArcGIS layer into
 * {@code wildland_fire_incident_reviews} rows, one row per feature (offset pagination relies on
 * that to detect the last page). Absent source values stay null.
 */
public class LlcIncidentReviewTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Output column, source attribute. */
  private static final String[][] TEXT_FIELDS = {
    {"review_id", "globalid"}, {"incident_name", "IncidentName"},
    {"review_title", "LLIncidentName"}, {"state_name", "State"},
    {"geographic_area", "GACC"}, {"event_kind", "EventKind"},
    {"fire_category", "FireCategory"}, {"fire_phase", "WildlandFirePhase"},
    {"primary_classification", "SymbologyName"}, {"entrapment_type", "EntrapmentType"},
    {"burn_injury", "BurnInjury"}, {"unit_involvement", "UnitInvolvement"},
    {"summary", "Snipit1"}, {"review_url", "Link1"}
  };

  /** Flag column, token in the comma-separated {@code EntrapmentType} value. */
  private static final String[][] ENTRAPMENT_FLAGS = {
    {"escape_route_compromised", "Escape_Route_Compromised"},
    {"safety_zone_utilized", "Safety_Zone_Utilized"},
    {"shelter_deployed", "Shelter_Deployment"},
    {"shelter_in_place", "Shelter_in_Place"},
    {"shelter_in_vehicle", "Shelter_in_Vehicle"}
  };

  /**
   * Output agency prefix, then the source attribute prefixes it sums. The source's International
   * counts are not carried: no record has ever filled them.
   */
  private static final String[][] AGENCIES = {
    {"usfs", "FS"}, {"blm", "BLM"}, {"bia", "BIA"}, {"nps", "NPS"}, {"fws", "FWS"},
    {"other_federal", "BOR", "DOD", "FAA", "FEMA", "OtherFed", "UnknownFED"},
    {"state", "State"}, {"county_local", "CountyLocal"}, {"tribal", "Tribal"},
    {"non_government", "NonGovern"},
    {"unknown_agency", "Unknown", "NotApplicable"}
  };

  @Override public String transform(String response, RequestContext context) {
    JsonNode root;
    try {
      root = MAPPER.readTree(response);
    } catch (java.io.IOException e) {
      throw new RuntimeException("LLC incident reviews: response is not JSON: " + e.getMessage(), e);
    }
    JsonNode features = root.path("features");
    if (!features.isArray()) {
      throw new RuntimeException("LLC incident reviews: no 'features' array in response: "
          + ResponseText.printable(response.substring(0, Math.min(200, response.length()))));
    }
    ArrayNode out = MAPPER.createArrayNode();
    for (JsonNode feature : features) {
      out.add(toRow(feature.path("attributes")));
    }
    return out.toString();
  }

  private static ObjectNode toRow(JsonNode a) {
    ObjectNode row = MAPPER.createObjectNode();
    for (String[] field : TEXT_FIELDS) {
      String value = a.path(field[1]).asText("").trim();
      if (a.path(field[1]).isNull() || value.isEmpty()) {
        row.putNull(field[0]);
      } else {
        row.put(field[0], value);
      }
    }
    JsonNode date = a.path("incidentdate");
    if (date.isNumber()) {
      row.put("incident_date",
          Instant.ofEpochMilli(date.asLong()).atZone(ZoneOffset.UTC).toLocalDate().toString());
    } else {
      row.putNull("incident_date");
    }
    String year = a.path("Year").asText("");
    if (a.path("Year").isNull() || year.isEmpty()) {
      row.putNull("incident_year");
    } else {
      row.put("incident_year", Integer.parseInt(year));
    }
    String classification = row.path("primary_classification").asText("");
    row.put("is_entrapment_classified", "Entrapment/Burnover".equals(classification));
    String types = "," + a.path("EntrapmentType").asText("") + ",";
    for (String[] flag : ENTRAPMENT_FLAGS) {
      row.put(flag[0], types.contains("," + flag[1] + ","));
    }
    putSum(row, "fatality_count", a, "FatalityCount");
    putSum(row, "injury_count", a, "InjuryCount");
    for (String[] agency : AGENCIES) {
      String[] fatalities = new String[agency.length - 1];
      String[] injuries = new String[agency.length - 1];
      for (int i = 1; i < agency.length; i++) {
        fatalities[i - 1] = agency[i] + "FatalityCount";
        injuries[i - 1] = agency[i] + "InjuryCount";
      }
      putSum(row, agency[0] + "_fatalities", a, fatalities);
      putSum(row, agency[0] + "_injuries", a, injuries);
    }
    return row;
  }

  /** Sum of the attributes that carry a number; null when none does. */
  private static void putSum(ObjectNode row, String name, JsonNode a, String... attributes) {
    int sum = 0;
    boolean reported = false;
    for (String attribute : attributes) {
      JsonNode v = a.path(attribute);
      if (v.isNumber()) {
        sum += v.asInt();
        reported = true;
      }
    }
    if (reported) {
      row.put(name, sum);
    } else {
      row.putNull(name);
    }
  }
}
