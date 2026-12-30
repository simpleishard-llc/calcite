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

import org.apache.calcite.adapter.file.DuckDbSpill;
import org.apache.calcite.adapter.file.ParquetCodecGuard;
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
 * DataProvider for an OpenFEMA dataset read from the single Parquet file OpenFEMA publishes,
 * not paged through the API.
 *
 * <p>The file goes through the pipeline's {@link RawCache} under a key carrying its {@code ETag},
 * so every year batch of one publication shares one download and a new publication is downloaded
 * again. Each batch streams the rows of one year out of a local copy with an embedded DuckDB
 * query; the year is never held in the JVM as a whole.
 */
public abstract class AbstractOpenFemaBulkProvider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(AbstractOpenFemaBulkProvider.class);

  private static final long RESUME_BACKOFF_MS = 5_000L;
  private static final int TIMEOUT_MS = 60_000;

  /** The published bulk Parquet file. */
  abstract String url();

  /** The dataset name used in log and error messages. */
  abstract String label();

  /** Name prefix of the local staging file. */
  abstract String stagingPrefix();

  /**
   * The query selecting one year's rows, mapped to the table's columns. Its first parameter is
   * the path of the Parquet file; the rest are set by {@link #bindYear}.
   */
  abstract String yearSql();

  /** Sets the year parameters of {@link #yearSql}, starting at parameter 2. */
  abstract void bindYear(PreparedStatement statement, int year) throws SQLException;

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String yearValue = variables.get("year");
    if (yearValue == null) {
      throw new IOException(label() + ": batch has no 'year' variable: " + variables);
    }
    int year = Integer.parseInt(yearValue);
    final String url = url();
    String key = url + "?etag=" + currentEtag();
    File parquet = StagingDirectory.newTempFile(stagingPrefix(), ".parquet");
    boolean opened = false;
    try {
      LOGGER.info("{}: year {}: reading {} (through raw cache)", label(), year, key);
      try (InputStream in = rawCache.openStream(key,
          () -> ResumableHttpStream.open(label(), null, url, RESUME_BACKOFF_MS))) {
        // local staging file for DuckDB (read_parquet needs a real path), deleted after use
        Files.copy(in, parquet.toPath(), StandardCopyOption.REPLACE_EXISTING);
      }
      Iterator<Map<String, Object>> rows = openYear(parquet, year);
      opened = true;
      return rows;
    } catch (SQLException e) {
      throw new IOException(label() + ": DuckDB query for year " + year + " failed", e);
    } finally {
      if (!opened) {
        delete(label(), parquet);
      }
    }
  }

  /** The rows of one year of an already downloaded Parquet file, which is deleted after use. */
  YearRows openYear(File parquet, int year) throws SQLException {
    return new YearRows(this, parquet, year);
  }

  /**
   * The published file's {@code ETag}. The JDK's own user agent is sent: the CDN in front of the
   * OpenFEMA bulk files answers 403 to browser and custom agent strings.
   */
  private String currentEtag() throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url()).toURL().openConnection();
    conn.setConnectTimeout(TIMEOUT_MS);
    conn.setReadTimeout(TIMEOUT_MS);
    conn.setRequestMethod("HEAD");
    try {
      NetworkOutageWait.connect(conn);
      int code = conn.getResponseCode();
      String etag = conn.getHeaderField("ETag");
      if (code != HttpURLConnection.HTTP_OK || etag == null) {
        throw new IOException(label() + ": HEAD " + url() + " returned HTTP " + code + ", ETag "
            + etag);
      }
      return etag.replace("\"", "");
    } finally {
      conn.disconnect();
    }
  }

  private static void delete(String label, File file) {
    if (file.exists() && !file.delete()) {
      LOGGER.warn("{}: failed to delete temp file {}", label, file);
    }
  }

  /**
   * The rows of one year, streamed from the local Parquet file. Closing releases
   * the query and deletes the file; reaching the last row closes it.
   */
  static final class YearRows implements Iterator<Map<String, Object>>, Closeable {
    private final String label;
    private final File parquet;
    private final Connection connection;
    private final PreparedStatement statement;
    private final ResultSet results;
    private final String[] columns;
    private boolean advanced;
    private boolean hasRow;
    private boolean closed;

    private YearRows(AbstractOpenFemaBulkProvider provider, File parquet, int year)
        throws SQLException {
      this.label = provider.label();
      this.parquet = parquet;
      Properties properties = new Properties();
      properties.setProperty("jdbc_stream_results", "true");
      this.connection = DuckDbSpill.openInMemory(properties);
      boolean opened = false;
      try {
        try (Statement init = connection.createStatement()) {
          init.execute("PRAGMA memory_limit='2GB'");
          init.execute("SET preserve_insertion_order=false");
        }
        ParquetCodecGuard.rejectBrotli(connection, parquet.getAbsolutePath());
        this.statement = connection.prepareStatement(provider.yearSql());
        statement.setString(1, parquet.getAbsolutePath());
        provider.bindYear(statement, year);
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
          new IOException(label + ": reading the DuckDB result failed", e));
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
        LOGGER.warn("{}: failed to close DuckDB connection: {}", label, e.getMessage());
      } finally {
        delete(label, parquet);
      }
    }
  }
}
