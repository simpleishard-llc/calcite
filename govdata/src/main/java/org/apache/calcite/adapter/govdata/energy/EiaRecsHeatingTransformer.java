/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.adapter.govdata.energy;

import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregates the EIA RECS 2020 public-use microdata CSV into weighted household counts by
 * geography, housing type, main space heating equipment, main space heating fuel and air
 * conditioning type. Each respondent row carries {@code NWEIGHT}, the number of U.S. households
 * it represents; the output sums it per combination.
 *
 * <p>Code labels come from the "2020 RECS Variable and Response Codebook" (public file v7). An
 * unrecognised code fails the load instead of being mapped to a default, so a codebook change
 * surfaces rather than shipping mislabelled rows.
 */
public class EiaRecsHeatingTransformer implements StreamingResponseTransformer {

  static final int SURVEY_YEAR = 2020;

  private static final Map<String, String> EQUIPMENT = new HashMap<String, String>();
  private static final Map<String, String> FUEL = new HashMap<String, String>();
  private static final Map<String, String> AC = new HashMap<String, String>();
  private static final Map<String, String> HOUSING = new HashMap<String, String>();

  static {
    EQUIPMENT.put("2", "Steam or hot water system with radiators or pipes");
    EQUIPMENT.put("3", "Central furnace");
    EQUIPMENT.put("4", "Central heat pump");
    EQUIPMENT.put("5", "Built-in electric units (wall, ceiling, baseboard or floor)");
    EQUIPMENT.put("7", "Built-in room heater burning gas or oil");
    EQUIPMENT.put("8", "Wood or pellet stove");
    EQUIPMENT.put("10", "Portable electric heaters");
    EQUIPMENT.put("13", "Ductless heat pump (mini-split)");
    EQUIPMENT.put("99", "Other");
    EQUIPMENT.put("-2", "No space heating equipment");
    FUEL.put("1", "Natural gas");
    FUEL.put("2", "Propane");
    FUEL.put("3", "Fuel oil");
    FUEL.put("5", "Electricity");
    FUEL.put("7", "Wood or pellets");
    FUEL.put("99", "Other");
    FUEL.put("-2", "No space heating fuel");
    AC.put("1", "Central air conditioner (includes central heat pump)");
    AC.put("3", "Ductless heat pump (mini-split)");
    AC.put("4", "Window or wall air conditioner");
    AC.put("5", "Portable air conditioner");
    AC.put("6", "Evaporative or swamp cooler");
    AC.put("-2", "No air conditioning");
    HOUSING.put("1", "Mobile home");
    HOUSING.put("2", "Single-family detached");
    HOUSING.put("3", "Single-family attached");
    HOUSING.put("4", "Apartment in building with 2 to 4 units");
    HOUSING.put("5", "Apartment in building with 5 or more units");
  }

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    HttpURLConnection conn =
        (HttpURLConnection) URI.create(context.getUrl()).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(300000);
    conn.setInstanceFollowRedirects(true);
    NetworkOutageWait.connect(conn);
    int code = conn.getResponseCode();
    if (code < 200 || code >= 300) {
      throw new IOException("EIA RECS download HTTP " + code + ": " + context.getUrl());
    }
    BufferedReader reader = new BufferedReader(
        new InputStreamReader(CompleteBody.of(conn), StandardCharsets.UTF_8));
    try {
      return aggregate(reader).iterator();
    } finally {
      reader.close();
    }
  }

  /** Package-visible for unit tests: sums NWEIGHT per output combination. */
  static List<Map<String, Object>> aggregate(BufferedReader reader) throws IOException {
    String headerLine = reader.readLine();
    if (headerLine == null) {
      throw new IOException("EIA RECS file is empty");
    }
    Map<String, Integer> idx = new HashMap<String, Integer>();
    String[] header = headerLine.split(",", -1);
    for (int i = 0; i < header.length; i++) {
      idx.put(header[i].trim(), i);
    }
    String[] required = {"REGIONC", "DIVISION", "STATE_FIPS", "state_postal", "state_name",
        "TYPEHUQ", "EQUIPM", "FUELHEAT", "AIRCOND", "ACEQUIPM_PUB", "NWEIGHT"};
    for (String r : required) {
      if (!idx.containsKey(r)) {
        throw new IOException("EIA RECS file has no column " + r + "; codebook changed?");
      }
    }
    Map<String, Map<String, Object>> groups = new LinkedHashMap<String, Map<String, Object>>();
    String line;
    while ((line = reader.readLine()) != null) {
      if (line.isEmpty()) {
        continue;
      }
      String[] f = line.split(",", -1);
      String equip = label(EQUIPMENT, f[idx.get("EQUIPM")], "EQUIPM");
      String fuel = label(FUEL, f[idx.get("FUELHEAT")], "FUELHEAT");
      String housing = label(HOUSING, f[idx.get("TYPEHUQ")], "TYPEHUQ");
      String ac = "0".equals(f[idx.get("AIRCOND")].trim())
          ? AC.get("-2") : label(AC, f[idx.get("ACEQUIPM_PUB")], "ACEQUIPM_PUB");
      String region = f[idx.get("REGIONC")].trim();
      String division = f[idx.get("DIVISION")].trim();
      String stateFips = f[idx.get("STATE_FIPS")].trim();
      String statePostal = f[idx.get("state_postal")].trim();
      String stateName = f[idx.get("state_name")].trim();
      double weight = Double.parseDouble(f[idx.get("NWEIGHT")].trim());
      String key = region + "|" + division + "|" + stateFips + "|" + housing + "|" + equip
          + "|" + fuel + "|" + ac;
      Map<String, Object> row = groups.get(key);
      if (row == null) {
        row = new LinkedHashMap<String, Object>();
        row.put("year", SURVEY_YEAR);
        row.put("survey_year", SURVEY_YEAR);
        row.put("census_region", region);
        row.put("census_division", division);
        row.put("state_fips", stateFips);
        row.put("state_abbr", statePostal);
        row.put("state_name", stateName);
        row.put("housing_unit_type", housing);
        row.put("main_heating_equipment", equip);
        row.put("main_heating_fuel", fuel);
        row.put("air_conditioning_type", ac);
        row.put("households", 0.0d);
        row.put("sample_units", 0);
        groups.put(key, row);
      }
      row.put("households", (Double) row.get("households") + weight);
      row.put("sample_units", (Integer) row.get("sample_units") + 1);
    }
    return new ArrayList<Map<String, Object>>(groups.values());
  }

  private static String label(Map<String, String> map, String code, String variable)
      throws IOException {
    String v = map.get(code.trim());
    if (v == null) {
      throw new IOException("EIA RECS " + variable + " code '" + code
          + "' is not in the 2020 codebook mapping");
    }
    return v;
  }
}
