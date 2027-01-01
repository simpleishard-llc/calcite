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
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.calcite.adapter.file.etl.ResponseText;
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
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * Flags each National Highway System bridge with the FEMA flood zone it sits in.
 *
 * <p>One batch is one FHWA state code. The bridges of that state (structure number and
 * coordinates) are read from the BTS NTAD hazard-exposure layer that backs
 * {@code bridge_hazard_exposure}; a coordinate is looked up as a point in the FEMA National
 * Flood Hazard Layer, {@code Flood Hazard Zones} (MapServer layer 28), which answers with the
 * polygon containing it. The 6.1 million polygons are not loaded: a point lookup returns only
 * {@code FLD_ZONE}, {@code ZONE_SUBTY}, {@code SFHA_TF}, {@code STATIC_BFE} and {@code DFIRM_ID}.
 *
 * <p>A point inside no NFHL polygon (an area FEMA has not mapped, or a bridge with no usable
 * coordinate) yields a row with null zone columns; that is the source's answer, not a default.
 *
 * <p>The state's answers are kept as one raw-cache entry, with the date through which FEMA map
 * revisions have been applied to them. A run asks FEMA's LOMR (layer 1) and FIRM panel (layer 3)
 * layers for revisions over the state's bridges since {@value #REVISION_LOOKBACK_DAYS} days
 * before that date, and looks up only the bridges inside a revised area plus those with no
 * stored answer (new, or moved). The entry is written as lookups are answered, so a batch that
 * fails part-way resumes; the revision date advances only when the batch completes. Any request
 * that fails, or an ArcGIS error body, fails the batch, because the state replaces its partition
 * and a bridge left out would be deleted.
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
  /** Revised areas intersecting a lon/lat envelope; layer 1 is LOMRs, layer 3 FIRM panels. */
  static final String REVISIONS_URL =
      "https://hazards.fema.gov/arcgis/rest/services/public/NFHL/MapServer/{layer}/query"
      + "?where=EFF_DATE%3E%3DDATE%27{since}%27&geometry={envelope}"
      + "&geometryType=esriGeometryEnvelope&inSR=4326&spatialRel=esriSpatialRelIntersects"
      + "&outFields=EFF_DATE&returnGeometry=true&outSR=4326&maxAllowableOffset=0.0005"
      + "&orderByFields=OBJECTID&resultOffset={offset}&resultRecordCount=2000&f=json";

  private static final String[] REVISION_LAYERS = {"1", "3"};
  /**
   * How far before the applied-through date revisions are asked for again. FEMA can publish a
   * revision to the service after its effective date.
   */
  private static final int REVISION_LOOKBACK_DAYS = 30;
  /** Widens a revised area by the geometry generalisation the revision query asks for. */
  private static final double AREA_PAD_DEGREES = 0.001;
  /**
   * Lookups between two writes of the state's answer entry, each followed by a progress line. A
   * large state takes longer than the pool's inactivity limit, so the lines must be closer
   * together than that.
   */
  private static final int CHECKPOINT_EVERY = 500;
  private static final String STATE_KEY = "nfhl-point-answers.json";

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
  private final Supplier<LocalDate> today;

  public BridgeNfhlFloodZoneProvider() {
    this(BridgeNfhlFloodZoneProvider::download, -1L, () -> LocalDate.now(ZoneOffset.UTC));
  }

  BridgeNfhlFloodZoneProvider(Fetcher fetcher, long pauseMs, Supplier<LocalDate> today) {
    this.fetcher = fetcher;
    this.pauseMs = pauseMs;
    this.today = today;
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

    final String runDate = today.get().toString();
    final Map<String, JsonNode> answers = new ConcurrentHashMap<String, JsonNode>();
    String checkedThrough = readState(rawCache, answers);
    List<double[]> revised = checkedThrough == null || answers.isEmpty()
        ? new ArrayList<double[]>()
        : revisedAreas(bridges, LocalDate.parse(checkedThrough)
            .minusDays(REVISION_LOOKBACK_DAYS), throttle);
    if (checkedThrough == null) {
      checkedThrough = runDate;
    }

    Map<String, String[]> toAsk = new LinkedHashMap<String, String[]>();
    for (String[] b : bridges) {
      if (hasPoint(b) && (!answers.containsKey(key(b)) || inside(revised, b))) {
        toAsk.put(key(b), b);
      }
    }
    LOGGER.info("bridge_flood_zones: state {} has {} bridges, {} revised areas, {} to look up",
        state, Integer.valueOf(bridges.size()), Integer.valueOf(revised.size()),
        Integer.valueOf(toAsk.size()));

    lookupAll(state, toAsk, answers, rawCache, checkedThrough, throttle);

    // Only the bridges listed now stay in the entry, and every revision up to the run date has
    // been applied to them.
    Map<String, JsonNode> current = new LinkedHashMap<String, JsonNode>();
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(bridges.size());
    for (String[] b : bridges) {
      JsonNode answer = hasPoint(b) ? answers.get(key(b)) : null;
      if (answer != null) {
        current.put(key(b), answer);
      }
      rows.add(row(b, answer));
    }
    writeState(rawCache, runDate, current);
    return rows.iterator();
  }

  /** Looks up each bridge in {@code toAsk}, adding its answer and checkpointing as it goes. */
  private void lookupAll(String state, Map<String, String[]> toAsk,
      final Map<String, JsonNode> answers, RawCache rawCache, String checkedThrough,
      final Throttle throttle) throws IOException {
    ExecutorService pool = Executors.newFixedThreadPool(THREADS);
    List<Future<?>> futures = new ArrayList<Future<?>>();
    try {
      for (final Map.Entry<String, String[]> e : toAsk.entrySet()) {
        futures.add(pool.submit(new Callable<Void>() {
          @Override public Void call() throws Exception {
            answers.put(e.getKey(), lookup(e.getValue(), throttle));
            return null;
          }
        }));
      }
      int done = 0;
      for (Future<?> f : futures) {
        f.get();
        if (++done % CHECKPOINT_EVERY == 0) {
          writeState(rawCache, checkedThrough, answers);
          LOGGER.info("bridge_flood_zones: state {} looked up {} of {}, answers saved", state,
              Integer.valueOf(done), Integer.valueOf(toAsk.size()));
        }
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new InterruptedIOException("bridge_flood_zones: interrupted");
    } catch (ExecutionException e) {
      writeState(rawCache, checkedThrough, answers);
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

  /**
   * Fills {@code answers} from the state's stored entry and returns the date through which
   * revisions have been applied to it, or null when there is no entry.
   */
  private static String readState(RawCache rawCache, Map<String, JsonNode> answers)
      throws IOException {
    InputStream stored = rawCache.openStored(STATE_KEY);
    if (stored == null) {
      return null;
    }
    JsonNode root;
    try (InputStream in = stored) {
      root = MAPPER.readTree(in);
    }
    JsonNode through = root.get("checkedThrough");
    JsonNode entries = root.get("answers");
    if (through == null || entries == null) {
      throw new IOException("bridge_flood_zones: stored state entry is incomplete");
    }
    for (Iterator<String> names = entries.fieldNames(); names.hasNext();) {
      String name = names.next();
      answers.put(name, entries.get(name));
    }
    return through.asText();
  }

  private static void writeState(RawCache rawCache, String checkedThrough,
      Map<String, JsonNode> answers) throws IOException {
    ObjectNode root = MAPPER.createObjectNode();
    root.put("checkedThrough", checkedThrough);
    ObjectNode entries = root.putObject("answers");
    for (Map.Entry<String, JsonNode> e : answers.entrySet()) {
      entries.set(e.getKey(), e.getValue());
    }
    rawCache.store(STATE_KEY, MAPPER.writeValueAsBytes(root));
  }

  /**
   * The {minLon, minLat, maxLon, maxLat} boxes of the LOMRs and FIRM panels effective on or
   * after {@code since} that intersect the envelope of the state's bridges.
   */
  private List<double[]> revisedAreas(List<String[]> bridges, LocalDate since,
      Throttle throttle) throws IOException {
    double[] envelope = emptyBox();
    for (String[] b : bridges) {
      if (hasPoint(b)) {
        extend(envelope, number(b[2]).doubleValue(), number(b[1]).doubleValue());
      }
    }
    List<double[]> out = new ArrayList<double[]>();
    if (envelope[0] > envelope[2]) {
      return out;
    }
    String area = String.format(Locale.US, "%.6f,%.6f,%.6f,%.6f", envelope[0], envelope[1],
        envelope[2], envelope[3]);
    for (String layer : REVISION_LAYERS) {
      int offset = 0;
      boolean more = true;
      while (more) {
        String url = REVISIONS_URL.replace("{layer}", layer).replace("{since}", since.toString())
            .replace("{envelope}", area).replace("{offset}", String.valueOf(offset));
        throttle.await();
        JsonNode root = parse(request(url), url);
        JsonNode features = root.get("features");
        if (features == null || !features.isArray()) {
          throw new IOException("bridge_flood_zones: no features array from " + url);
        }
        for (JsonNode f : features) {
          double[] box = emptyBox();
          for (JsonNode ring : f.path("geometry").path("rings")) {
            for (JsonNode point : ring) {
              extend(box, point.get(0).asDouble(), point.get(1).asDouble());
            }
          }
          if (box[0] <= box[2]) {
            out.add(box);
          }
        }
        offset += features.size();
        more = root.path("exceededTransferLimit").asBoolean() && features.size() > 0;
      }
    }
    return out;
  }

  private static double[] emptyBox() {
    return new double[] {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE,
        -Double.MAX_VALUE};
  }

  private static void extend(double[] box, double lon, double lat) {
    box[0] = Math.min(box[0], lon);
    box[1] = Math.min(box[1], lat);
    box[2] = Math.max(box[2], lon);
    box[3] = Math.max(box[3], lat);
  }

  private static boolean inside(List<double[]> boxes, String[] bridge) {
    double lat = number(bridge[1]).doubleValue();
    double lon = number(bridge[2]).doubleValue();
    for (double[] box : boxes) {
      if (lon >= box[0] - AREA_PAD_DEGREES && lon <= box[2] + AREA_PAD_DEGREES
          && lat >= box[1] - AREA_PAD_DEGREES && lat <= box[3] + AREA_PAD_DEGREES) {
        return true;
      }
    }
    return false;
  }

  private static boolean hasPoint(String[] bridge) {
    Double lat = number(bridge[1]);
    Double lon = number(bridge[2]);
    return lat != null && lon != null && lat.doubleValue() != 0.0 && lon.doubleValue() != 0.0;
  }

  /** A stored answer belongs to a structure at a coordinate; a moved bridge is asked again. */
  private static String key(String[] bridge) {
    return bridge[0] + "|" + bridge[1] + "|" + bridge[2];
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

  /** The attributes of the polygon at the bridge; an empty object when no polygon covers it. */
  private JsonNode lookup(String[] bridge, Throttle throttle) throws IOException {
    String url = NFHL_URL
        .replace("{lon}", String.format(Locale.US, "%.6f", number(bridge[2])))
        .replace("{lat}", String.format(Locale.US, "%.6f", number(bridge[1])));
    throttle.await();
    JsonNode features = parse(request(url), url).get("features");
    if (features == null || !features.isArray()) {
      throw new IOException("bridge_flood_zones: no features array from " + url);
    }
    JsonNode hit = pick(features);
    return hit == null ? MAPPER.createObjectNode() : hit.get("attributes");
  }

  private static Map<String, Object> row(String[] bridge, JsonNode a) {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("structure_number", bridge[0]);
    row.put("latitude", number(bridge[1]));
    row.put("longitude", number(bridge[2]));
    row.put("type", "bridge_flood_zones");
    String sfha = text(a, "SFHA_TF");
    row.put("flood_zone", text(a, "FLD_ZONE"));
    row.put("zone_subtype", text(a, "ZONE_SUBTY"));
    row.put("in_sfha", sfha == null ? null : Boolean.valueOf("T".equals(sfha)));
    Double bfe = number(text(a, "STATIC_BFE"));
    row.put("static_bfe_ft", bfe == null || bfe.doubleValue() == NO_BFE ? null : bfe);
    row.put("dfirm_id", text(a, "DFIRM_ID"));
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
        LOGGER.warn("bridge_flood_zones: transient ArcGIS error from {}: {}", url,
            ResponseText.printable(body));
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
