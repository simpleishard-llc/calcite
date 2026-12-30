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
package org.apache.calcite.adapter.govdata.fedregister;

import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.HttpSourceConfig;
import org.apache.calcite.adapter.file.etl.RetryableHttp;
import org.apache.calcite.adapter.file.etl.SharedHttpClient;
import org.apache.calcite.adapter.file.etl.VariableResolver;
import org.apache.calcite.adapter.govdata.GovDataException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

/** Reads JSON from Regulations.gov, spaced by {@link RegulationsGovThrottle}. */
final class RegulationsGovClient implements RegulationsGovReader {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final Map<String, String> headers;
  private final HttpSourceConfig.RateLimitConfig rateLimit;
  private final long intervalMs;

  /** A client with the table's own headers, retries and request interval. */
  RegulationsGovClient(EtlPipelineConfig config, Map<String, String> variables, String provider) {
    HttpSourceConfig source = config.getSource();
    this.headers = new LinkedHashMap<String, String>();
    headers.put("Accept", "application/json");
    for (Map.Entry<String, String> e : source.getHeaders().entrySet()) {
      String value = VariableResolver.substitute(e.getValue(), variables);
      if (value.contains("${") || value.isEmpty()) {
        throw new GovDataException(provider + ": header " + e.getKey()
            + " is unresolved; set API_DATA_GOV");
      }
      headers.put(e.getKey(), value);
    }
    this.rateLimit = source.getRateLimit();
    this.intervalMs = RegulationsGovThrottle.intervalMs(source.getParameters(), provider);
  }

  @Override public JsonNode get(String url, boolean allowMissing) throws IOException {
    RegulationsGovThrottle.await(intervalMs);
    return read(url, headers, rateLimit, allowMissing);
  }

  /** One unthrottled read, for a source without the Regulations.gov request limit. */
  static JsonNode read(String url, Map<String, String> headers,
      HttpSourceConfig.RateLimitConfig rateLimit, boolean allowMissing) throws IOException {
    SharedHttpClient.Response conn;
    try {
      conn = RetryableHttp.openWithRetry(url, headers, rateLimit, true);
    } catch (RetryableHttp.HttpStatusException e) {
      if (allowMissing && e.getStatus() == 404) {
        return null;
      }
      throw e;
    }
    try (InputStream in = conn.getInputStream()) {
      return MAPPER.readTree(in);
    } finally {
      conn.disconnect();
    }
  }

  /** The {@code data} array of a list response. */
  static JsonNode data(JsonNode root, String url) {
    JsonNode data = root.get("data");
    if (data == null || !data.isArray()) {
      throw new GovDataException("Regulations.gov response has no data array: " + url);
    }
    return data;
  }

  /** The {@code meta.totalElements} of a list response: how many items match the query. */
  static long total(JsonNode root, String url) {
    JsonNode total = root.path("meta").get("totalElements");
    if (total == null || !total.isIntegralNumber()) {
      throw new GovDataException("Regulations.gov response has no totalElements: " + url);
    }
    return total.asLong();
  }

  /** The id without its final sequence number, which is the docket id. */
  static String docketOf(String id) {
    int sequenceStart = id.lastIndexOf('-');
    if (sequenceStart <= 0) {
      throw new GovDataException("Regulations.gov id '" + id + "' has no sequence number");
    }
    return id.substring(0, sequenceStart);
  }
}
