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

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.HttpSource;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Builds the {@code cdo_stations} table: one row per station, in the station's own state.
 *
 * <p>NOAA CDO's {@code locationid=FIPS:<state>} filter also returns stations just across the
 * border (and, for radar sites, in every state in range), so the state that was requested is not
 * the station's state and one station comes back under several states. This provider reads the
 * table's HTTP source once per state, emits each station id the first time it is seen, and sets
 * {@code state_fips} from the station itself:
 *
 * <ul>
 *   <li>{@code GHCND:} ids take the state in {@code ghcnd-stations.txt}
 *       ({@link GhcndStationStates}), as the other weather tables do. Ids that file assigns no
 *       state to (Canadian and Mexican stations) are not included.</li>
 *   <li>Other networks are not listed in that file; they take the state code CDO publishes at the
 *       end of the station name ({@code "ADDISON, AL US"}). A name without one
 *       ({@code "MIDDLETON ISLAND, US"}) takes the state whose query lists the station, which
 *       must be the only one; these rows are emitted after every state has been read.</li>
 * </ul>
 */
public class CdoStationDataProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(CdoStationDataProvider.class);

  private static final String GHCND_PREFIX = "GHCND:";

  /** State code closing a CDO station name, optionally followed by a country code. */
  private static final Pattern NAME_STATE = Pattern.compile(", ([A-Z]{2})(?: [A-Z]{2})?\\s*$");

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    List<String> stateCodes = new ArrayList<String>(
        new TreeSet<String>(GhcndStationTransformer.STATE_FIPS.values()));
    HttpSource source = new HttpSource(config.getSource(), config.getHooks());
    return new StationIterator(source, config.getSource().getRateLimit(), variables, stateCodes);
  }

  /**
   * Returns the 2-digit FIPS of the US state code closing a CDO station name, or null when the
   * name does not end in one.
   */
  static String stateFipsFromName(String stationName) {
    if (stationName == null) {
      return null;
    }
    Matcher matcher = NAME_STATE.matcher(stationName);
    return matcher.find() ? GhcndStationTransformer.STATE_FIPS.get(matcher.group(1)) : null;
  }

  /** Streams the per-state responses, keeping only the ids of the stations already seen. */
  private static final class StationIterator implements Iterator<Map<String, Object>>, Closeable {
    private final HttpSource source;
    private final HttpSourceConfig.RateLimitConfig rateLimit;
    private final Map<String, String> variables;
    private final Iterator<String> requestStates;
    private final Set<String> seen = new HashSet<String>();
    /** Stations whose name carries no state, by id, awaiting the end of the state queries. */
    private final Map<String, Map<String, Object>> unnamed =
        new LinkedHashMap<String, Map<String, Object>>();
    private Iterator<Map<String, Object>> remaining;
    private Iterator<Map<String, Object>> current;
    private String currentState;
    private long currentRows;
    private long withoutState;
    private Map<String, Object> next;

    StationIterator(HttpSource source, HttpSourceConfig.RateLimitConfig rateLimit,
        Map<String, String> variables, List<String> stateCodes) {
      this.source = source;
      this.rateLimit = rateLimit;
      this.variables = variables;
      this.requestStates = stateCodes.iterator();
    }

    @Override public boolean hasNext() {
      try {
        while (next == null) {
          if (current != null && current.hasNext()) {
            accept(current.next());
          } else if (!advanceState()) {
            if (remaining == null) {
              remaining = unnamed.values().iterator();
            }
            if (!remaining.hasNext()) {
              return false;
            }
            next = remaining.next();
          }
        }
        return true;
      } catch (IOException e) {
        throw new RuntimeException("CDO stations: fetch failed for state_fips=" + currentState, e);
      }
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      Map<String, Object> row = next;
      next = null;
      return row;
    }

    private boolean advanceState() throws IOException {
      if (current != null && currentRows == 0) {
        // The write replaces whole state partitions, so an empty answer would drop stations.
        throw new IOException("CDO returned no stations for state_fips=" + currentState);
      }
      close();
      if (!requestStates.hasNext()) {
        if (remaining == null) {
          LOGGER.info("CDO stations: {} distinct stations, {} without a US state, {} placed by "
              + "the query that lists them", seen.size(), withoutState, unnamed.size());
        }
        return false;
      }
      currentState = requestStates.next();
      currentRows = 0;
      Map<String, String> request = new HashMap<String, String>(variables);
      request.put("state_fips", currentState);
      current = source.fetch(request);
      return true;
    }

    private void accept(Map<String, Object> record) throws IOException {
      currentRows++;
      String stationId = (String) record.get("station_id");
      if (stationId == null) {
        throw new IOException("CDO station without an id for state_fips=" + currentState);
      }
      if (!seen.add(stationId)) {
        if (unnamed.containsKey(stationId)) {
          throw new IOException("CDO station " + stationId + " names no state and is listed under"
              + " state_fips=" + unnamed.get(stationId).get("state_fips") + " and "
              + currentState);
        }
        return;
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>(record);
      if (stationId.startsWith(GHCND_PREFIX)) {
        String stateFips = GhcndStationStates.stateFips(
            stationId.substring(GHCND_PREFIX.length()), rateLimit);
        if (stateFips == null) {
          withoutState++;
          return;
        }
        row.put("state_fips", stateFips);
        next = row;
        return;
      }
      String stateFips = stateFipsFromName((String) record.get("station_name"));
      if (stateFips == null) {
        row.put("state_fips", currentState);
        unnamed.put(stationId, row);
        return;
      }
      row.put("state_fips", stateFips);
      next = row;
    }

    @Override public void close() throws IOException {
      Iterator<Map<String, Object>> open = current;
      current = null;
      if (open instanceof Closeable) {
        ((Closeable) open).close();
      }
    }
  }
}
