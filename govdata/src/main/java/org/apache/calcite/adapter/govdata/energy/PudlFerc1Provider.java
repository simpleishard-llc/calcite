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
package org.apache.calcite.adapter.govdata.energy;
// storage-provider-guard:ignore-file - audited: the only filesystem use is a local temp file that holds the downloaded Parquet for DuckDB.

import org.apache.calcite.adapter.file.DuckDbSpill;
import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * DataProvider for FERC Form 1 tables published as Parquet by Catalyst Cooperative's PUDL
 * project (CC BY 4.0, public S3 bucket {@code pudl.catalyst.coop}).
 *
 * <p>FERC's own site (ferc.gov) sits behind a Cloudflare managed challenge that no non-browser
 * client passes, so the Form 1 data is read from the PUDL release, which cleans the FERC DBF
 * (1994-2020) and XBRL (2021 on) filings into one table per schedule with a stable utility id and
 * name. {@code source.url} is the Parquet file for one schedule. The file is downloaded through the
 * raw cache, then every row is streamed out of it with DuckDB; column names are the Parquet's own,
 * so the table's YAML columns must match them, plus a {@code source_row} ordinal because the
 * PUDL record ids repeat.
 */
public class PudlFerc1Provider implements CachingDataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(PudlFerc1Provider.class);

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String url = config.getSource() != null ? config.getSource().getUrl() : null;
    if (url == null || url.isEmpty()) {
      throw new IOException("PUDL FERC Form 1: source.url (Parquet file) is required");
    }
    File parquet = org.apache.calcite.adapter.file.StagingDirectory.newTempFile("pudl-ferc1-", ".parquet");
    try {
      try (InputStream in = rawCache.openStream(url);
          FileOutputStream out = new FileOutputStream(parquet)) {
        byte[] chunk = new byte[1 << 16];
        int n;
        while ((n = in.read(chunk)) != -1) {
          out.write(chunk, 0, n);
        }
      }
      return new ParquetRowIterator(parquet, url);
    } catch (IOException | RuntimeException e) {
      deleteQuietly(parquet);
      throw e;
    }
  }

  private static void deleteQuietly(File f) {
    if (!f.delete()) {
      f.deleteOnExit();
    }
  }

  /** Streams rows of one Parquet file; releases the DuckDB connection and temp file at the end. */
  private static final class ParquetRowIterator implements Iterator<Map<String, Object>> {
    private final File file;
    private final String url;
    private final Connection conn;
    private final PreparedStatement stmt;
    private final ResultSet rs;
    private final String[] labels;
    private boolean advanced;
    private boolean hasRow;
    private long count;
    private boolean closed;

    ParquetRowIterator(File file, String url) throws IOException {
      this.file = file;
      this.url = url;
      try {
        this.conn = DuckDbSpill.openInMemory();
        this.stmt = conn.prepareStatement("SELECT * FROM read_parquet(?)");
        stmt.setString(1, file.getAbsolutePath());
        this.rs = stmt.executeQuery();
        ResultSetMetaData md = rs.getMetaData();
        this.labels = new String[md.getColumnCount()];
        for (int i = 0; i < labels.length; i++) {
          labels[i] = md.getColumnLabel(i + 1);
        }
      } catch (SQLException e) {
        throw new IOException("PUDL FERC Form 1: cannot read " + url + ": " + e.getMessage(), e);
      }
    }

    @Override public boolean hasNext() {
      if (!advanced) {
        try {
          hasRow = rs.next();
        } catch (SQLException e) {
          close();
          throw new IllegalStateException("PUDL FERC Form 1: read failed for " + url, e);
        }
        advanced = true;
        if (!hasRow) {
          LOGGER.info("PUDL FERC Form 1: {} rows read from {}", count, url);
          close();
        }
      }
      return hasRow;
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      advanced = false;
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("source_row", count + 1);
      try {
        for (int i = 0; i < labels.length; i++) {
          row.put(labels[i], rs.getObject(i + 1));
        }
      } catch (SQLException e) {
        close();
        throw new IllegalStateException("PUDL FERC Form 1: read failed for " + url, e);
      }
      count++;
      return row;
    }

    private void close() {
      if (closed) {
        return;
      }
      closed = true;
      try {
        rs.close();
        stmt.close();
        conn.close();
      } catch (SQLException e) {
        LOGGER.warn("PUDL FERC Form 1: closing DuckDB handles for {} failed: {}", url,
            e.getMessage());
      }
      deleteQuietly(file);
    }
  }
}
