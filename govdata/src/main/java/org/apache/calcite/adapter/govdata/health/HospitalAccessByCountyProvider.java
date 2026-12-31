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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.CompleteBody;
import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * DataProvider for {@code health.hospital_access_by_county}: straight-line distance from where
 * people live to the nearest hospital, one row per county.
 *
 * <p>Residents are represented by the Census Bureau's 2020 tract-level centers of population
 * (the table's {@code source.url}); hospitals are the open facilities of the HIFLD Hospitals
 * layer. For every tract the distance to the nearest open hospital is computed (great-circle,
 * miles), once over all open hospitals and once over general acute care and critical access
 * hospitals only. Tracts are then rolled up to their county with population weights.
 *
 * <p>The distance is a lower bound on travel distance, not a drive time. A tract's population
 * is treated as living at its center of population, so the within-tract spread is not captured.
 */
public class HospitalAccessByCountyProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(HospitalAccessByCountyProvider.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  static final String HOSPITALS_URL =
      "https://services.arcgis.com/XG15cJAlne2vxtgt/arcgis/rest/services/Hospitals_hifld/"
          + "FeatureServer/0/query?where=STATUS%3D%27OPEN%27&outFields=ID,TYPE,LATITUDE,LONGITUDE"
          + "&returnGeometry=false&f=json&resultRecordCount=2000";
  static final String METHOD = "Great-circle miles from each 2020 Census tract center of "
      + "population to the nearest open HIFLD hospital, population-weighted to the county";

  static final String TYPE_GENERAL_ACUTE = "GENERAL ACUTE CARE";
  static final String TYPE_CRITICAL_ACCESS = "CRITICAL ACCESS";

  private static final String TRACT_HEADER =
      "STATEFP,COUNTYFP,TRACTCE,POPULATION,LATITUDE,LONGITUDE";
  private static final String USER_AGENT = "GovData/1.0";
  private static final int CONNECT_TIMEOUT_MS = 30_000;
  private static final int READ_TIMEOUT_MS = 120_000;
  private static final int MAX_ATTEMPTS = 5;
  private static final long BACKOFF_MS = 2_000L;
  private static final int PAGE_SIZE = 2000;
  private static final int MAX_PAGES = 50;
  private static final double EARTH_RADIUS_MILES = 3958.8;
  private static final double MILES_PER_DEGREE_LAT = 69.0;

  /** One tract center of population. */
  static final class Tract {
    final String countyFips;
    final int population;
    final double latitude;
    final double longitude;

    Tract(String countyFips, int population, double latitude, double longitude) {
      this.countyFips = countyFips;
      this.population = population;
      this.latitude = latitude;
      this.longitude = longitude;
    }
  }

  /** One open hospital. */
  static final class Hospital {
    final double latitude;
    final double longitude;
    final boolean acute;

    Hospital(double latitude, double longitude, boolean acute) {
      this.latitude = latitude;
      this.longitude = longitude;
      this.acute = acute;
    }
  }

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    List<Tract> tracts = parseTracts(get(config.getSource().getUrl()));
    List<Hospital> hospitals = fetchHospitals();
    LOGGER.info("hospital_access_by_county: {} tracts, {} open hospitals", tracts.size(),
        hospitals.size());
    return aggregate(tracts, hospitals).iterator();
  }

  static List<Tract> parseTracts(String csv) throws IOException {
    String[] lines = csv.split("\r?\n");
    String header = lines[0].startsWith("\uFEFF") ? lines[0].substring(1) : lines[0];
    if (!TRACT_HEADER.equals(header.trim())) {
      throw new IOException("Census tract centers of population: unexpected header '" + header
          + "'");
    }
    List<Tract> out = new ArrayList<Tract>(lines.length);
    for (int i = 1; i < lines.length; i++) {
      if (lines[i].trim().isEmpty()) {
        continue;
      }
      String[] f = lines[i].split(",", -1);
      if (f.length != 6) {
        throw new IOException("Census tract centers of population: expected 6 fields, got "
            + f.length + " in '" + lines[i] + "'");
      }
      out.add(
          new Tract(f[0].trim() + f[1].trim(), Integer.parseInt(f[3].trim()),
              Double.parseDouble(f[4].trim()), Double.parseDouble(f[5].trim())));
    }
    if (out.isEmpty()) {
      throw new IOException("Census tract centers of population: no tract rows");
    }
    return out;
  }

  static List<Hospital> parseHospitals(JsonNode root) throws IOException {
    JsonNode error = root.path("error");
    if (error.isObject()) {
      throw new IOException("HIFLD hospitals: ArcGIS error " + error.path("code").asText() + " "
          + error.path("message").asText());
    }
    List<Hospital> out = new ArrayList<Hospital>();
    for (JsonNode feature : root.path("features")) {
      JsonNode a = feature.path("attributes");
      if (!a.path("LATITUDE").isNumber() || !a.path("LONGITUDE").isNumber()) {
        throw new IOException("HIFLD hospital " + a.path("ID").asText() + " has no coordinates");
      }
      String type = a.path("TYPE").asText();
      out.add(
          new Hospital(a.path("LATITUDE").asDouble(), a.path("LONGITUDE").asDouble(),
              TYPE_GENERAL_ACUTE.equals(type) || TYPE_CRITICAL_ACCESS.equals(type)));
    }
    return out;
  }

  private List<Hospital> fetchHospitals() throws IOException {
    List<Hospital> all = new ArrayList<Hospital>();
    for (int page = 0; page < MAX_PAGES; page++) {
      JsonNode root = MAPPER.readTree(get(HOSPITALS_URL + "&resultOffset=" + (page * PAGE_SIZE)));
      List<Hospital> got = parseHospitals(root);
      all.addAll(got);
      if (!root.path("exceededTransferLimit").asBoolean(false)) {
        if (all.isEmpty()) {
          throw new IOException("HIFLD hospitals: no open hospitals returned");
        }
        return all;
      }
    }
    throw new IOException("HIFLD hospitals: pagination did not terminate in " + MAX_PAGES
        + " pages");
  }

  /** Great-circle distance in miles. */
  static double haversineMiles(double lat1, double lon1, double lat2, double lon2) {
    double p1 = Math.toRadians(lat1);
    double p2 = Math.toRadians(lat2);
    double dp = p2 - p1;
    double dl = Math.toRadians(lon2 - lon1);
    double a = Math.sin(dp / 2) * Math.sin(dp / 2)
        + Math.cos(p1) * Math.cos(p2) * Math.sin(dl / 2) * Math.sin(dl / 2);
    return 2 * EARTH_RADIUS_MILES * Math.asin(Math.min(1.0, Math.sqrt(a)));
  }

  /**
   * Nearest distance from a point to any hospital in {@code hospitals} (acute-only when
   * {@code acuteOnly}). Hospitals whose latitude difference alone already exceeds the best
   * distance so far are skipped, which prunes almost all of them without changing the result.
   */
  static double nearestMiles(double lat, double lon, List<Hospital> hospitals,
      boolean acuteOnly) {
    double best = Double.MAX_VALUE;
    for (Hospital h : hospitals) {
      if (acuteOnly && !h.acute) {
        continue;
      }
      if (Math.abs(h.latitude - lat) * MILES_PER_DEGREE_LAT > best) {
        continue;
      }
      double d = haversineMiles(lat, lon, h.latitude, h.longitude);
      if (d < best) {
        best = d;
      }
    }
    if (best == Double.MAX_VALUE) {
      throw new IllegalStateException("no hospital to measure against (acuteOnly=" + acuteOnly
          + ")");
    }
    return best;
  }

  /** Per-county accumulator of tract distances. */
  private static final class CountyStats {
    final List<double[]> acute = new ArrayList<double[]>();   // {miles, population}
    long population;
    int tracts;
    double anyWeighted;
    double acuteWeighted;
    double acuteMax;
    long over10;
    long over25;
    long over50;
  }

  static List<Map<String, Object>> aggregate(List<Tract> tracts, List<Hospital> hospitals) {
    Map<String, CountyStats> counties = new TreeMap<String, CountyStats>();
    for (Tract t : tracts) {
      if (t.population <= 0) {
        continue;
      }
      double any = nearestMiles(t.latitude, t.longitude, hospitals, false);
      double acute = nearestMiles(t.latitude, t.longitude, hospitals, true);
      CountyStats s = counties.get(t.countyFips);
      if (s == null) {
        s = new CountyStats();
        counties.put(t.countyFips, s);
      }
      s.population += t.population;
      s.tracts++;
      s.anyWeighted += any * t.population;
      s.acuteWeighted += acute * t.population;
      s.acuteMax = Math.max(s.acuteMax, acute);
      if (acute > 10) {
        s.over10 += t.population;
      }
      if (acute > 25) {
        s.over25 += t.population;
      }
      if (acute > 50) {
        s.over50 += t.population;
      }
      s.acute.add(new double[] {acute, t.population});
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>(counties.size());
    for (Map.Entry<String, CountyStats> e : counties.entrySet()) {
      CountyStats s = e.getValue();
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("state_fips", e.getKey().substring(0, 2));
      row.put("county_fips", e.getKey());
      row.put("population_2020", s.population);
      row.put("tract_count", s.tracts);
      row.put("mean_miles_to_any_hospital", round(s.anyWeighted / s.population));
      row.put("mean_miles_to_acute_hospital", round(s.acuteWeighted / s.population));
      row.put("median_miles_to_acute_hospital", round(weightedMedian(s.acute, s.population)));
      row.put("max_miles_to_acute_hospital", round(s.acuteMax));
      row.put("pct_pop_over_10_miles_from_acute", pct(s.over10, s.population));
      row.put("pct_pop_over_25_miles_from_acute", pct(s.over25, s.population));
      row.put("pct_pop_over_50_miles_from_acute", pct(s.over50, s.population));
      row.put("method", METHOD);
      rows.add(row);
    }
    return rows;
  }

  static double weightedMedian(List<double[]> distPop, long total) {
    double[][] sorted = distPop.toArray(new double[0][]);
    Arrays.sort(sorted, new java.util.Comparator<double[]>() {
      @Override public int compare(double[] a, double[] b) {
        return Double.compare(a[0], b[0]);
      }
    });
    double half = total / 2.0;
    double running = 0;
    for (double[] dp : sorted) {
      running += dp[1];
      if (running >= half) {
        return dp[0];
      }
    }
    throw new IllegalStateException("weighted median not reached");
  }

  private static double round(double v) {
    return Math.round(v * 100.0) / 100.0;
  }

  private static double pct(long part, long total) {
    return Math.round(part * 10000.0 / total) / 100.0;
  }

  /** GET with backoff on connection errors, 429 and 5xx; any other status fails at once. */
  private static String get(String url) throws IOException {
    IOException last = null;
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
      conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
      conn.setReadTimeout(READ_TIMEOUT_MS);
      conn.setRequestProperty("User-Agent", USER_AGENT);
      try {
        NetworkOutageWait.connect(conn);
        int status = conn.getResponseCode();
        if (status == HttpURLConnection.HTTP_OK) {
          return readBody(CompleteBody.of(conn));
        }
        IOException failure = new IOException("HTTP " + status + " from " + url);
        if (status != 429 && status < 500) {
          throw new PermanentHttpException(failure.getMessage());
        }
        last = failure;
      } catch (PermanentHttpException e) {
        throw e;
      } catch (IOException e) {
        last = e;
      } finally {
        conn.disconnect();
      }
      LOGGER.warn("Attempt {}/{} failed: {}", attempt, MAX_ATTEMPTS, last.getMessage());
      if (attempt < MAX_ATTEMPTS) {
        try {
          Thread.sleep(BACKOFF_MS * attempt);
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          throw new IOException("interrupted while fetching " + url, ie);
        }
      }
    }
    throw new IOException("Gave up after " + MAX_ATTEMPTS + " attempts: " + url, last);
  }

  /** An HTTP status that retrying cannot change. */
  private static final class PermanentHttpException extends IOException {
    PermanentHttpException(String message) {
      super(message);
    }
  }

  private static String readBody(InputStream in) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[8192];
    int n;
    while ((n = in.read(buf)) != -1) {
      out.write(buf, 0, n);
    }
    return new String(out.toByteArray(), StandardCharsets.UTF_8);
  }
}
