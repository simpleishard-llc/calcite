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

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RawCache;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.net.HttpURLConnection;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Flags each National Highway System bridge with the FEMA flood zone it sits in.
 *
 * <p>One batch is one FHWA state code. The bridges of that state (structure number and
 * coordinates) are read from the BTS NTAD hazard-exposure layer that backs
 * {@code bridge_hazard_exposure}; each coordinate is then looked up as a point in the FEMA National
 * Flood Hazard Layer, {@code Flood Hazard Zones} (MapServer layer 28), which answers with the
 * polygon containing it. The 6.1 million polygons are not loaded: a point lookup returns only
 * {@code FLD_ZONE}, {@code ZONE_SUBTY}, {@code SFHA_TF}, {@code STATIC_BFE} and {@code DFIRM_ID}.
 *
 * <p>A point inside no NFHL polygon (an area FEMA has not mapped, or a bridge with no usable
 * coordinate) yields a row with null zone columns; that is the source's answer, not a default.
 * Each lookup is a raw-cache entry keyed by its URL, so a batch that fails part-way resumes
 * without repeating answered lookups. Any request that fails, or an ArcGIS error body, fails the
 * batch, because the state replaces its partition and a bridge left out would be deleted.
 */
public class BridgeNfhlFloodZoneProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(BridgeNfhlFloodZoneProvider.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  static final String BRIDGES_URL =
      "https://services.arcgis.com/xOi1kZaI0eWDREZv/arcgis/rest/services/"
      + "NTAD_Hazard_Exposure_Bridges_National_Highway_System/FeatureServer/0/query"
      + "?where=STATE_CODE_001%3D%27{state}%27&outFields=STATE_CODE_001,STRUCTURE_NUMBER_008,"
      + "LATDD,LONGDD&returnGeometry=false&orderByFields=OBJECTID&f=json"
      + "&resultOffset={offset}&resultRecordCount=2000";
  static final String NFHL_URL =
      "https://hazards.fema.gov/arcgis/rest/services/public/NFHL/MapServer/28/query"
      + "?geometry={lon},{lat}&geometryType=esriGeometryPoint&inSR=4326"
      + "&spatialRel=esriSpatialRelIntersects&outFields=FLD_ZONE,ZONE_SUBTY,SFHA_TF,STATIC_BFE,"
      + "DFIRM_ID&returnGeometry=false&f=json";

  private static final int PAGE_SIZE = 2000;
  private static final int THREADS = 2;
  private static final int MAX_ATTEMPTS = 8;
  /** FEMA's marker for "no base flood elevation" in STATIC_BFE. */
  private static final double NO_BFE = -9999.0;

  /** Visible for testing. */
  interface Fetcher {
    /** Returns the response body; null when the server asks to retry later (429/503). */
    String fetch(String url) throws IOException;
  }

  private final Fetcher fetcher;
  private final long pauseMs;

  public BridgeNfhlFloodZoneProvider() {
    this(BridgeNfhlFloodZoneProvider::download, -1L);
  }

  BridgeNfhlFloodZoneProvider(Fetcher fetcher, long pauseMs) {
    this.fetcher = fetcher;
    this.pauseMs = pauseMs;
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, final RawCache rawCache) throws IOException {
    final String state = variables.get("state_code");
    if (state == null || !state.matches("\\d{2}")) {
      throw new IllegalStateException("bridge_flood_zones: bad state_code dimension: " + state);
    }
    long pause = pauseMs >= 0 ? pauseMs : config.getSource().getRateLimit().getMinIntervalMs();
    final Throttle throttle = new Throttle(pause);

    List<String[]> bridges = listBridges(state);
    if (bridges.isEmpty()) {
      throw new IOException("bridge_flood_zones: no bridges listed for state " + state);
    }
    LOGGER.info("bridge_flood_zones: state {} has {} bridges to look up", state,
        Integer.valueOf(bridges.size()));

    ExecutorService pool = Executors.newFixedThreadPool(THREADS);
    List<Future<Map<String, Object>>> futures = new ArrayList<Future<Map<String, Object>>>();
    try {
      for (final String[] b : bridges) {
        futures.add(pool.submit(new Callable<Map<String, Object>>() {
          @Override public Map<String, Object> call() throws Exception {
            return lookup(b, rawCache, throttle);
          }
        }));
      }
      List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(bridges.size());
      for (Future<Map<String, Object>> f : futures) {
        rows.add(f.get());
      }
      return rows.iterator();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new InterruptedIOException("bridge_flood_zones: interrupted");
    } catch (ExecutionException e) {
      Throwable cause = e.getCause();
      if (cause instanceof IOException) {
        throw (IOException) cause;
      }
      throw new IOException("bridge_flood_zones: state " + state + " not committed: " + cause,
          cause);
    } finally {
      pool.shutdownNow();
    }
  }

  /** Returns {structure_number, latitude, longitude} per bridge; coordinates may be null. */
  private List<String[]> listBridges(String state) throws IOException {
    List<String[]> out = new ArrayList<String[]>();
    for (int offset = 0;; offset += PAGE_SIZE) {
      String url = BRIDGES_URL.replace("{state}", state).replace("{offset}",
          String.valueOf(offset));
      JsonNode root = parse(request(url), url);
      JsonNode features = root.get("features");
      if (features == null || !features.isArray()) {
        throw new IOException("bridge_flood_zones: no features array from " + url);
      }
      for (JsonNode f : features) {
        JsonNode a = f.get("attributes");
        out.add(new String[] {text(a, "STRUCTURE_NUMBER_008"), text(a, "LATDD"),
            text(a, "LONGDD")});
      }
      if (features.size() < PAGE_SIZE) {
        return out;
      }
    }
  }

  private Map<String, Object> lookup(String[] bridge, RawCache rawCache, Throttle throttle)
      throws IOException {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("structure_number", bridge[0]);
    Double lat = number(bridge[1]);
    Double lon = number(bridge[2]);
    row.put("latitude", lat);
    row.put("longitude", lon);
    row.put("type", "bridge_flood_zones");
    JsonNode hit = null;
    if (lat != null && lon != null && lat.doubleValue() != 0.0 && lon.doubleValue() != 0.0) {
      final String url = NFHL_URL.replace("{lon}", String.format(Locale.US, "%.6f", lon))
          .replace("{lat}", String.format(Locale.US, "%.6f", lat));
      final Throttle t = throttle;
      String body;
      try (InputStream in = rawCache.openStream(url, () -> {
        t.await();
        String b = request(url);
        // An error body must never reach the raw cache: it would be replayed on every rerun.
        parse(b, url);
        return new ByteArrayInputStream(b.getBytes(StandardCharsets.UTF_8));
      })) {
        body = new String(readAll(in), StandardCharsets.UTF_8);
      }
      JsonNode features = parse(body, url).get("features");
      if (features == null || !features.isArray()) {
        throw new IOException("bridge_flood_zones: no features array from " + url);
      }
      hit = pick(features);
    }
    JsonNode a = hit == null ? null : hit.get("attributes");
    String sfha = a == null ? null : text(a, "SFHA_TF");
    row.put("flood_zone", a == null ? null : text(a, "FLD_ZONE"));
    row.put("zone_subtype", a == null ? null : text(a, "ZONE_SUBTY"));
    row.put("in_sfha", sfha == null ? null : Boolean.valueOf("T".equals(sfha)));
    Double bfe = a == null ? null : number(text(a, "STATIC_BFE"));
    row.put("static_bfe_ft", bfe == null || bfe.doubleValue() == NO_BFE ? null : bfe);
    row.put("dfirm_id", a == null ? null : text(a, "DFIRM_ID"));
    return row;
  }

  /**
   * A point on a polygon boundary can intersect two; the one in the Special Flood Hazard Area
   * wins, since a structure on the line is subject to the stricter zone.
   */
  static JsonNode pick(JsonNode features) {
    JsonNode first = null;
    for (JsonNode f : features) {
      if (first == null) {
        first = f;
      }
      if ("T".equals(text(f.get("attributes"), "SFHA_TF"))) {
        return f;
      }
    }
    return first;
  }

  private String request(String url) throws IOException {
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      String body = fetcher.fetch(url);
      if (body != null && !isTransientError(body)) {
        return body;
      }
      if (body != null) {
        LOGGER.warn("bridge_flood_zones: transient ArcGIS error from {}: {}", url, body);
      }
      sleep(2000L * attempt);
    }
    throw new IOException("bridge_flood_zones: " + MAX_ATTEMPTS + " throttled attempts for "
        + url);
  }

  /** ArcGIS reports a busy server as HTTP 200 with an error body whose code is 5xx. */
  static boolean isTransientError(String body) throws IOException {
    JsonNode err = MAPPER.readTree(body).get("error");
    return err != null && err.path("code").asInt() >= 500;
  }

  private static JsonNode parse(String body, String url) throws IOException {
    JsonNode root = MAPPER.readTree(body);
    if (root.has("error")) {
      throw new IOException("bridge_flood_zones: ArcGIS error from " + url + ": "
          + root.get("error"));
    }
    return root;
  }

  private static String text(JsonNode a, String field) {
    if (a == null) {
      return null;
    }
    JsonNode n = a.get(field);
    return n == null || n.isNull() || n.asText().trim().isEmpty() ? null : n.asText().trim();
  }

  private static Double number(String s) {
    return s == null ? null : Double.valueOf(s);
  }

  private static String download(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    int status;
    try {
      NetworkOutageWait.connect(conn);
      status = conn.getResponseCode();
    } catch (SocketException | SocketTimeoutException e) {
      // hazards.fema.gov resets connections when it is busy; request() repeats and, once its
      // attempts are used up, fails the batch.
      LOGGER.warn("bridge_flood_zones: {} from {}", e.toString(), url);
      return null;
    }
    if (status == 429 || status == 503 || status == 504) {
      LOGGER.warn("bridge_flood_zones: HTTP {} from {}", Integer.valueOf(status), url);
      return null;
    }
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    try (InputStream is = conn.getInputStream()) {
      return new String(readAll(is), StandardCharsets.UTF_8);
    } catch (SocketException | SocketTimeoutException e) {
      LOGGER.warn("bridge_flood_zones: {} reading {}", e.toString(), url);
      return null;
    }
  }

  private static byte[] readAll(InputStream in) throws IOException {
    byte[] buf = new byte[8192];
    ByteArrayOutputStream bos = new ByteArrayOutputStream();
    int n;
    while ((n = in.read(buf)) != -1) {
      bos.write(buf, 0, n);
    }
    return bos.toByteArray();
  }

  private static void sleep(long ms) throws InterruptedIOException {
    try {
      Thread.sleep(ms);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new InterruptedIOException("bridge_flood_zones: interrupted");
    }
  }

  /** Spaces request starts across all threads at the source's declared rate. */
  private static final class Throttle {
    private final long intervalMs;
    private final AtomicLong next = new AtomicLong(System.currentTimeMillis());

    Throttle(long intervalMs) {
      this.intervalMs = intervalMs;
    }

    void await() throws IOException {
      long slot = next.getAndAdd(intervalMs);
      long wait = slot - System.currentTimeMillis();
      if (wait > 0) {
        sleep(wait);
      }
    }
  }
}
