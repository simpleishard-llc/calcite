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

/** NCEI 1991-2020 daily normals: one row per station per calendar day (366 with Feb 29). */
public class NceiNormalsDailyTransformer extends NceiNormalsTransformer {

  @Override int stationBatch() {
    return 20;
  }

  @Override String accessDirectoryUrl() {
    return "https://www.ncei.noaa.gov/data/normals-daily/1991-2020/access/";
  }

  @Override Map<String, Object> toRow(JsonNode r, String stateFips) throws IOException {
    JsonNode station = r.get("STATION");
    JsonNode date = r.get("DATE");
    if (station == null || date == null || date.asText().length() != 5) {
      throw new IOException("NCEI daily normals record without STATION or MM-DD DATE: " + r);
    }
    String mmdd = date.asText();
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("station_id", station.asText());
    row.put("state_fips", stateFips);
    row.put("normals_period", NORMALS_PERIOD);
    row.put("month", Integer.valueOf(Integer.parseInt(mmdd.substring(0, 2))));
    row.put("day", Integer.valueOf(Integer.parseInt(mmdd.substring(3, 5))));
    row.put("normal_tmax_c", fahrenheitToCelsius(number(r, "DLY-TMAX-NORMAL")));
    row.put("normal_tmin_c", fahrenheitToCelsius(number(r, "DLY-TMIN-NORMAL")));
    row.put("normal_tavg_c", fahrenheitToCelsius(number(r, "DLY-TAVG-NORMAL")));
    row.put("mtd_prcp_mm", inchesToMm(number(r, "MTD-PRCP-NORMAL")));
    row.put("mtd_snow_mm", inchesToMm(number(r, "MTD-SNOW-NORMAL")));
    row.put("ytd_prcp_mm", inchesToMm(number(r, "YTD-PRCP-NORMAL")));
    row.put("ytd_snow_mm", inchesToMm(number(r, "YTD-SNOW-NORMAL")));
    return row;
  }
}
