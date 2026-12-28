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
package org.apache.calcite.adapter.govdata.geo;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Response transformer for the foreign-born-by-country-of-birth tables (ACS table B05006).
 *
 * <p>B05006 renumbers its lines between vintages (Somalia is B05006_096 in 2019 and B05006_100
 * from 2023), so a fixed column per variable would put different countries in the same column
 * across years. This transformer reads the vintage's own variable labels
 * ({@code .../groups/B05006.json}) and unpivots each geography row into one row per line, keyed
 * by the country name and its region path rather than by the line number.
 */
public class AcsForeignBornOriginTransformer implements ResponseTransformer {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Pattern ESTIMATE = Pattern.compile("^B05006_(\\d{3})E$");
  private static final Pattern DATASET_URL = Pattern.compile("^([^?]+/acs/acs[15])\\?");

  private final CensusResponseTransformer census = new CensusResponseTransformer();

  @Override public String transform(String response, RequestContext context) {
    String base = census.transform(response, context);
    try {
      JsonNode rows = MAPPER.readTree(base);
      if (!rows.isArray() || rows.size() == 0) {
        throw new IllegalStateException("B05006 response has no rows: " + context.getUrl());
      }
      Map<String, String> labels = new TreeMap<String, String>();
      Map<String, List<String>> paths = fetchPaths(context, labels);
      Set<String> aggregates = aggregatePaths(paths, labels);
      ArrayNode out = MAPPER.createArrayNode();
      for (JsonNode node : rows) {
        for (Map.Entry<String, List<String>> line : paths.entrySet()) {
          out.add(lineRow((ObjectNode) node, line.getKey(), line.getValue(), aggregates));
        }
      }
      return MAPPER.writeValueAsString(out);
    } catch (IOException e) {
      throw new IllegalStateException("B05006 unpivot failed for " + context.getUrl() + ": "
          + e.getMessage(), e);
    }
  }

  private static ObjectNode lineRow(ObjectNode row, String line, List<String> path,
      Set<String> aggregates) {
    ObjectNode out = MAPPER.createObjectNode();
    for (Map.Entry<String, JsonNode> field : row.properties()) {
      if (!field.getKey().startsWith("B05006_")) {
        out.set(field.getKey(), field.getValue());
      }
    }
    out.put("line_code", "B05006_" + line);
    out.put("origin", path.get(path.size() - 1));
    out.put("origin_path", join(path));
    out.put("origin_level", path.size() - 1);
    out.put("is_subtotal", aggregates.contains(join(path)));
    if (path.size() > 1) {
      out.put("origin_region", path.get(1));
    } else {
      out.putNull("origin_region");
    }
    if (path.size() > 2 && aggregates.contains(join(path.subList(0, 3)))) {
      out.put("origin_subregion", path.get(2));
    } else {
      out.putNull("origin_subregion");
    }
    out.set("estimate", row.has("B05006_" + line + "E")
        ? row.get("B05006_" + line + "E") : MAPPER.nullNode());
    out.set("moe", row.has("B05006_" + line + "M")
        ? row.get("B05006_" + line + "M") : MAPPER.nullNode());
    return out;
  }

  /**
   * Lines that subtotal other lines. Recent vintages mark a subtotal with a trailing colon on its
   * label (Portugal has a child, Azores Islands, but is not a subtotal of it). Vintages that
   * carry no colons at all fall back to "is a strict prefix of another path".
   */
  static Set<String> aggregatePaths(Map<String, List<String>> paths,
      Map<String, String> labels) {
    Set<String> aggregates = new HashSet<String>();
    boolean colons = false;
    for (String label : labels.values()) {
      if (label.endsWith(":")) {
        colons = true;
        break;
      }
    }
    if (colons) {
      for (Map.Entry<String, String> e : labels.entrySet()) {
        if (e.getValue().endsWith(":")) {
          aggregates.add(join(paths.get(e.getKey())));
        }
      }
      return aggregates;
    }
    for (List<String> path : paths.values()) {
      for (int len = 1; len < path.size(); len++) {
        aggregates.add(join(path.subList(0, len)));
      }
    }
    return aggregates;
  }

  /** Splits a variable label into its name path: "Estimate!!Total:!!Africa:!!Somalia". */
  static List<String> labelPath(String label) {
    String[] parts = label.split("!!");
    List<String> path = new ArrayList<String>();
    for (int i = 1; i < parts.length; i++) {
      String part = parts[i].trim();
      if (part.endsWith(":")) {
        part = part.substring(0, part.length() - 1);
      }
      path.add(part);
    }
    return path;
  }

  private static String join(List<String> path) {
    StringBuilder sb = new StringBuilder();
    for (String part : path) {
      if (sb.length() > 0) {
        sb.append(" > ");
      }
      sb.append(part);
    }
    return sb.toString();
  }

  /** Line number to label path for every estimate line of the vintage, in line order. */
  private Map<String, List<String>> fetchPaths(RequestContext context,
      Map<String, String> labels) throws IOException {
    Matcher m = DATASET_URL.matcher(context.getUrl());
    if (!m.find()) {
      throw new IllegalStateException("B05006 request is not an acs1/acs5 URL: "
          + context.getUrl());
    }
    String url = m.group(1) + "/groups/B05006.json";
    SharedHttpClient.Response conn =
        RetryableHttp.openWithRetry(url, null, context.getRateLimit(), false);
    JsonNode variables;
    try {
      variables = MAPPER.readTree(conn.getInputStream()).path("variables");
    } finally {
      conn.disconnect();
    }
    Map<String, List<String>> paths = new TreeMap<String, List<String>>();
    for (Map.Entry<String, JsonNode> v : variables.properties()) {
      Matcher e = ESTIMATE.matcher(v.getKey());
      if (e.matches()) {
        String label = v.getValue().path("label").asText();
        labels.put(e.group(1), label);
        paths.put(e.group(1), labelPath(label));
      }
    }
    if (paths.isEmpty()) {
      throw new IOException("B05006 variable list from " + url + " has no estimate lines");
    }
    return paths;
  }
}
