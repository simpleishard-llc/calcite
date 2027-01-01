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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Change detector for {@code income_limits}. HUD publishes no signal for a year's limits, so each
 * check reads every state's summary and compares it with the stored row.
 *
 * <p>HUD answers 400 "Invalid year" for a year whose limits are not published. Such a year is
 * reported as unpublished, which leaves it out of the run, or fails the run when the table already
 * holds it.
 */
public class HudIncomeLimitsChangeDetector implements PartitionChangeDetector {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final List<String> COLUMNS = Arrays.asList("state_abbr", "state_fips",
      "median_income", "il30_4person", "il50_4person", "il80_4person");

  /** The HUD read a check makes. */
  interface Source {
    /** The state's {@code il/statedata} response body. */
    String state(String state) throws IOException;
  }

  @Override public Result check(Request request) throws IOException {
    return check(request, source(request));
  }

  Result check(Request request, Source source) throws IOException {
    Map<String, String> none = new LinkedHashMap<String, String>();
    try {
      if (request.reloading()) {
        source.state(request.units().get(0).get("state"));
        return Result.changed("reload", none);
      }
      Map<String, Map<String, Object>> stored = new HashMap<String, Map<String, Object>>();
      for (Map<String, Object> row : request.storedRows(COLUMNS)) {
        stored.put(String.valueOf(row.get("state_abbr")), row);
      }
      for (Map<String, String> unit : request.units()) {
        String state = unit.get("state");
        Map<String, Object> row = stored.get(state);
        if (row == null) {
          return Result.changed("state " + state + " is not stored", none);
        }
        JsonNode served = served(source.state(state));
        for (String column : COLUMNS) {
          JsonNode value = served.path(column);
          String text = value.isMissingNode() || value.isNull() ? null : value.asText();
          String held = row.get(column) == null ? null : String.valueOf(row.get(column));
          if (!Objects.equals(held, text)) {
            return Result.changed("state " + state + " " + column + " stored=" + held
                + " source=" + text, none);
          }
        }
      }
      return Result.unchanged(request.units().size() + " states match the stored rows", none);
    } catch (HudCountyIncomeLimitsStreamingTransformer.YearNotPublishedException e) {
      return Result.unpublished(e.getMessage());
    }
  }

  /** The row the table would load from {@code body}; a missing node when it would load none. */
  private static JsonNode served(String body) throws IOException {
    return MAPPER.readTree(new HudIncomeLimitsTransformer().transform(body, null)).path(0);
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
      @Override public String state(String state) throws IOException {
        String url = urlTemplate.replace("{state}", state).replace("{year}", year);
        String body = hud.get(url, auth, rateLimit);
        if (body == null) {
          throw new IOException("HTTP 404 from " + url);
        }
        return body;
      }
    };
  }
}
