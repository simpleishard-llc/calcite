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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves the {@code partition_file} dimension for openFDA bulk ingestion to the list of
 * partition ZIP URLs published in {@code download.json}.
 *
 * <p>The file list does not depend on the run's year window. Each openFDA table is a full
 * snapshot that replaces its single partition on commit, so the table holds exactly the files
 * resolved here. The only bound is the dimension's {@code minYear} property, a fixed coverage
 * floor on the {@code /YYYYqN/} publication quarter; files without a year segment are always
 * kept.
 *
 * <p>When the {@code dqMode} property is {@code true}, the list is reduced to the first file of
 * {@code dqSampleYears} publication years spread evenly from the oldest to the newest, so a DQ
 * run covers the whole span without downloading the full export. A year's first file is a full
 * one; its last holds only the remainder.
 *
 * <p>When the {@code groupByQuarter} property is {@code true}, the values are the directory
 * URLs of the selected files, one per publication quarter plus one for the files with no
 * quarter, for a transformer that has to read a quarter's files together.
 *
 * <p>openFDA splits each endpoint into pre-built JSON ZIP partitions on the unthrottled
 * {@code download.open.fda.gov} host (no API key, no 25k skip cap). The file count per
 * quarter is not predictable (5-of-5 in 2004, ~30-of-30 today), so the URLs cannot be
 * templated — they must be read from {@code download.json}.
 *
 * <p>Endpoint defaults to {@code drug.event} (FAERS); override with the dimension's
 * {@code endpoint} property (e.g. {@code drug.ndc}). Newest partitions are returned first so
 * recent data processes first.
 */
public class OpenFdaPartitionResolver implements DimensionResolver {

