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

import org.apache.calcite.adapter.file.etl.RowContext;
import org.apache.calcite.adapter.file.etl.RowTransformer;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps a streamed row from the EPA AirData annual-summary bulk CSV
 * ({@code annual_conc_by_monitor_<year>.zip}) into the {@code air_toxics_annual} table,
 * keeping only the ambient hazardous-air-pollutant parameters
 * ({@link EpaAirDataSupport#HAP_PARAMS}) for the 50 states + DC at monitor grain.
 * {@link EpaAirDataAnnualTransformer} handles the criteria pollutants from the same file.
 */
public class EpaAirToxicsAnnualTransformer implements RowTransformer {

  @Override public List<Map<String, Object>> transform(Map<String, Object> row, RowContext context) {
    Map<String, String> n = EpaAirDataSupport.normalize(row);

    String stateFips = EpaAirDataSupport.padFips(n.get("statecode"), 2);
    String paramCode = n.get("parametercode");
    if (stateFips == null || !EpaAirDataSupport.US_STATE_FIPS.contains(stateFips)
        || paramCode == null || !EpaAirDataSupport.HAP_PARAMS.contains(paramCode.trim())) {
      return Collections.emptyList();
    }
    String countyCode = EpaAirDataSupport.padFips(n.get("countycode"), 3);

    Map<String, Object> out = new LinkedHashMap<String, Object>();
    out.put("state_fips", stateFips);
    out.put("county_fips", countyCode == null ? null : stateFips + countyCode);
    out.put("site_number", EpaAirDataSupport.padFips(n.get("sitenum"), 4));
    out.put("poc", EpaAirDataSupport.parseInt(n.get("poc")));
    out.put("parameter_code", paramCode.trim());
    out.put("parameter_name", n.get("parametername"));
    out.put("year", EpaAirDataSupport.parseInt(n.get("year")));
    out.put("sample_duration", n.get("sampleduration"));
    out.put("event_type", n.get("eventtype"));
    out.put("method_name", n.get("methodname"));
    out.put("units", n.get("unitsofmeasure"));
    out.put("arithmetic_mean", EpaAirDataSupport.parseDouble(n.get("arithmeticmean")));
    out.put("first_max_value", EpaAirDataSupport.parseDouble(n.get("1stmaxvalue")));
    out.put("observation_count", EpaAirDataSupport.parseInt(n.get("observationcount")));
    out.put("valid_day_count", EpaAirDataSupport.parseInt(n.get("validdaycount")));
    out.put("num_obs_below_mdl", EpaAirDataSupport.parseInt(n.get("numobsbelowmdl")));
    out.put("latitude", EpaAirDataSupport.parseDouble(n.get("latitude")));
    out.put("longitude", EpaAirDataSupport.parseDouble(n.get("longitude")));
    return Collections.<Map<String, Object>>singletonList(out);
  }
}
