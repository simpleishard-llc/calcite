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

import org.apache.calcite.adapter.file.etl.DimensionConfig;
import org.apache.calcite.adapter.file.etl.DimensionResolver;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.storage.StorageProvider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves the {@code dataset_id} dimension of State Drug Utilization Data: CMS publishes one
 * data.medicaid.gov dataset per year, each with its own id, so the id for the {@code year}
 * dimension is read from the site's DCAT catalog.
 *
 * <p>A year newer than the newest one CMS lists is not published yet and resolves to no value.
 * A year the catalog should have and does not, and a catalog that lists no dataset of the series,
 * both fail.
 */
public class MedicaidSdudDatasetResolver implements DimensionResolver {

  private static final Logger LOGGER = LoggerFactory.getLogger(MedicaidSdudDatasetResolver.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  static final String CATALOG_URL =
      "https://data.medicaid.gov/api/1/metastore/schemas/dataset/items?show-reference-ids=false";
  private static final Pattern TITLE = Pattern.compile("State Drug Utilization Data (\\d{4})");

  /** Year to dataset id, read once per resolver (one resolver per pipeline run). */
  private TreeMap<Integer, String> datasets;

  @Override
  public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    String year = context.get("year");
    if (year == null) {
      throw new IllegalStateException(
          "Dimension '" + dimensionName + "' needs the year dimension declared before it");
    }
    return datasetFor(datasets(), Integer.parseInt(year));
  }

  /** The dataset id of one year, or nothing when the year is newer than any published one. */
  static List<String> datasetFor(TreeMap<Integer, String> datasets, int year) {
    String id = datasets.get(year);
    if (id != null) {
      return Collections.singletonList(id);
    }
    if (year > datasets.lastKey()) {
      LOGGER.info("State Drug Utilization Data {} is not published yet (newest is {})",
          year, datasets.lastKey());
      return Collections.emptyList();
    }
    throw new IllegalStateException("data.medicaid.gov catalog lists no State Drug Utilization "
        + "Data dataset for " + year + " (lists " + datasets.firstKey() + "-" + datasets.lastKey()
        + ")");
  }

  /** Year to dataset id for every State Drug Utilization Data entry of a DCAT item list. */
  static TreeMap<Integer, String> parseCatalog(JsonNode items) {
    TreeMap<Integer, String> byYear = new TreeMap<Integer, String>();
    for (JsonNode item : items) {
      Matcher m = TITLE.matcher(item.path("title").asText());
      if (!m.matches()) {
        continue;
      }
      Integer year = Integer.valueOf(m.group(1));
      String id = item.path("identifier").asText();
      if (id.isEmpty()) {
        throw new IllegalStateException("Catalog entry '" + m.group() + "' has no identifier");
      }
      if (byYear.put(year, id) != null) {
        throw new IllegalStateException("Catalog lists two datasets titled '" + m.group() + "'");
      }
    }
    if (byYear.isEmpty()) {
      throw new IllegalStateException(
          "data.medicaid.gov catalog lists no State Drug Utilization Data dataset");
    }
    return byYear;
  }

  private synchronized TreeMap<Integer, String> datasets() {
    if (datasets == null) {
      try {
        datasets = parseCatalog(fetchCatalog());
      } catch (IOException e) {
        throw new IllegalStateException("Cannot read " + CATALOG_URL, e);
      }
    }
    return datasets;
  }

  private static JsonNode fetchCatalog() throws IOException {
    HttpURLConnection conn =
        (HttpURLConnection) URI.create(CATALOG_URL).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + CATALOG_URL);
    }
    try (InputStream in = conn.getInputStream()) {
      return MAPPER.readTree(in);
    }
  }
}
