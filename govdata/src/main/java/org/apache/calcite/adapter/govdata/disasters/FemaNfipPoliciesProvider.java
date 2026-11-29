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
package org.apache.calcite.adapter.govdata.disasters;

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RawCache;
import org.apache.calcite.adapter.govdata.housing.HmdaLoanLevelAggregateProvider.ResumableHttpStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Properties;

/**
 * DataProvider for {@code disasters.nfip_policies}: the OpenFEMA {@code NfipPolicies} v3 dataset,
 * one row per policy term (about 75 million rows).
 *
 * <p>The dataset is read from the single Parquet file OpenFEMA publishes (about 2.5 GB), not
 * paged through the API at 1,000 rows a request. The file goes through the pipeline's
 * {@link RawCache} under a key carrying its {@code ETag}, so every year batch of one publication
 * shares one download and a new publication is downloaded again. Each batch streams the rows of
 * one policy effective year out of a local copy with an embedded DuckDB query; the year is never
 * held in the JVM as a whole.
 *
 * <p>County and tract. The file carries no county code, only {@code censusGeoid}: the census block
 * group (12 digits), which loses its leading zero for the states with a FIPS code below 10. The
 * code is restored to 12 digits; its first 2, 5 and 11 digits are the state, county and tract. A
 * record without a {@code censusGeoid} keeps all three null.
 */
