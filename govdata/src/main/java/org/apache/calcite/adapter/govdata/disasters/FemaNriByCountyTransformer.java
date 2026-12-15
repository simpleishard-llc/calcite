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

import com.fasterxml.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Streaming transformer for {@code disasters.fema_nri_by_county}: FEMA National Risk Index (NRI)
 * composite county table. One row per county with the overall risk score/rating, expected annual
 * loss (EAL), social vulnerability, community resilience, and for each of the 18 NRI hazards the
 * hazard-type risk value/score/rating and EAL total/score/rating. Paging and the source layer are
 * described in {@link AbstractFemaNriTransformer}; the layer's {@code NRI_VER} field is carried
 * as {@code nri_version}.
 */
public class FemaNriByCountyTransformer extends AbstractFemaNriTransformer {

  /** NRI hazard field prefix and output column prefix, in column order. */
  static final String[][] HAZARDS = {
        {"AVLN", "avalanche"},
        {"CFLD", "coastal_flooding"},
        {"CWAV", "cold_wave"},
        {"DRGT", "drought"},
        {"ERQK", "earthquake"},
        {"HAIL", "hail"},
        {"HWAV", "heat_wave"},
        {"HRCN", "hurricane"},
        {"ISTM", "ice_storm"},
        {"LNDS", "landslide"},
        {"LTNG", "lightning"},
        {"IFLD", "riverine_flooding"},
        {"SWND", "strong_wind"},
        {"TRND", "tornado"},
        {"TSUN", "tsunami"},
        {"VLCN", "volcanic_activity"},
        {"WFIR", "wildfire"},
        {"WNTW", "winter_weather"},
  };

  @Override protected Map<String, Object> mapAttributes(JsonNode attrs) {
    String stcofips = text(attrs, "STCOFIPS");
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("county_fips", stcofips);
    row.put("state_fips", stcofips != null && stcofips.length() == 5
        ? stcofips.substring(0, 2) : null);
    row.put("state_name", text(attrs, "STATE"));
    row.put("state_abbr", text(attrs, "STATEABBRV"));
    row.put("county_name", text(attrs, "COUNTY"));
    row.put("nri_version", text(attrs, "NRI_VER"));
    row.put("population", intg(attrs.path("POPULATION")));
    row.put("building_value_usd", dbl(attrs.path("BUILDVALUE")));
    row.put("agriculture_value_usd", dbl(attrs.path("AGRIVALUE")));
    row.put("area_sq_mi", dbl(attrs.path("AREA")));
    row.put("risk_value", dbl(attrs.path("RISK_VALUE")));
    row.put("risk_score", dbl(attrs.path("RISK_SCORE")));
    row.put("risk_rating", text(attrs, "RISK_RATNG"));
    row.put("risk_state_pctl", dbl(attrs.path("RISK_SPCTL")));
    row.put("eal_total", dbl(attrs.path("EAL_VALT")));
    row.put("eal_buildings", dbl(attrs.path("EAL_VALB")));
    row.put("eal_population", dbl(attrs.path("EAL_VALP")));
    row.put("eal_agriculture", dbl(attrs.path("EAL_VALA")));
    row.put("eal_score", dbl(attrs.path("EAL_SCORE")));
    row.put("eal_rating", text(attrs, "EAL_RATNG"));
    row.put("eal_state_pctl", dbl(attrs.path("EAL_SPCTL")));
    row.put("social_vulnerability_score", dbl(attrs.path("SOVI_SCORE")));
    row.put("social_vulnerability_rating", text(attrs, "SOVI_RATNG"));
    row.put("social_vulnerability_state_pctl", dbl(attrs.path("SOVI_SPCTL")));
    row.put("community_resilience_score", dbl(attrs.path("RESL_SCORE")));
    row.put("community_resilience_rating", text(attrs, "RESL_RATNG"));
    row.put("community_resilience_state_pctl", dbl(attrs.path("RESL_SPCTL")));
    row.put("community_resilience_value", dbl(attrs.path("RESL_VALUE")));
    row.put("community_risk_factor", dbl(attrs.path("CRF_VALUE")));
    for (String[] h : HAZARDS) {
      String c = h[0];
      String n = h[1];
      row.put(n + "_risk_value", dbl(attrs.path(c + "_RISKV")));
      row.put(n + "_risk_score", dbl(attrs.path(c + "_RISKS")));
      row.put(n + "_risk_rating", text(attrs, c + "_RISKR"));
      row.put(n + "_eal_total", dbl(attrs.path(c + "_EALT")));
      row.put(n + "_eal_score", dbl(attrs.path(c + "_EALS")));
      row.put(n + "_eal_rating", text(attrs, c + "_EALR"));
    }
    return row;
  }
}
