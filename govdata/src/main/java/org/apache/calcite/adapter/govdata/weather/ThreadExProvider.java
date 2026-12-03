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
package org.apache.calcite.adapter.govdata.weather;

import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.PipelineClock;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * The NOAA Regional Climate Centers' ThreadEx threaded city stations, from the ACIS web services
 * (keyless). One class serves two tables: {@code threadex_stations} (one row per thread with its
 * periods of record) and {@code threadex_daily} (one calendar year of daily observations per
 * batch).
 *
 * <p>The threads are the stations whose ids carry network type 9 (for example {@code "PHLthr 9"});
 * their ids are listed first, because asking ACIS for periods of record across every station of
 * every state takes minutes. Listing the ids alone still takes over a minute and a half, so the
 * list is fetched once a day per JVM and shared by every batch.
 *
 * <p>Daily data takes two requests per year: {@code StnMeta} for the list of threaded station
 * ids, then one {@code MultiStnData} POST for all of them. {@code MultiStnData} returns each
 * station's values as an array with one entry per day of the requested range and no dates, so
 * dates are derived from the range start and the array length is checked against it.
 *
 * <p>Value codes: {@code M} missing; {@code T} trace (stored as 0 with the trace flag);
 * {@code S} amount included in a later day's multi-day total (stored as null with the accumulated
 * flag); a number or {@code T} with an {@code A} suffix is that multi-day total (stored with the
 * accumulated flag). Temperatures carry only numbers or {@code M}.
 */
