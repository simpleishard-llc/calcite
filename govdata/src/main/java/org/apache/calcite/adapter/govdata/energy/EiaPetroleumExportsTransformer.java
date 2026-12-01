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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transforms EIA API v2 {@code petroleum/move/expc} (exports by destination) monthly rows.
 * Each product and destination has two series, thousand barrels ({@code MBBL}) and thousand
 * barrels per day ({@code MBBL/D}); each goes to its own volume column.
 *
 * <p>EIA publishes the destination as an ISO3 code in {@code area-name}, with the literal
 * {@code NA} where it has none, so the country name is read from the series description,
 * which is worded either {@code U.S. Exports to <country> of <product> (<unit>)} or
 * {@code U.S. <product> Exports To <country> (<unit>)}.
 */
public class EiaPetroleumExportsTransformer extends EiaV2Transformer
    implements ResponseTransformer {

  private static final String US_TOTAL_CODE = "NUS-Z00";

  private static final String UNIT_SUFFIX = " \\(Thousand Barrels(?: per Day)?\\)$";

  /** Greedy group: country names may contain " of ", product names do not. */
  private static final Pattern COUNTRY_FIRST =
      Pattern.compile("^U\\.S\\. Exports to (.+) of .+" + UNIT_SUFFIX);

  /** Greedy group: country names may contain parentheses, e.g. {@code Congo (Kinshasa)}. */
  private static final Pattern PRODUCT_FIRST =
      Pattern.compile("^U\\.S\\. .+ Exports To (.+)" + UNIT_SUFFIX);

  private static final Pattern ISO3 = Pattern.compile("^[A-Z]{3}$");

  @Override
  public String transform(String response, RequestContext context) {
    try {
      JsonNode data = extractDataArray(response);
      ArrayNode result = MAPPER.createArrayNode();

      for (JsonNode row : data) {
        String period = required(row, "period");
        Integer month = parseMonth(period);
        if (month == null) {
          throw new IllegalStateException("not a YYYY-MM period: " + period);
        }
        String code = required(row, "duoarea");
        String description = required(row, "series-description");
        String units = required(row, "units");
        boolean perDay = "MBBL/D".equals(units);
        if (!perDay && !"MBBL".equals(units)) {
          throw new IllegalStateException("unknown unit " + units + " in " + description);
        }
        boolean usTotal = US_TOTAL_CODE.equals(code);

        ObjectNode out = MAPPER.createObjectNode();
        out.put("period", period);
        out.put("export_year", parseYear(period));
        out.put("export_month", month.intValue());
        out.put("series_id", required(row, "series"));
        out.put("series_description", description);
        out.put("destination_code", code);
        String areaName = getString(row, "area-name");
        if (!usTotal && areaName != null && ISO3.matcher(areaName).matches()) {
          out.put("destination_iso3", areaName);
        } else {
          out.putNull("destination_iso3");
        }
        if (usTotal) {
          out.putNull("destination_country");
        } else {
          out.put("destination_country", destinationName(description));
        }
        out.put("is_us_total", usTotal);
        out.put("product_code", required(row, "product"));
        out.put("product_name", required(row, "product-name"));
        out.putNull("volume_kbbl");
        out.putNull("volume_kbbl_per_day");
        Double value = volume(row);
        if (value != null) {
          out.put(perDay ? "volume_kbbl_per_day" : "volume_kbbl", value.doubleValue());
        }
        out.put("units", units);
        result.add(out);
      }

      LOGGER.debug("EIA Petroleum Exports: transformed {} records", result.size());
      return result.toString();

    } catch (Exception e) {
      throw new RuntimeException("EIA Petroleum Exports: failed to parse response for "
          + context.getUrl(), e);
    }
  }

  /** The destination country named in a series description. */
  static String destinationName(String description) {
    Matcher matcher = COUNTRY_FIRST.matcher(description);
    if (!matcher.matches()) {
      matcher = PRODUCT_FIRST.matcher(description);
    }
    if (!matcher.matches()) {
      throw new IllegalStateException("no destination in series description: " + description);
    }
    return matcher.group(1).trim();
  }

  /** The published value; null when EIA publishes none. Any other non-number is an error. */
  private static Double volume(JsonNode row) {
    JsonNode value = row.get("value");
    if (value == null) {
      throw new IllegalStateException("row has no value field: " + row);
    }
    return value.isNull() ? null : Double.valueOf(value.asText());
  }

  private String required(JsonNode row, String key) {
    String value = getString(row, key);
    if (value == null || value.isEmpty()) {
      throw new IllegalStateException("row has no " + key + ": " + row);
    }
    return value;
  }
}
