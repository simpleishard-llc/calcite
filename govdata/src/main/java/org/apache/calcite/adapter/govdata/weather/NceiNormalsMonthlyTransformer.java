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
package org.apache.calcite.adapter.govdata.weather;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** NCEI 1991-2020 monthly normals: one row per station per month. */
public class NceiNormalsMonthlyTransformer extends NceiNormalsTransformer {

  @Override int stationBatch() {
    return 100;
  }

  @Override String accessDirectoryUrl() {
    return "https://www.ncei.noaa.gov/data/normals-monthly/1991-2020/access/";
  }

  @Override Map<String, Object> toRow(JsonNode r, String stateFips) throws IOException {
    JsonNode station = r.get("STATION");
    JsonNode date = r.get("DATE");
    if (station == null || date == null) {
      throw new IOException("NCEI monthly normals record without STATION/DATE: " + r);
    }
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("station_id", station.asText());
    row.put("state_fips", stateFips);
    row.put("normals_period", NORMALS_PERIOD);
    row.put("month", Integer.valueOf(Integer.parseInt(date.asText().trim())));
    row.put("normal_tmax_c", fahrenheitToCelsius(number(r, "MLY-TMAX-NORMAL")));
    row.put("normal_tmin_c", fahrenheitToCelsius(number(r, "MLY-TMIN-NORMAL")));
    row.put("normal_tavg_c", fahrenheitToCelsius(number(r, "MLY-TAVG-NORMAL")));
    row.put("normal_prcp_mm", inchesToMm(number(r, "MLY-PRCP-NORMAL")));
    row.put("normal_snow_mm", inchesToMm(number(r, "MLY-SNOW-NORMAL")));
    row.put("tmax_stddev", fahrenheitDeltaToCelsius(number(r, "MLY-TMAX-STDDEV")));
    row.put("tmin_stddev", fahrenheitDeltaToCelsius(number(r, "MLY-TMIN-STDDEV")));
    row.put("heating_degree_days_f", number(r, "MLY-HTDD-NORMAL"));
    row.put("cooling_degree_days_f", number(r, "MLY-CLDD-NORMAL"));
    return row;
  }
}