public class ThreadExProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(ThreadExProvider.class);

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String STN_META_URL = "https://data.rcc-acis.org/StnMeta";
  private static final String MULTI_STN_URL = "https://data.rcc-acis.org/MultiStnData";

  private static final long READ_TIMEOUT_MS = 600_000L;

  /** Network-type suffix ACIS puts on a ThreadEx station id. */
  private static final String THREAD_SUFFIX = " 9";

  /** Element names in the order requested, which is also the order of the response arrays. */
  static final String[] ELEMENTS = {"maxt", "mint", "avgt", "pcpn", "snow", "snwd"};

  /** Output column prefix for each of {@link #ELEMENTS}. */
  private static final String[] COLUMN_PREFIXES = {
      "tmax", "tmin", "tavg", "pcpn", "snow", "snwd"};

  /** Thread ids and the day they were listed; guarded by {@link #IDS_LOCK}. */
  private static String listedIds;
  private static LocalDate listedOn;
  private static final Object IDS_LOCK = new Object();

  /** Postal code to state FIPS for every state and territory that has a ThreadEx station. */
  static final Map<String, String> STATE_FIPS = buildStateFips();

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    HttpSourceConfig.RateLimitConfig rateLimit = config.getSource().getRateLimit();
    if ("threadex_stations".equals(config.getName())) {
      return fetchStations(rawCache, PipelineClock.today(), rateLimit).iterator();
    }
    String yearValue = variables.get("year");
    if (yearValue == null) {
      throw new IOException("ThreadExProvider requires the 'year' dimension");
    }
    int year = Integer.parseInt(yearValue);
    LocalDate today = PipelineClock.today();
    LocalDate start = LocalDate.of(year, 1, 1);
    LocalDate end = year == today.getYear() ? today : LocalDate.of(year, 12, 31);
    String stamp = cacheStamp(year, today);

    String ids = stationIds(rawCache, today, rateLimit);

    ObjectNode request = MAPPER.createObjectNode();
    request.put("sids", ids);
    request.put("sdate", start.toString());
    request.put("edate", end.toString());
    ArrayNode elems = request.putArray("elems");
    for (String element : ELEMENTS) {
      elems.addObject().put("name", element);
    }
    request.putArray("meta").add("name").add("state").add("sids");

    // The station set is part of the key: a response cached for a smaller set is a different one.
    JsonNode response = readJson(rawCache,
        MULTI_STN_URL + "?year=" + year + "&stations=" + ids.hashCode() + stamp, MULTI_STN_URL,
        MAPPER.writeValueAsString(request), rateLimit);
    JsonNode stations = response.get("data");
    if (stations == null || !stations.isArray()) {
      throw new IOException("ThreadEx: MultiStnData for " + year + " has no 'data' array: "
          + response.path("error").asText());
    }
    LOGGER.info("ThreadEx year={}: {} stations, {} to {}", year, stations.size(), start, end);
    return new RowIterator(stations, start, (int) (end.toEpochDay() - start.toEpochDay()) + 1);
  }

  private static List<Map<String, Object>> fetchStations(RawCache rawCache, LocalDate today,
      HttpSourceConfig.RateLimitConfig rateLimit) throws IOException {
    String stamp = "&asof=" + today;
    ObjectNode request = MAPPER.createObjectNode();
    String ids = stationIds(rawCache, today, rateLimit);
    request.put("sids", ids);
    request.putArray("meta").add("name").add("state").add("sids").add("valid_daterange");
    request.put("elems", String.join(",", ELEMENTS));
    return stationRows(
        metaArray(rawCache, STN_META_URL + "?periods&stations=" + ids.hashCode() + stamp, request,
            rateLimit));
  }

  private static JsonNode metaArray(RawCache rawCache, String cacheKey, ObjectNode request,
      HttpSourceConfig.RateLimitConfig rateLimit) throws IOException {
    JsonNode response = readJson(rawCache, cacheKey, STN_META_URL,
        MAPPER.writeValueAsString(request), rateLimit);
    JsonNode meta = response.get("meta");
    if (meta == null || !meta.isArray()) {
      throw new IOException("ThreadEx: StnMeta has no 'meta' array: "
          + response.path("error").asText());
    }
    return meta;
  }

  /**
   * Suffix that keys the raw cache. ACIS appends to the current year daily and corrects the
   * previous year, and a cache entry is never overwritten, so those two years are stamped with
   * the date. An older year has no stamp.
   */
  static String cacheStamp(int year, LocalDate today) {
    return year < today.getYear() - 1 ? "" : "&asof=" + today;
  }

  private static String stationIds(RawCache rawCache, LocalDate today,
      HttpSourceConfig.RateLimitConfig rateLimit) throws IOException {
    synchronized (IDS_LOCK) {
      if (today.equals(listedOn)) {
        return listedIds;
      }
      ObjectNode request = MAPPER.createObjectNode();
      String states = String.join(",", STATE_FIPS.keySet());
      request.put("state", states);
      request.putArray("meta").add("sids");
      JsonNode meta = metaArray(rawCache,
          STN_META_URL + "?threads&states=" + states.hashCode() + "&asof=" + today, request,
          rateLimit);
      StringBuilder ids = new StringBuilder();
      for (JsonNode station : meta) {
        String id = threadedId(station);
        if (id != null) {
          ids.append(ids.length() == 0 ? "" : ",").append(id);
        }
      }
      if (ids.length() == 0) {
        throw new IOException("ThreadEx: StnMeta lists no threaded station");
      }
      listedIds = ids.toString();
      listedOn = today;
      return listedIds;
    }
  }

  /** One {@code threadex_stations} row per threaded entry of a {@code StnMeta} 'meta' array. */
  static List<Map<String, Object>> stationRows(JsonNode meta) {
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    for (JsonNode station : meta) {
      String stationId = threadedId(station);
      if (stationId == null) {
        continue;
      }
      String state = station.path("state").asText();
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("station_id", stationId);
      row.put("station_name", station.path("name").asText());
      row.put("state_abbr", state);
      row.put("state_fips", stateFips(state, stationId));
      JsonNode ranges = station.path("valid_daterange");
      if (ranges.size() != ELEMENTS.length) {
        throw new IllegalStateException("ThreadEx: " + stationId + " has " + ranges.size()
            + " date ranges, expected " + ELEMENTS.length);
      }
      for (int i = 0; i < ELEMENTS.length; i++) {
        // An element the thread never observed has an empty range.
        JsonNode range = ranges.get(i);
        if (range.size() == 2) {
          row.put(COLUMN_PREFIXES[i] + "_first_date", range.get(0).asText());
          row.put(COLUMN_PREFIXES[i] + "_last_date", range.get(1).asText());
        } else {
          row.put(COLUMN_PREFIXES[i] + "_first_date", null);
          row.put(COLUMN_PREFIXES[i] + "_last_date", null);
        }
      }
      out.add(row);
    }
    if (out.isEmpty()) {
      throw new IllegalStateException("ThreadEx: StnMeta response lists no threaded station");
    }
    return out;
  }

  /** The ThreadEx id (e.g. {@code PHLthr}) of a station entry, or null if it is not a thread. */
  static String threadedId(JsonNode station) {
    for (JsonNode sid : station.path("sids")) {
      String text = sid.asText();
      if (text.endsWith(THREAD_SUFFIX)) {
        return text.substring(0, text.length() - THREAD_SUFFIX.length());
      }
    }
    return null;
  }

  static String stateFips(String stateAbbr, String stationId) {
    String fips = STATE_FIPS.get(stateAbbr);
    if (fips == null) {
      throw new IllegalStateException("ThreadEx: " + stationId + " has unknown state '"
          + stateAbbr + "'");
    }
    return fips;
  }

  private static Map<String, String> buildStateFips() {
    String pairs = "AL01 AK02 AZ04 AR05 CA06 CO08 CT09 DE10 DC11 FL12 GA13 HI15 ID16 IL17 IN18 "
        + "IA19 KS20 KY21 LA22 ME23 MD24 MA25 MI26 MN27 MS28 MO29 MT30 NE31 NV32 NH33 NJ34 "
        + "NM35 NY36 NC37 ND38 OH39 OK40 OR41 PA42 RI44 SC45 SD46 TN47 TX48 UT49 VT50 VA51 "
        + "WA53 WV54 WI55 WY56 AS60 FM64 GU66 MH68 MP69 PW70 PR72 UM74 VI78";
    Map<String, String> map = new LinkedHashMap<String, String>();
    for (String pair : pairs.split(" ")) {
      map.put(pair.substring(0, 2), pair.substring(2));
    }
    return Collections.unmodifiableMap(new HashMap<String, String>(map));
  }

  private static JsonNode readJson(RawCache rawCache, String cacheKey, String url, String body,
      HttpSourceConfig.RateLimitConfig rateLimit) throws IOException {
    try (InputStream in = rawCache.openStream(cacheKey, () -> post(url, body, rateLimit))) {
      return MAPPER.readTree(in);
    }
  }

  /** POSTs a JSON body and returns the whole response, retrying 429, 5xx and I/O failures. */
  private static InputStream post(String url, String body,
      HttpSourceConfig.RateLimitConfig rateLimit) throws IOException {
    int maxRetries = rateLimit.getMaxRetries();
    for (int attempt = 0;; attempt++) {
      try {
        SharedHttpClient.Response response = SharedHttpClient.execute(
            new SharedHttpClient.Request("POST", url)
                .setRequestProperty("User-Agent", "calcite-govdata")
                .setRequestProperty("Content-Type", "application/json")
                .setBody(body.getBytes(StandardCharsets.UTF_8))
                .setReadTimeoutMs(READ_TIMEOUT_MS));
        int status = response.getResponseCode();
        if (status != 200) {
          response.disconnect();
          throw new RetryableHttp.HttpStatusException(status, "HTTP " + status + " from " + url);
        }
        try (InputStream in = response.getInputStream()) {
          return new ByteArrayInputStream(in.readAllBytes());
        }
      } catch (IOException e) {
        boolean permanent = e instanceof RetryableHttp.HttpStatusException
            && ((RetryableHttp.HttpStatusException) e).getStatus() < 500
            && ((RetryableHttp.HttpStatusException) e).getStatus() != 429;
        if (permanent || attempt >= maxRetries) {
          throw e;
        }
        LOGGER.warn("ThreadEx: attempt {}/{} failed for {}: {}", attempt + 1, maxRetries + 1,
            url, e.getMessage());
        RetryableHttp.backoffBeforeRetry(attempt, rateLimit);
      }
    }
  }

  /** One row per station-day that has at least one reported value, built station by station. */
  static final class RowIterator implements Iterator<Map<String, Object>> {
    private final Iterator<JsonNode> stations;
    private final LocalDate start;
    private final int days;
    private JsonNode station;
    private String stationId;
    private String stationName;
    private String stateAbbr;
    private String stateFips;
    private int day;
    private Map<String, Object> next;

    RowIterator(JsonNode stationArray, LocalDate start, int days) {
      this.stations = stationArray.elements();
      this.start = start;
      this.days = days;
      this.next = advance();
    }

    @Override public boolean hasNext() {
      return next != null;
    }

    @Override public Map<String, Object> next() {
      if (next == null) {
        throw new NoSuchElementException();
      }
      Map<String, Object> row = next;
      next = advance();
      return row;
    }

    private Map<String, Object> advance() {
      while (true) {
        if (station == null || day >= days) {
          if (!stations.hasNext()) {
            return null;
          }
          openStation(stations.next());
        }
        int index = day++;
        Map<String, Object> row = row(station.get(index), start.plusDays(index));
        if (row != null) {
          return row;
        }
      }
    }

    private void openStation(JsonNode entry) {
      JsonNode meta = entry.path("meta");
      stationId = threadedId(meta);
      if (stationId == null) {
        throw new IllegalStateException("ThreadEx: station without a threaded id: " + meta);
      }
      stationName = meta.path("name").asText();
      stateAbbr = meta.path("state").asText();
      stateFips = stateFips(stateAbbr, stationId);
      station = entry.path("data");
      if (station.size() != days) {
        throw new IllegalStateException("ThreadEx: " + stationId + " returned " + station.size()
            + " days from " + start + ", expected " + days);
      }
      day = 0;
    }

    private Map<String, Object> row(JsonNode values, LocalDate date) {
      if (values.size() != ELEMENTS.length) {
        throw new IllegalStateException("ThreadEx: " + stationId + " " + date + " has "
            + values.size() + " values");
      }
      boolean reported = false;
      for (JsonNode value : values) {
        reported |= !"M".equals(value.asText());
      }
      if (!reported) {
        return null;
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put("station_id", stationId);
      row.put("station_name", stationName);
      row.put("state_abbr", stateAbbr);
      row.put("state_fips", stateFips);
      row.put("date", date.toString());
      row.put("year", date.getYear());
      row.put("month", date.getMonthValue());
      row.put("day", date.getDayOfMonth());
      row.put("tmax_f", temperature(values.get(0).asText(), date));
      row.put("tmin_f", temperature(values.get(1).asText(), date));
      row.put("tavg_f", temperature(values.get(2).asText(), date));
      putAmount(row, "pcpn", "pcpn_in", values.get(3).asText(), date);
      putAmount(row, "snow", "snow_in", values.get(4).asText(), date);
      putAmount(row, "snwd", "snwd_in", values.get(5).asText(), date);
      return row;
    }

    private Double temperature(String value, LocalDate date) {
      return "M".equals(value) ? null : number(value, date);
    }

    private void putAmount(Map<String, Object> row, String prefix, String column, String value,
        LocalDate date) {
      Double amount = null;
      boolean trace = false;
      boolean accumulated = false;
      if ("S".equals(value)) {
        accumulated = true;
      } else if (!"M".equals(value)) {
        String body = value;
        if (body.endsWith("A")) {
          accumulated = true;
          body = body.substring(0, body.length() - 1);
        }
        if ("T".equals(body)) {
          trace = true;
          amount = 0.0;
        } else {
          amount = number(body, date);
        }
      }
      row.put(column, amount);
      row.put(prefix + "_trace", trace);
      row.put(prefix + "_accumulated", accumulated);
    }

    private double number(String value, LocalDate date) {
      try {
        return Double.parseDouble(value);
      } catch (NumberFormatException e) {
        throw new IllegalStateException("ThreadEx: unrecognized value '" + value + "' for "
            + stationId + " on " + date, e);
      }
    }
  }
}
