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
package org.apache.calcite.adapter.govdata.disasters;

import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.StreamingResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Streaming transformer for {@code wildfire_perimeter_history} (NIFC Interagency Fire Perimeter
 * History, all years).
 *
 * <p>The layer holds ~98k historical perimeters (fire years from the 1800s to the present), so
 * this transformer pages the FeatureServer {@code /query} endpoint with {@code resultOffset},
 * fetching one bounded page at a time and yielding rows lazily (memory stays O(page)). Each
 * feature's Esri ring geometry is converted to simplified WKT plus a centroid via
 * {@link EsriGeometryConverter}. A failed page is retried with half as many features, since a
 * page's byte size follows polygon vertex counts and the server cuts oversized responses short.
 */
public class NifcPerimeterHistoryStreamingTransformer implements StreamingResponseTransformer {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(NifcPerimeterHistoryStreamingTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final int INITIAL_PAGE_SIZE = 500;
  private static final int MIN_PAGE_SIZE = 50;
  private static final int CONNECT_TIMEOUT_MS = 60_000;
  private static final int READ_TIMEOUT_MS = 90_000;
  private static final int MAX_PAGE_RETRIES = 4;
  private static final long RETRY_BACKOFF_MS = 3_000L;

  private static final String OUT_FIELDS = String.join(",",
      "OBJECTID", "IRWINID", "INCIDENT", "UNQE_FIRE_ID", "FIRE_YEAR_INT", "GIS_ACRES",
      "UNIT_ID", "AGENCY", "FEATURE_CA", "MAP_METHOD", "SOURCE");

  @Override public Iterator<Map<String, Object>> fetchAndTransform(RequestContext context)
      throws IOException {
    return new PerimeterIterator(context.getUrl());
  }

  /** Lazily pages the FeatureServer via resultOffset, one page of features at a time. */
  private static final class PerimeterIterator implements Iterator<Map<String, Object>> {
    private final String baseUrl;
    private int offset;
    private int pageSize = INITIAL_PAGE_SIZE;
    private JsonNode features;
    private int featureIdx;
    private boolean exhausted;

    PerimeterIterator(String baseUrl) throws IOException {
      this.baseUrl = baseUrl;
      fetchPage();
    }

    private void fetchPage() throws IOException {
      IOException last = null;
      for (int attempt = 0; attempt <= MAX_PAGE_RETRIES; attempt++) {
        if (attempt > 0) {
          LOGGER.warn("wildfire_perimeter_history: retrying page at offset {} (attempt {}/{}): {}",
              offset, attempt + 1, MAX_PAGE_RETRIES + 1, last.getMessage());
          try {
            Thread.sleep(RETRY_BACKOFF_MS * attempt);
          } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while retrying NIFC page fetch", ie);
          }
        }
        try {
          fetchPageOnce();
          return;
        } catch (IOException e) {
          last = e;
          pageSize = Math.max(MIN_PAGE_SIZE, pageSize / 2);
        }
      }
      throw last;
    }

    private void fetchPageOnce() throws IOException {
      String url = baseUrl
          + (baseUrl.contains("?") ? "&" : "?")
          + "where=" + enc("1=1")
          + "&outFields=" + enc(OUT_FIELDS)
          + "&returnGeometry=true&outSR=4326&f=json"
          + "&orderByFields=" + enc("OBJECTID")
          + "&resultRecordCount=" + pageSize
          + "&resultOffset=" + offset;
      HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
      conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
      conn.setReadTimeout(READ_TIMEOUT_MS);
      conn.setRequestProperty("User-Agent", "GovData/1.0");
      try {
        NetworkOutageWait.connect(conn);
        if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
          throw new IOException("HTTP " + conn.getResponseCode() + " from NIFC history query");
        }
        JsonNode root;
        try (BufferedReader r = new BufferedReader(
            new InputStreamReader(CompleteBody.of(conn), StandardCharsets.UTF_8))) {
          root = MAPPER.readTree(r);
        }
        if (root.path("error").isObject()) {
          throw new IOException("NIFC history query error: " + root.path("error").toString());
        }
        features = root.path("features");
        featureIdx = 0;
        if (!features.isArray() || features.size() == 0) {
          exhausted = true;
        }
      } finally {
        conn.disconnect();
      }
    }

    @Override public boolean hasNext() {
      return !exhausted && features.isArray() && featureIdx < features.size();
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      JsonNode feature = features.get(featureIdx++);
      Map<String, Object> row = mapFeature(feature);
      if (featureIdx >= features.size()) {
        if (features.size() < pageSize) {
          exhausted = true;
        } else {
          offset += pageSize;
          try {
            fetchPage();
          } catch (IOException e) {
            throw new RuntimeException("wildfire_perimeter_history: page fetch failed at offset "
                + offset, e);
          }
        }
      }
      return row;
    }
  }

  private static Map<String, Object> mapFeature(JsonNode feature) {
    JsonNode a = feature.path("attributes");
    Map<String, Object> row = new LinkedHashMap<String, Object>();

    String irwin = text(a, "IRWINID");
    String objectId = text(a, "OBJECTID");
    // Surrogate only when IRWIN is absent (most pre-2000s perimeters), so the PK is always
    // non-null and unique.
    row.put("incident_id", irwin != null ? irwin : "NIFC-" + objectId);
    row.put("incident_name", text(a, "INCIDENT"));
    row.put("unique_fire_identifier", text(a, "UNQE_FIRE_ID"));
    JsonNode year = a.path("FIRE_YEAR_INT");
    row.put("fire_year", year.isMissingNode() || year.isNull() ? null : year.asInt());
    row.put("gis_acres", dbl(a, "GIS_ACRES"));
    row.put("unit_id", text(a, "UNIT_ID"));
    row.put("agency", text(a, "AGENCY"));
    row.put("feature_category", text(a, "FEATURE_CA"));
    row.put("map_method", text(a, "MAP_METHOD"));
    row.put("source", text(a, "SOURCE"));

    EsriGeometryConverter.Result geom = EsriGeometryConverter.convert(feature.path("geometry"));
    if (geom != null) {
      row.put("centroid_lat", geom.centroidLat);
      row.put("centroid_lon", geom.centroidLon);
      row.put("geometry_wkt", geom.wkt);
    } else {
      row.put("centroid_lat", null);
      row.put("centroid_lon", null);
      row.put("geometry_wkt", null);
    }
    return row;
  }

  private static String enc(String v) {
    try {
      return URLEncoder.encode(v, "UTF-8");
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  private static String text(JsonNode node, String field) {
    JsonNode v = node.path(field);
    if (v.isMissingNode() || v.isNull()) {
      return null;
    }
    String s = v.asText().trim();
    return s.isEmpty() ? null : s;
  }

  private static Double dbl(JsonNode node, String field) {
    JsonNode v = node.path(field);
    return v.isMissingNode() || v.isNull() ? null : v.asDouble();
  }
}
