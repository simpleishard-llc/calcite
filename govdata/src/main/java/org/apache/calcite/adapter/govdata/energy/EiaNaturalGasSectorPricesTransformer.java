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
package org.apache.calcite.adapter.govdata.energy;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Transforms EIA API v2 {@code natural-gas/pri/sum} rows (natural gas prices by state and
 * consumer sector) into one tall table. The {@code frequency} dimension is {@code monthly} or
 * {@code annual}; the {@code process} code gives the sector and whether the value is a price
 * ($/Mcf) or the percent of the sector's deliveries that the price covers.
 */
public class EiaNaturalGasSectorPricesTransformer extends EiaV2Transformer
    implements ResponseTransformer {

  @Override
  public String transform(String response, RequestContext context) {
    String frequency = context.getDimensionValues().get("frequency");
    if (!"monthly".equals(frequency) && !"annual".equals(frequency)) {
      throw new IllegalStateException("EIA Natural Gas Sector Prices: frequency dimension must "
          + "be monthly or annual, got " + frequency + " for " + context.getUrl());
    }

    try {
      JsonNode data = extractDataArray(response);
      ArrayNode result = MAPPER.createArrayNode();

      for (JsonNode row : data) {
        String period = required(row, "period");
        String area = required(row, "duoarea");
        String process = required(row, "process");
        String units = required(row, "units");
        boolean percent = "%".equals(units);
        if (!percent && !"$/MCF".equals(units)) {
          throw new IllegalStateException("EIA Natural Gas Sector Prices: unknown units " + units);
        }
        Double value = getDouble(row, "value");

        ObjectNode out = MAPPER.createObjectNode();
        out.put("frequency", frequency);
        out.put("period", period);
        out.put("year", parseYear(period));
        out.put("month", parseMonth(period));
        out.put("eia_area_code", area);
        String state = stateAbbr(area);
        out.put("geo_level", state == null ? "national" : "state");
        out.put("state_abbr", state);
        out.put("area_name", getString(row, "area-name"));
        out.put("sector", sector(process));
        out.put("process_code", process);
        out.put("process_name", getString(row, "process-name"));
        out.put("measure", percent ? "percent_of_deliveries" : "price");
        out.put("price_dollars_per_mcf", percent ? null : value);
        out.put("percent_of_deliveries", percent ? value : null);
        out.put("series_id", required(row, "series"));
        out.put("series_description", getString(row, "series-description"));
        out.put("units", units);
        result.add(out);
      }

      LOGGER.debug("EIA Natural Gas Sector Prices ({}): transformed {} records",
          frequency, result.size());
      return result.toString();

    } catch (Exception e) {
      throw new RuntimeException("EIA Natural Gas Sector Prices: failed to parse response for "
          + context.getUrl(), e);
    }
  }

  private String required(JsonNode row, String key) {
    String value = getString(row, key);
    if (value == null) {
      throw new IllegalStateException("EIA Natural Gas Sector Prices: row without " + key
          + ": " + row);
    }
    return value;
  }

  /**
   * Returns the state code for an {@code S<ST>} duoarea ({@code S<ST>-Z00} on state import and
   * export price series), or null for the U.S. totals.
   */
  static String stateAbbr(String area) {
    if ("NUS".equals(area) || "NUS-Z00".equals(area)) {
      return null;
    }
    if (area.matches("S[A-Z]{2}(-Z00)?")) {
      return area.substring(1, 3);
    }
    throw new IllegalStateException("EIA Natural Gas Sector Prices: unknown duoarea " + area);
  }

  /**
   * Maps an EIA process code to a sector. The percent codes follow the series descriptions:
   * VRX covers residential deliveries and VFC commercial ones, whatever their process names say.
   */
  static String sector(String process) {
    switch (process) {
    case "PRS": case "VRX":
      return "residential";
    case "PCS": case "VFC":
      return "commercial";
    case "PIN": case "VFA":
      return "industrial";
    case "PEU":
      return "electric_power";
    case "PG1":
      return "citygate";
    case "PDV":
      return "vehicle_fuel";
    case "PGP":
      return "pipeline_fuel";
    case "FWA":
      return "wellhead";
    case "PM0": case "PRP": case "PML":
      return "import";
    case "PEX": case "PNP": case "PNG":
      return "export";
    default:
      throw new IllegalStateException("EIA Natural Gas Sector Prices: unknown process "
          + process);
    }
  }
}
