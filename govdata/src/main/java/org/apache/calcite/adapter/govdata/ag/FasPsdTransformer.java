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
package org.apache.calcite.adapter.govdata.ag;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Transformer for the USDA FAS PSD (Production, Supply and Distribution) API
 * ({@code ag.fas_psd}).
 *
 * <p>{@code /api/psd/commodity/{code}/country/all/year/{marketYear}} returns a flat
 * array with one element per country x attribute x estimate vintage:
 * <pre>{@code
 * {"commodityCode":"0230000","countryCode":"US","marketYear":"2023",
 *  "calendarYear":"2026","month":"12","attributeId":88,"unitId":8,"value":37.0}
 * }</pre>
 * {@code calendarYear}/{@code month} identify the WASDE estimate the value comes from,
 * so a market year carries several vintages of every attribute. Codes are resolved
 * through the catalogs bundled at {@code /ag/fas-psd-catalogs.json}; a code missing
 * from them fails the fetch rather than producing a row with a blank name.
 */
public class FasPsdTransformer implements ResponseTransformer {

  private static final String CATALOGS = "/ag/fas-psd-catalogs.json";
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final JsonNode CATALOG = loadCatalogs();
  private static final Map<String, String> COMMODITY_NAMES =
      index("commodities", "commodityCode", "commodityName");
  private static final Map<String, String> ATTRIBUTE_NAMES =
      index("attributes", "attributeId", "attributeName");
  private static final Map<String, String> UNIT_NAMES =
      index("units", "unitId", "unitDescription");
  private static final Map<String, String> COUNTRY_NAMES =
      index("countries", "countryCode", "countryName");
  private static final Map<String, String> COUNTRY_ISO3 =
      index("countries", "countryCode", "gencCode");
  private static final Map<String, String> COUNTRY_REGIONS =
      index("countries", "countryCode", "regionCode");

  @Override public String transform(String response, RequestContext context) {
    if (response == null || response.isEmpty()) {
      throw new IllegalStateException("FAS PSD: empty response for " + context.getUrl());
    }
    try {
      JsonNode root = MAPPER.readTree(response);
      if (!root.isArray()) {
        throw new IllegalStateException("FAS PSD: non-array response for " + context.getUrl()
            + ": " + response.substring(0, Math.min(200, response.length())));
      }
      ArrayNode out = MAPPER.createArrayNode();
      for (JsonNode r : root) {
        out.add(transformRecord(r));
      }
      return out.toString();
    } catch (IOException e) {
      throw new IllegalStateException("FAS PSD: unparseable response for " + context.getUrl(), e);
    }
  }

  private static ObjectNode transformRecord(JsonNode r) {
    ObjectNode o = MAPPER.createObjectNode();
    String commodity = text(r, "commodityCode");
    String country = text(r, "countryCode");
    String attribute = text(r, "attributeId");
    String unit = text(r, "unitId");

    o.put("year", Integer.parseInt(text(r, "marketYear")));
    o.put("commodity_code", commodity);
    o.put("commodity_name", lookup(COMMODITY_NAMES, commodity, "commodity"));
    o.put("country_code", country);
    o.put("country_name", lookup(COUNTRY_NAMES, country, "country"));
    // gencCode is null in the catalog for FAS regional groupings (e.g. European Union).
    o.put("country_iso3", COUNTRY_ISO3.get(country));
    o.put("region_code", lookup(COUNTRY_REGIONS, country, "country"));
    o.put("attribute_id", Integer.parseInt(attribute));
    o.put("attribute_name", lookup(ATTRIBUTE_NAMES, attribute, "attribute"));
    o.put("unit_id", Integer.parseInt(unit));
    o.put("unit_name", lookup(UNIT_NAMES, unit, "unit"));
    o.put("estimate_calendar_year", Integer.parseInt(text(r, "calendarYear")));
    o.put("estimate_month", Integer.parseInt(text(r, "month")));
    JsonNode v = r.get("value");
    if (v == null || v.isNull()) {
      o.putNull("value");
    } else {
      o.put("value", v.asDouble());
    }
    return o;
  }

  private static String text(JsonNode r, String field) {
    JsonNode v = r.get(field);
    if (v == null || v.isNull()) {
      throw new IllegalStateException("FAS PSD: row without " + field + ": " + r);
    }
    return v.asText().trim();
  }

  private static String lookup(Map<String, String> map, String code, String kind) {
    String name = map.get(code);
    if (name == null) {
      throw new IllegalStateException("FAS PSD: " + kind + " code '" + code + "' is not in "
          + CATALOGS + "; re-fetch the PSD catalogs");
    }
    return name;
  }

  private static JsonNode loadCatalogs() {
    try (InputStream is = FasPsdTransformer.class.getResourceAsStream(CATALOGS)) {
      if (is == null) {
        throw new IllegalStateException("FAS PSD catalog resource not found: " + CATALOGS);
      }
      return MAPPER.readTree(is);
    } catch (IOException e) {
      throw new IllegalStateException("Failed to load " + CATALOGS, e);
    }
  }

  private static Map<String, String> index(String array, String keyField, String valueField) {
    Map<String, String> m = new HashMap<>();
    for (JsonNode n : CATALOG.path(array)) {
      JsonNode val = n.get(valueField);
      m.put(n.get(keyField).asText().trim(),
          val == null || val.isNull() ? null : val.asText().trim());
    }
    return m;
  }
}
