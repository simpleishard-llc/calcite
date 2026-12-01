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
package org.apache.calcite.adapter.govdata.crime;

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionResolver;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Chooses the NYPD complaint dataset that holds a report year.
 *
 * <p>NYC Open Data splits complaints into a Historic dataset (complete report years) and a
 * Current Year-To-Date dataset. Exactly one of them is read for each year, so a year that moves
 * from the year-to-date dataset into the Historic one replaces its partition instead of being
 * stored twice. Years up to the newest report date in the Historic dataset are read from it, and
 * later years from the year-to-date dataset. The newest report date comes from the dataset's
 * published column statistics, which answer without scanning its ten million rows.
 *
 * <p>Dimension properties: {@code metadataBaseUrl}, {@code historicDataset},
 * {@code currentDataset}.
 */
public class NypdComplaintFeedResolver implements DimensionResolver {
  private static final Logger LOGGER =
      LoggerFactory.getLogger(NypdComplaintFeedResolver.class);

  private static final int CONNECT_TIMEOUT_MS = 30000;
  private static final int READ_TIMEOUT_MS = 180000;
  private static final int MAX_ATTEMPTS = 5;
  private static final long RETRY_BACKOFF_MS = 15000L;

  private final ObjectMapper mapper = new ObjectMapper();

  /** Newest report year of the Historic dataset, by metadata URL. */
  private final Map<String, Integer> lastHistoricYears = new ConcurrentHashMap<String, Integer>();

  @Override public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    String year = context.get("year");
    if (year == null) {
      throw new IllegalStateException("Dimension '" + dimensionName
          + "' must follow a year dimension, got context " + context);
    }
    String historic = property(config, "historicDataset");
    String current = property(config, "currentDataset");
    String url = property(config, "metadataBaseUrl") + "/" + historic + ".json";
    int lastHistoricYear =
        lastHistoricYears.computeIfAbsent(url, u -> lastReportYear(fetch(u)));
    return Collections.singletonList(
        Integer.parseInt(year) <= lastHistoricYear ? historic : current);
  }

  /** Returns the year of the newest {@code rpt_dt} in a dataset's metadata document. */
  static int lastReportYear(JsonNode metadata) {
    for (JsonNode column : metadata.path("columns")) {
      if ("rpt_dt".equals(column.path("fieldName").asText())) {
        String largest = column.path("cachedContents").path("largest").asText();
        if (!largest.matches("\\d{4}-.*")) {
          break;
        }
        return Integer.parseInt(largest.substring(0, 4));
      }
    }
    throw new IllegalStateException("Dataset metadata carries no newest rpt_dt: id="
        + metadata.path("id").asText() + " name=" + metadata.path("name").asText());
  }

  private static String property(DimensionConfig config, String name) {
    String value = config.getProperties().get(name);
    if (value == null || value.isEmpty()) {
      throw new IllegalStateException("Dimension '" + config.getName()
          + "' requires the property '" + name + "'");
    }
    return value;
  }

  /** GETs a metadata document, retrying throttling and server errors before failing. */
  private JsonNode fetch(String url) {
    try {
      for (int attempt = 1;; attempt++) {
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
        conn.setReadTimeout(READ_TIMEOUT_MS);
        try {
          int status = conn.getResponseCode();
          if (status == HttpURLConnection.HTTP_OK) {
            try (InputStream in = conn.getInputStream()) {
              return mapper.readTree(in);
            }
          }
          if (!isRetryable(status) || attempt == MAX_ATTEMPTS) {
            throw new IOException("HTTP " + status + " after " + attempt + " attempt(s) from "
                + url);
          }
          LOGGER.warn("HTTP {} from {} (attempt {} of {}); retrying", status, url, attempt,
              MAX_ATTEMPTS);
        } finally {
          conn.disconnect();
        }
        pause(RETRY_BACKOFF_MS * attempt);
      }
    } catch (IOException e) {
      throw new UncheckedIOException("NYPD complaint dataset metadata read failed: " + url, e);
    }
  }

  static boolean isRetryable(int status) {
    return status == 429 || status >= 500;
  }

  private static void pause(long millis) {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while retrying the NYPD dataset metadata read", e);
    }
  }
}
