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
package org.apache.calcite.adapter.govdata.housing;

import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.PartitionChangeDetector;
import org.apache.calcite.adapter.file.etl.VariableResolver;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Change detector for {@code income_limits_county}. HUD publishes no signal for a year's limits
 * and one request returns one area, so each check reads every state's area list and the areas of
 * one of {@value #SLICES} fixed slices, and compares both with the stored rows. The slice checked
 * longest ago goes next, so every area is compared within {@value #SLICES} successful checks.
 *
 * <p>Before a year is loaded, one area is read: HUD answers 400 "Invalid year" for a year whose
 * limits are not published, while still listing its areas.
 */
public class HudCountyIncomeLimitsChangeDetector implements PartitionChangeDetector {

  static final int SLICES = 16;

  private static final List<String> COLUMNS = Arrays.asList("hud_area_code", "state_fips",
      "county_fips", "county_name", "metro_status", "metro_name", "area_name", "median_income",
      "il30_4person", "il50_4person", "il80_4person");

  /** The two HUD reads a check makes. */
  interface Source {
    List<String> areaCodes(String state) throws IOException;

    /** The row of one area, or null when HUD publishes no record for it. */
    Map<String, Object> area(String fips) throws IOException;
  }

  @Override public Result check(Request request) throws IOException {
    return check(request, source(request));
  }

  Result check(Request request, Source source) throws IOException {
    if (request.reloading()) {
      List<String> areas = source.areaCodes(request.units().get(0).get("state"));
      if (!areas.isEmpty()) {
        try {
          source.area(areas.get(0));
        } catch (HudCountyIncomeLimitsStreamingTransformer.YearNotPublishedException e) {
          return Result.unpublished(e.getMessage());
        }
      }
      Map<String, String> all = new LinkedHashMap<String, String>();
      for (int slice = 0; slice < SLICES; slice++) {
        all.put(token(slice), "0");
      }
      return Result.changed("reload", all);
    }

    Map<String, Map<String, Object>> stored = new HashMap<String, Map<String, Object>>();
    for (Map<String, Object> row : request.storedRows(COLUMNS)) {
      stored.put(String.valueOf(row.get("hud_area_code")), row);
    }
    Set<String> listed = new LinkedHashSet<String>();
    for (Map<String, String> unit : request.units()) {
      listed.addAll(source.areaCodes(unit.get("state")));
    }
    Map<String, String> none = new LinkedHashMap<String, String>();
    List<String> dropped = new ArrayList<String>(stored.keySet());
    dropped.removeAll(listed);
    if (!dropped.isEmpty()) {
      return Result.changed(dropped.size() + " stored area(s) are no longer listed, first "
          + dropped.get(0), none);
    }
    // A listed area without a stored row is either new or one HUD has no record for.
    for (String fips : listed) {
      if (!stored.containsKey(fips) && source.area(fips) != null) {
        return Result.changed("area " + fips + " is listed and not stored", none);
      }
    }

    int slice = oldestSlice(request);
    int compared = 0;
    for (String fips : listed) {
      Map<String, Object> row = stored.get(fips);
      if (row == null || sliceOf(fips) != slice) {
        continue;
      }
      Map<String, Object> served = source.area(fips);
      if (served == null) {
        return Result.changed("area " + fips + " has no record at HUD any more", none);
      }
      for (String column : COLUMNS) {
        if (!Objects.equals(text(row.get(column)), text(served.get(column)))) {
          return Result.changed("area " + fips + " " + column + " stored=" + row.get(column)
              + " source=" + served.get(column), none);
        }
      }
      compared++;
    }
    Map<String, String> checked = new LinkedHashMap<String, String>();
    checked.put(token(slice), String.valueOf(lastTurn(request) + 1));
    return Result.unchanged(listed.size() + " listed areas and slice " + slice + " (" + compared
        + " areas) match the stored rows", checked);
  }

  static int sliceOf(String fips) {
    return Math.floorMod(fips.hashCode(), SLICES);
  }

  /** Names the turn at which a slice was last compared; 0 for a slice only reloaded. */
  private static String token(int slice) {
    return "slice" + slice + ".turn";
  }

  private static long turn(Request request, int slice) {
    String turn = request.token(token(slice));
    return turn == null ? 0L : Long.parseLong(turn);
  }

  /** The slice compared longest ago, the lowest of those that tie. */
  private static int oldestSlice(Request request) {
    int oldest = 0;
    for (int slice = 1; slice < SLICES; slice++) {
      if (turn(request, slice) < turn(request, oldest)) {
        oldest = slice;
      }
    }
    return oldest;
  }

  private static long lastTurn(Request request) {
    long last = 0L;
    for (int slice = 0; slice < SLICES; slice++) {
      last = Math.max(last, turn(request, slice));
    }
    return last;
  }

  private static String text(Object value) {
    return value == null ? null : String.valueOf(value);
  }

  /** HUD as the table's {@code source:} block declares it. */
  private static Source source(Request request) {
    HttpSourceConfig source = request.config().getSource();
    final String auth = VariableResolver.resolveEnvVars(source.getHeaders().get("Authorization"));
    final HttpSourceConfig.RateLimitConfig rateLimit = source.getRateLimit();
    final String urlTemplate = source.getUrl();
    final String year = String.valueOf(request.year());
    final HudCountyIncomeLimitsStreamingTransformer hud =
        new HudCountyIncomeLimitsStreamingTransformer();
    return new Source() {
      @Override public List<String> areaCodes(String state) throws IOException {
        return hud.fetchAreaCodes(listUrl(state), auth, state, year, rateLimit);
      }

      @Override public Map<String, Object> area(String fips) throws IOException {
        String state = request.units().get(0).get("state");
        return hud.fetchArea(HudCountyIncomeLimitsStreamingTransformer.dataBase(listUrl(state)),
            fips, year, auth, rateLimit);
      }

      private String listUrl(String state) {
        return urlTemplate.replace("{state}", state).replace("{year}", year);
      }
    };
  }
}