  private static final Logger LOGGER = LoggerFactory.getLogger(OpenFdaPartitionResolver.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  static final String DOWNLOAD_JSON = "https://api.fda.gov/download.json";
  private static final Pattern YEAR_QUARTER = Pattern.compile("/(\\d{4})q[1-4]/");

  @Override
  public List<String> resolve(String dimensionName, DimensionConfig config,
      Map<String, String> context, StorageProvider storageProvider) {
    String endpoint = endpointFor(config);
    try {
      List<String> files = resolveFiles(MAPPER.readTree(downloadBytes(DOWNLOAD_JSON)),
          endpoint, config);
      LOGGER.info("OpenFdaPartitionResolver: endpoint={} -> {} partition files",
          endpoint, files.size());
      return files;
    } catch (Exception e) {
      // A download.json fetch/parse failure is not "this endpoint has no partitions" -- it
      // means we couldn't even check. Returning empty here would silently produce a 0-row
      // table with no error surfaced (DimensionIterator treats an empty resolve() result as
      // "skip this dimension", not a failure). Let the caller's resolveCustomWithContext
      // wrap and surface this loudly instead.
      throw new RuntimeException(
          "OpenFdaPartitionResolver: failed to resolve partitions for '" + endpoint + "'", e);
    }
  }

  /**
   * The values to load for a dimension: the partition files with the floor and the DQ sample
   * applied, or, when the dimension sets {@code groupByQuarter}, the quarter directories that
   * hold them.
   */
  static List<String> resolveFiles(JsonNode downloadJson, String endpoint,
      DimensionConfig config) {
    List<String> files = selectFiles(downloadJson, endpoint, config);
    if (!"true".equalsIgnoreCase(property(config, "groupByQuarter"))) {
      return files;
    }
    Set<String> directories = new LinkedHashSet<String>();
    for (String file : files) {
      directories.add(directoryOf(file));
    }
    return new ArrayList<String>(directories);
  }

  /** Every file {@code download.json} publishes in one quarter directory, in path order. */
  static List<String> filesInDirectory(JsonNode downloadJson, String endpoint,
      String directory) {
    List<String> files = new ArrayList<String>();
    for (String file : partitionFiles(downloadJson, endpoint, null)) {
      if (directoryOf(file).equals(directory)) {
        files.add(file);
      }
    }
    Collections.sort(files);
    return files;
  }

  private static String directoryOf(String file) {
    return file.substring(0, file.lastIndexOf('/') + 1);
  }

  /** The files to load for a dimension: floor applied, then the DQ sample when active. */
  private static List<String> selectFiles(JsonNode downloadJson, String endpoint,
      DimensionConfig config) {
    String minYear = property(config, "minYear");
    List<String> files = partitionFiles(downloadJson, endpoint,
        minYear == null ? null : Integer.valueOf(minYear));
    if (!"true".equalsIgnoreCase(property(config, "dqMode"))) {
      return files;
    }
    String sampleYears = property(config, "dqSampleYears");
    if (sampleYears == null) {
      throw new IllegalStateException(
          "OpenFDA partition dimension sets dqMode without dqSampleYears");
    }
    return sampleAcrossYears(files, Integer.parseInt(sampleYears));
  }

  /**
   * The endpoint's partition file URLs from a parsed {@code download.json}, newest first,
   * without those published in a quarter before {@code minYear} (null keeps every file).
   */
  static List<String> partitionFiles(JsonNode downloadJson, String endpoint, Integer minYear) {
    JsonNode node = downloadJson;
    for (String segment : endpoint.split("\\.")) {
      node = node.path(segment);
    }
    JsonNode partitions = node.path("partitions");
    if (!partitions.isArray() || partitions.size() == 0) {
      LOGGER.warn("OpenFdaPartitionResolver: no partitions for endpoint '{}' in {}",
          endpoint, DOWNLOAD_JSON);
      return new ArrayList<String>();
    }
    List<String> files = new ArrayList<String>();
    for (JsonNode part : partitions) {
      String file = part.path("file").asText(null);
      if (file == null || file.isEmpty()) {
        continue;
      }
      Integer year = publicationYear(file);
      if (minYear != null && year != null && year < minYear) {
        continue;
      }
      files.add(file);
    }
    // Newest first (descending file path sorts quarters/sequence in chronological order).
    Collections.sort(files, Collections.reverseOrder());
    return files;
  }

  /**
   * The first file of each of {@code count} publication years, evenly spaced over the years
   * present and including the oldest and the newest, newest first. {@code newestFirst} is in
   * resolver order.
   */
  private static List<String> sampleAcrossYears(List<String> newestFirst, int count) {
    if (count < 2) {
      throw new IllegalArgumentException("dqSampleYears must be at least 2, got " + count);
    }
    TreeMap<Integer, String> firstOfYear = new TreeMap<Integer, String>();
    for (String file : newestFirst) {
      Integer year = publicationYear(file);
      if (year != null) {
        // Newest-first order, so the last put for a year is that year's first file.
        firstOfYear.put(year, file);
      }
    }
    List<String> perYear = new ArrayList<String>(firstOfYear.values());
    if (perYear.size() <= count) {
      Collections.reverse(perYear);
      return perYear;
    }
    List<String> sample = new ArrayList<String>();
    for (int i = count - 1; i >= 0; i--) {
      sample.add(perYear.get(i * (perYear.size() - 1) / (count - 1)));
    }
    return sample;
  }

  private static Integer publicationYear(String file) {
    Matcher m = YEAR_QUARTER.matcher(file);
    return m.find() ? Integer.valueOf(m.group(1)) : null;
  }

  private static String property(DimensionConfig config, String name) {
    if (config != null && config.getProperties() != null) {
      String value = config.getProperties().get(name);
      if (value != null && !value.trim().isEmpty()) {
        return value.trim();
      }
    }
    return null;
  }

  private static String endpointFor(DimensionConfig config) {
    String endpoint = property(config, "endpoint");
    return endpoint == null ? "results.drug.event" : endpoint;
  }

  private static byte[] downloadBytes(String url) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(120000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    InputStream is = conn.getInputStream();
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    try {
      byte[] buf = new byte[65536];
      int len;
      while ((len = is.read(buf)) > 0) {
        baos.write(buf, 0, len);
      }
    } finally {
      is.close();
    }
    return baos.toByteArray();
  }
}