public class FemaNfipPoliciesProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(FemaNfipPoliciesProvider.class);

  static final String URL =
      "https://www.fema.gov/about/reports-and-data/openfema/v3/NfipPoliciesV3.parquet";
  private static final String LABEL = "OpenFEMA NFIP policies";
  private static final long RESUME_BACKOFF_MS = 5_000L;
  private static final int TIMEOUT_MS = 60_000;

  private static final String YEAR_SQL =
      "SELECT "
      + "  LEFT(geoid, 2) AS state_fips, "
      + "  LEFT(geoid, 5) AS county_fips, "
      + "  propertyState AS property_state, "
      + "  CAST(policyEffectiveDate AS VARCHAR) AS policy_effective_date, "
      + "  CAST(policyTerminationDate AS VARCHAR) AS policy_termination_date, "
      + "  ratedFloodZone AS flood_zone, "
      + "  CAST(occupancyType AS INTEGER) AS occupancy_type, "
      + "  CAST(policyCount AS INTEGER) AS policy_count, "
      + "  CAST(policyCost AS DOUBLE) AS policy_cost, "
      + "  CAST(totalInsurancePremiumOfThePolicy AS DOUBLE) AS total_insurance_premium, "
      + "  CAST(totalBuildingInsuranceCoverage AS DOUBLE) AS total_building_coverage, "
      + "  CAST(totalContentsInsuranceCoverage AS DOUBLE) AS total_contents_coverage, "
      + "  CAST(federalPolicyFee AS DOUBLE) AS federal_policy_fee, "
      + "  LEFT(geoid, 11) AS census_tract, "
      + "  NULLIF(reportedZipCode, '') AS reported_zip_code, "
      + "  CAST(latitude AS DOUBLE) AS latitude, "
      + "  CAST(longitude AS DOUBLE) AS longitude, "
      + "  CAST(id AS VARCHAR) AS id "
      + "FROM (SELECT *, LPAD(censusGeoid, 12, '0') AS geoid FROM read_parquet(?)) "
      + "WHERE policyEffectiveDate >= MAKE_DATE(CAST(? AS INTEGER), 1, 1) "
      + "  AND policyEffectiveDate < MAKE_DATE(CAST(? AS INTEGER) + 1, 1, 1)";

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String yearValue = variables.get("year");
    if (yearValue == null) {
      throw new IOException(LABEL + ": batch has no 'year' variable: " + variables);
    }
    int year = Integer.parseInt(yearValue);
    String key = URL + "?etag=" + currentEtag();
    File parquet = StagingDirectory.newTempFile("nfip-policies-", ".parquet");
    boolean opened = false;
    try {
      LOGGER.info("{}: year {}: reading {} (through raw cache)", LABEL, year, key);
      try (InputStream in = rawCache.openStream(key,
          () -> ResumableHttpStream.open(LABEL, null, URL, RESUME_BACKOFF_MS))) {
        // local staging file for DuckDB (read_parquet needs a real path), deleted after use
        Files.copy(in, parquet.toPath(), StandardCopyOption.REPLACE_EXISTING);
      }
      Iterator<Map<String, Object>> rows = new YearRows(parquet, year);
      opened = true;
      return rows;
    } catch (SQLException e) {
      throw new IOException(LABEL + ": DuckDB query for year " + year + " failed", e);
    } finally {
      if (!opened) {
        delete(parquet);
      }
    }
  }

  /**
   * The published file's {@code ETag}. The JDK's own user agent is sent: the CDN in front of the
   * OpenFEMA bulk files answers 403 to browser and custom agent strings.
   */
  private static String currentEtag() throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(URL).toURL().openConnection();
    conn.setConnectTimeout(TIMEOUT_MS);
    conn.setReadTimeout(TIMEOUT_MS);
    conn.setRequestMethod("HEAD");
    try {
      NetworkOutageWait.connect(conn);
      int code = conn.getResponseCode();
      String etag = conn.getHeaderField("ETag");
      if (code != HttpURLConnection.HTTP_OK || etag == null) {
        throw new IOException(LABEL + ": HEAD " + URL + " returned HTTP " + code + ", ETag "
            + etag);
      }
      return etag.replace("\"", "");
    } finally {
      conn.disconnect();
    }
  }

  private static void delete(File file) {
    if (file.exists() && !file.delete()) {
      LOGGER.warn("{}: failed to delete temp file {}", LABEL, file);
    }
  }

  /**
   * The rows of one policy effective year, streamed from the local Parquet file. Closing releases
   * the query and deletes the file; reaching the last row closes it.
   */
  static final class YearRows implements Iterator<Map<String, Object>>, Closeable {
    private final File parquet;
    private final Connection connection;
    private final PreparedStatement statement;
    private final ResultSet results;
    private final String[] columns;
    private boolean advanced;
    private boolean hasRow;
    private boolean closed;

    YearRows(File parquet, int year) throws SQLException {
      this.parquet = parquet;
      Properties properties = new Properties();
      properties.setProperty("jdbc_stream_results", "true");
      this.connection = DriverManager.getConnection("jdbc:duckdb:", properties);
      boolean opened = false;
      try {
        try (Statement init = connection.createStatement()) {
          init.execute("PRAGMA memory_limit='2GB'");
          init.execute("SET preserve_insertion_order=false");
        }
        this.statement = connection.prepareStatement(YEAR_SQL);
        statement.setString(1, parquet.getAbsolutePath());
        statement.setInt(2, year);
        statement.setInt(3, year);
        this.results = statement.executeQuery();
        ResultSetMetaData meta = results.getMetaData();
        this.columns = new String[meta.getColumnCount()];
        for (int i = 0; i < columns.length; i++) {
          columns[i] = meta.getColumnLabel(i + 1);
        }
        opened = true;
      } finally {
        if (!opened) {
          connection.close();
        }
      }
    }

    @Override public boolean hasNext() {
      if (closed) {
        return false;
      }
      if (!advanced) {
        try {
          hasRow = results.next();
        } catch (SQLException e) {
          throw failure(e);
        }
        advanced = true;
        if (!hasRow) {
          close();
        }
      }
      return hasRow;
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      try {
        for (int i = 0; i < columns.length; i++) {
          row.put(columns[i], results.getObject(i + 1));
        }
      } catch (SQLException e) {
        throw failure(e);
      }
      advanced = false;
      return row;
    }

    private UncheckedIOException failure(SQLException e) {
      close();
      return new UncheckedIOException(
          new IOException(LABEL + ": reading the DuckDB result failed", e));
    }

    @Override public void close() {
      if (closed) {
        return;
      }
      closed = true;
      // Closing the connection releases its statement and result set.
      try {
        connection.close();
      } catch (SQLException e) {
        LOGGER.warn("{}: failed to close DuckDB connection: {}", LABEL, e.getMessage());
      } finally {
        delete(parquet);
      }
    }
  }
}
