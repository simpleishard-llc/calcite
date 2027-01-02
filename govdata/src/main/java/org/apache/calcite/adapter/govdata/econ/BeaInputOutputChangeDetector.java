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

import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.PartitionChangeDetector;
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;
import org.apache.calcite.adapter.file.etl.VariableResolver;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;

/**
 * Change detector for {@code input_output_accounts}: asks BEA which data years each InputOutput
 * table has published.
 *
 * <p>A data year newer than every published year is reported as unpublished, which leaves it out
 * of the run, or fails the run when the table already holds it. Any other missing year is an
 * error. A published year is always reloaded, because BEA revises years in place without a
 * signal.
 */
public class BeaInputOutputChangeDetector implements PartitionChangeDetector {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final Map<String, TreeSet<Integer>> published = new HashMap<String, TreeSet<Integer>>();

  /** The BEA read a check makes. */
  interface Source {
    /** The {@code GetParameterValuesFiltered} response listing the years of a table. */
    String years(String tableId) throws IOException;
  }

  @Override public Result check(Request request) throws IOException {
    return check(request, source(request));
  }

  Result check(Request request, Source source) throws IOException {
    Map<String, String> none = Collections.emptyMap();
    for (Map<String, String> unit : request.units()) {
      String tableId = unit.get("table_id");
      String effectiveYear = unit.get("effective_year");
      if (tableId == null || effectiveYear == null) {
        throw new IllegalStateException("input_output_accounts change detection needs the "
            + "table_id and effective_year variables");
      }
      TreeSet<Integer> years = published.get(tableId);
      if (years == null) {
        years = parseYears(tableId, source.years(tableId));
        published.put(tableId, years);
      }
      Integer year = Integer.valueOf(effectiveYear);
      if (!years.contains(year)) {
        if (year > years.last()) {
          return Result.unpublished("BEA InputOutput table " + tableId + " has no year " + year
              + "; the newest is " + years.last());
        }
        throw new IOException("input_output_accounts: BEA table " + tableId + " lists no year "
            + year + ", but lists up to " + years.last());
      }
    }
    return Result.changed("BEA publishes the year; revisions carry no signal", none);
  }

  private static TreeSet<Integer> parseYears(String tableId, String body) throws IOException {
    TreeSet<Integer> years = new TreeSet<Integer>();
    for (JsonNode value : MAPPER.readTree(body).path("BEAAPI").path("Results").path("ParamValue")) {
      years.add(Integer.valueOf(value.path("Key").asText()));
    }
    if (years.isEmpty()) {
      throw new IOException("input_output_accounts: BEA lists no years for table " + tableId
          + ": " + body);
    }
    return years;
  }

  /** BEA as the table's {@code source:} block declares it. */
  private static Source source(Request request) {
    final HttpSourceConfig source = request.config().getSource();
    // Declared as {env:...} so the key is resolved here and never appears in the logged config
    final String apiKey = VariableResolver.substitute(source.getParameters().get("UserID"),
        Collections.<String, String>emptyMap());
    final String dataSet = source.getParameters().get("DataSetName");
    return new Source() {
      @Override public String years(String tableId) throws IOException {
        if (apiKey.isEmpty()) {
          throw new IOException("input_output_accounts: BEA_API_KEY is not set");
        }
        final String url = source.getUrl() + "?method=GetParameterValuesFiltered"
            + "&TargetParameter=Year&ResultFormat=JSON&datasetname=" + dataSet
            + "&TableID=" + tableId
            + "&UserID=" + URLEncoder.encode(apiKey, "UTF-8");
        return NetworkOutageWait.call("GET BEA " + dataSet + " years", () -> {
          try (SharedHttpClient.Response response =
                   RetryableHttp.openWithRetry(url, null, source.getRateLimit(), true);
               InputStream in = response.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
          }
        });
      }
    };
  }
}
