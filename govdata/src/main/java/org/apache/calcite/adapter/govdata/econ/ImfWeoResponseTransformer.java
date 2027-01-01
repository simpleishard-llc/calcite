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
package org.apache.calcite.adapter.govdata.econ;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseText;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Flattens an IMF DataMapper indicator response into one row per (area, year).
 *
 * <p>The response is {@code {"values": {INDICATOR: {AREA: {"1980": 2.5, ...}}}}}. The area codes
 * mix ISO alpha-3 countries with IMF aggregates (WEO groups, regional series); an area is flagged
 * {@code is_aggregate} when it is absent from the DataMapper {@code /countries} listing, which is
 * fetched once per JVM from the same API root as the request URL.
 */
public class ImfWeoResponseTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static volatile Set<String> countryCodes;

  @Override public String transform(String response, RequestContext context) {
    String indicator = context.getDimensionValues().get("indicator");
    JsonNode root;
    try {
      root = MAPPER.readTree(response);
    } catch (IOException e) {
      throw new IllegalStateException("IMF DataMapper response is not JSON for " + indicator, e);
    }
    JsonNode areas = root.path("values").path(indicator);
    if (!areas.isObject() || areas.size() == 0) {
      throw new IllegalStateException("IMF DataMapper returned no data for indicator "
          + indicator + ": " + abbreviate(response));
    }
    Set<String> countries = countries(context);
    ArrayNode rows = MAPPER.createArrayNode();
    for (Map.Entry<String, JsonNode> area : areas.properties()) {
      for (Map.Entry<String, JsonNode> obs : area.getValue().properties()) {
        ObjectNode row = rows.addObject();
        row.put("country_code", area.getKey());
        row.put("year", Integer.parseInt(obs.getKey()));
        if (obs.getValue().isNull()) {
          row.putNull("value");
        } else {
          row.put("value", obs.getValue().asDouble());
        }
        row.put("is_aggregate", !countries.contains(area.getKey()));
      }
    }
    return rows.toString();
  }

  private static Set<String> countries(RequestContext context) {
    String requestUrl = context.getUrl();
    Set<String> cached = countryCodes;
    if (cached != null) {
      return cached;
    }
    synchronized (ImfWeoResponseTransformer.class) {
      if (countryCodes == null) {
        int apiEnd = requestUrl.indexOf("/api/v1/");
        if (apiEnd < 0) {
          throw new IllegalStateException("Not an IMF DataMapper URL: " + requestUrl);
        }
        String url = requestUrl.substring(0, apiEnd) + "/api/v1/countries";
        SharedHttpClient.Request request = new SharedHttpClient.Request("GET", url);
        String userAgent = context.getHeaders().get("User-Agent");
        if (userAgent != null) {
          request.setRequestProperty("User-Agent", userAgent);
        }
        try (SharedHttpClient.Response resp = SharedHttpClient.execute(request)) {
          if (resp.getResponseCode() != 200) {
            throw new IllegalStateException("IMF DataMapper " + url + " returned HTTP "
                + resp.getResponseCode());
          }
          JsonNode listing;
          try (InputStream in = resp.getInputStream()) {
            listing = MAPPER.readTree(in);
          }
          JsonNode list = listing.path("countries");
          if (!list.isObject() || list.size() == 0) {
            throw new IllegalStateException("IMF DataMapper returned no countries from " + url);
          }
          Set<String> codes = new HashSet<String>();
          Iterator<String> names = list.fieldNames();
          while (names.hasNext()) {
            codes.add(names.next());
          }
          countryCodes = codes;
        } catch (IOException e) {
          throw new IllegalStateException("Cannot read IMF DataMapper countries from " + url, e);
        }
      }
      return countryCodes;
    }
  }

  private static String abbreviate(String response) {
    String text = ResponseText.printable(response);
    return text.length() <= 500 ? text : text.substring(0, 500) + "...";
  }
}
