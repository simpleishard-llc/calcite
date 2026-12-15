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
 * Streaming transformer for {@code disasters.fema_nri_earthquake_by_county} — FEMA National Risk
 * Index (NRI) county-level earthquake hazard, exposure, and expected-annual-loss data.
 *
 * <p>Hosted on FEMA's own ArcGIS Online tenant ({@code services.arcgis.com/XG15cJAlne2vxtgt}) as
 * the {@code National_Risk_Index_Counties} FeatureServer layer — the canonical {@code
 * hazards.fema.gov/nri} URLs 301-redirect to a landing page, not a data endpoint (confirmed live
 * 2026-09-11). Same "individually/agency-hosted ArcGIS mirror, not the .fema.gov domain itself"
 * pattern already accepted for {@code housing.opportunity_zones} — re-verify the item id if this
 * ever 404s.
 *
 * <p>The layer carries all 18 NRI hazard types (~367 fields); this transformer selects only the
 * overall composite risk/loss fields plus the full {@code ERQK_*} (earthquake) block via
 * {@code outFields}, matching what ops#191 asked for. The other 17 hazard blocks (wildfire,
 * hurricane, flood, etc.) are real fields on the same layer, not ingested here — a follow-on
 * sourcing item, not a gap in this table.
 *
 * <p>Paging is in {@link AbstractFemaNriTransformer}.
 */
public class FemaNriEarthquakeByCountyTransformer extends AbstractFemaNriTransformer {

  @Override protected Map<String, Object> mapAttributes(JsonNode attrs) {
    String stcofips = text(attrs, "STCOFIPS");
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("county_fips", stcofips);
    row.put("state_fips", stcofips != null && stcofips.length() == 5
        ? stcofips.substring(0, 2) : null);
    row.put("state_name", text(attrs, "STATE"));
    row.put("state_abbr", text(attrs, "STATEABBRV"));
    row.put("county_name", text(attrs, "COUNTY"));
    row.put("population", intg(attrs.path("POPULATION")));
    row.put("building_value_usd", dbl(attrs.path("BUILDVALUE")));
    row.put("agriculture_value_usd", dbl(attrs.path("AGRIVALUE")));
    row.put("area_sq_mi", dbl(attrs.path("AREA")));
    row.put("risk_score", dbl(attrs.path("RISK_SCORE")));
    row.put("risk_rating", text(attrs, "RISK_RATNG"));
    row.put("risk_state_pctl", dbl(attrs.path("RISK_SPCTL")));
    row.put("eal_score", dbl(attrs.path("EAL_SCORE")));
    row.put("eal_rating", text(attrs, "EAL_RATNG"));
    row.put("earthquake_events", dbl(attrs.path("ERQK_EVNTS")));
    row.put("earthquake_annualized_frequency", dbl(attrs.path("ERQK_AFREQ")));
    row.put("earthquake_exposure_building_value", dbl(attrs.path("ERQK_EXPB")));
    row.put("earthquake_exposure_population", dbl(attrs.path("ERQK_EXPP")));
    row.put("earthquake_exposure_population_equivalence", dbl(attrs.path("ERQK_EXPPE")));
    row.put("earthquake_exposure_total", dbl(attrs.path("ERQK_EXPT")));
    row.put("earthquake_historic_loss_ratio_buildings", dbl(attrs.path("ERQK_HLRB")));
    row.put("earthquake_historic_loss_ratio_population", dbl(attrs.path("ERQK_HLRP")));
    row.put("earthquake_historic_loss_ratio_rating", text(attrs, "ERQK_HLRR"));
    row.put("earthquake_eal_building_value", dbl(attrs.path("ERQK_EALB")));
    row.put("earthquake_eal_population", dbl(attrs.path("ERQK_EALP")));
    row.put("earthquake_eal_population_equivalence", dbl(attrs.path("ERQK_EALPE")));
    row.put("earthquake_eal_total", dbl(attrs.path("ERQK_EALT")));
    row.put("earthquake_eal_score", dbl(attrs.path("ERQK_EALS")));
    row.put("earthquake_eal_rating", text(attrs, "ERQK_EALR"));
    row.put("earthquake_risk_score", dbl(attrs.path("ERQK_RISKS")));
    row.put("earthquake_risk_rating", text(attrs, "ERQK_RISKR"));
    return row;
  }
}
