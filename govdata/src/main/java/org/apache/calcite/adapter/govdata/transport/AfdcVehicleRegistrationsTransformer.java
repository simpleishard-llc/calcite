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
package org.apache.calcite.adapter.govdata.transport;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Parses the DOE Alternative Fuels Data Center "Vehicle Registration Counts by State" page
 * ({@code afdc.energy.gov/vehicle-registration?year=YYYY}) into one row per state and fuel type.
 *
 * <p>The page holds a single table: one row per state (50 states and DC), one column per fuel
 * type, and a "United States" footer. The footer is not emitted. A year the site has not published
 * answers HTTP 404, so it never reaches this transformer.
 *
 * <p>The column headings and the year in the table caption are checked, so a layout change fails
 * the load instead of filing counts under the wrong fuel or year.
 */
public class AfdcVehicleRegistrationsTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  /** Column headings after "State", in page order, paired with the fuel_type each one fills. */
  private static final String[][] FUELS = {
      {"Electric (EV)", "battery_electric"},
      {"Plug-In Hybrid Electric (PHEV)", "plug_in_hybrid_electric"},
      {"Hybrid Electric (HEV)", "hybrid_electric"},
      {"Biodiesel", "biodiesel"},
      {"Ethanol/Flex (E85)", "ethanol_flex_e85"},
      {"Compressed Natural Gas (CNG)", "compressed_natural_gas"},
      {"Propane", "propane"},
      {"Hydrogen", "hydrogen"},
      {"Methanol", "methanol"},
      {"Gasoline", "gasoline"},
      {"Diesel", "diesel"},
      {"Unknown Fuel", "unknown"},
  };

  private static final Map<String, String> STATE_ABBR = buildStateAbbr();

  @Override public String transform(String response, RequestContext context) {
    String year = context.getDimensionValues().get("effective_year");
    if (year == null) {
      throw new IllegalStateException("AFDC registrations: no 'effective_year' in request");
    }
    Document doc = Jsoup.parse(response);
    Element table = doc.selectFirst("table#vehicle_registration");
    if (table == null) {
      throw new IllegalStateException("AFDC registrations: no registration table at "
          + context.getUrl());
    }
    Element caption = table.selectFirst("caption");
    if (caption == null || !caption.text().startsWith(year + " ")) {
      throw new IllegalStateException("AFDC registrations: table caption '"
          + (caption == null ? "" : caption.text()) + "' is not for year " + year);
    }
    checkHeadings(table.select("thead th"));

    ArrayNode out = MAPPER.createArrayNode();
    int states = 0;
    for (Element tr : table.select("tbody tr")) {
      Elements cells = tr.select("td");
      if (cells.size() != FUELS.length + 1) {
        throw new IllegalStateException("AFDC registrations: " + cells.size()
            + " cells in row '" + tr.text() + "' for year " + year);
      }
      String stateName = cells.get(0).text().trim();
      String key = stateName.toUpperCase(Locale.ROOT);
      String fips = FhwaVehicleRegistrationsTransformer.STATE_FIPS.get(key);
      String abbr = STATE_ABBR.get(key);
      if (fips == null || abbr == null) {
        throw new IllegalStateException("AFDC registrations: unknown state '" + stateName + "'");
      }
      states++;
      for (int i = 0; i < FUELS.length; i++) {
        ObjectNode row = MAPPER.createObjectNode();
        row.put("state_fips", fips);
        row.put("state_abbr", abbr);
        row.put("state_name", stateName);
        row.put("fuel_type", FUELS[i][1]);
        row.put("registrations", Long.parseLong(cells.get(i + 1).text().trim().replace(",", "")));
        row.put("type", "vehicle_registrations_by_fuel");
        out.add(row);
      }
    }
    if (states != 51) {
      throw new IllegalStateException("AFDC registrations: expected 50 states and DC for year "
          + year + ", found " + states);
    }
    return out.toString();
  }

  private static void checkHeadings(Elements headings) {
    if (headings.size() != FUELS.length + 1) {
      throw new IllegalStateException("AFDC registrations: unexpected headings " + headings.text());
    }
    for (int i = 0; i < FUELS.length; i++) {
      if (!FUELS[i][0].equals(headings.get(i + 1).text().trim())) {
        throw new IllegalStateException("AFDC registrations: column " + (i + 1) + " is '"
            + headings.get(i + 1).text() + "', expected '" + FUELS[i][0] + "'");
      }
    }
  }

  private static Map<String, String> buildStateAbbr() {
    String[] pairs = {
        "Alabama", "AL", "Alaska", "AK", "Arizona", "AZ", "Arkansas", "AR", "California", "CA",
        "Colorado", "CO", "Connecticut", "CT", "Delaware", "DE", "District of Columbia", "DC",
        "Florida", "FL", "Georgia", "GA", "Hawaii", "HI", "Idaho", "ID", "Illinois", "IL",
        "Indiana", "IN", "Iowa", "IA", "Kansas", "KS", "Kentucky", "KY", "Louisiana", "LA",
        "Maine", "ME", "Maryland", "MD", "Massachusetts", "MA", "Michigan", "MI",
        "Minnesota", "MN", "Mississippi", "MS", "Missouri", "MO", "Montana", "MT",
        "Nebraska", "NE", "Nevada", "NV", "New Hampshire", "NH", "New Jersey", "NJ",
        "New Mexico", "NM", "New York", "NY", "North Carolina", "NC", "North Dakota", "ND",
        "Ohio", "OH", "Oklahoma", "OK", "Oregon", "OR", "Pennsylvania", "PA",
        "Rhode Island", "RI", "South Carolina", "SC", "South Dakota", "SD", "Tennessee", "TN",
        "Texas", "TX", "Utah", "UT", "Vermont", "VT", "Virginia", "VA", "Washington", "WA",
        "West Virginia", "WV", "Wisconsin", "WI", "Wyoming", "WY"};
    Map<String, String> m = new HashMap<String, String>();
    for (int i = 0; i < pairs.length; i += 2) {
      m.put(pairs[i].toUpperCase(Locale.ROOT), pairs[i + 1]);
    }
    return Collections.unmodifiableMap(m);
  }
}
