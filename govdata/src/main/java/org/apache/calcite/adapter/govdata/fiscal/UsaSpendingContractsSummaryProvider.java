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
package org.apache.calcite.adapter.govdata.fiscal;
// storage-provider-guard:allow-scheme - storage-dispatch layer: configuring DuckDB's S3 secret and the endpoint SSL flag from the model needs the URI scheme; the data read itself is iceberg_scan.

import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.ModelOperand;
import org.apache.calcite.adapter.govdata.AbstractGovDataDownloader;
import org.apache.calcite.adapter.govdata.DuckDbExtensionInstaller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Builds {@code usaspending_contracts_summary}: one fiscal year of the committed
 * {@code usaspending_contracts} Iceberg table grouped by awarding agency, recipient (with its
 * recorded parent), place of performance (state and county) and award type.
 *
 * <p>The rollup is a single DuckDB {@code GROUP BY} over the year's partition, streamed to the
 * writer, so it needs {@code usaspending_contracts} to be committed for that year first; it is
 * declared after it in {@code fiscal-schema.yaml}. The year dimension and lookback match the
 * source table, so the same fiscal years are reopened.
 */
public class UsaSpendingContractsSummaryProvider implements DataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(UsaSpendingContractsSummaryProvider.class);

  private static final String SOURCE_TABLE = "fiscal/usaspending_contracts";

  /** Grain columns, in output order. */
  static final String[] GRAIN = {
      "awarding_agency_code", "recipient_parent_uei", "recipient_uei", "pop_state_code",
      "pop_county_fips", "award_type_code", "award_or_idv_flag"};

  /** Descriptive columns carried with the grain; one value per grain key. */
  static final String[] LABELS = {
      "awarding_agency_name", "recipient_parent_name", "recipient_name", "pop_county_name"};

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String year = variables.get("year");
    if (year == null) {
      throw new IOException("UsaSpendingContractsSummaryProvider requires the 'year' dimension");
    }
    String parquetDir = System.getProperty("GOVDATA_PARQUET_DIR");
    if (parquetDir == null || parquetDir.isEmpty()) {
      throw new IOException("GOVDATA_PARQUET_DIR is not set; cannot locate usaspending_contracts");
    }
    String tablePath = (parquetDir + "/" + SOURCE_TABLE).replace("s3:/", "s3://")
        .replace("s3:///", "s3://");
    int fiscalYear = Integer.parseInt(year);

    Connection conn = null;
    Statement stmt = null;
    try {
      conn = AbstractGovDataDownloader.getDuckDBConnection(null);
      stmt = conn.createStatement();
      stmt.execute("LOAD '" + DuckDbExtensionInstaller.getLocalExtensionPath("iceberg") + "'");
      configureS3(stmt, tablePath);
      String sql = summarySql(tablePath, fiscalYear);
      LOGGER.info("usaspending_contracts_summary: aggregating fiscal year {} from {}", fiscalYear,
          tablePath);
      ResultSet rs = stmt.executeQuery(sql);
      return new ResultSetIterator(conn, stmt, rs, fiscalYear);
    } catch (SQLException e) {
      closeQuietly(stmt, conn);
      throw new IOException("usaspending_contracts_summary: aggregation of fiscal year " + year
          + " failed", e);
    }
  }

  /** The rollup of one fiscal year, grouped by the grain columns. */
  static String summarySql(String tablePath, int fiscalYear) {
    StringBuilder sql = new StringBuilder("SELECT ");
    for (String col : GRAIN) {
      sql.append(col).append(", ");
    }
    for (String col : LABELS) {
      sql.append("MAX(").append(col).append(") AS ").append(col).append(", ");
    }
    sql.append("SUM(federal_action_obligation) AS federal_action_obligation");
    sql.append(", COUNT(*) AS action_count");
    sql.append(" FROM iceberg_scan('").append(tablePath.replace("'", "''"))
        .append("', allow_moved_paths=true) WHERE year = ").append(fiscalYear);
    sql.append(" GROUP BY ");
    for (int i = 0; i < GRAIN.length; i++) {
      sql.append(i > 0 ? ", " : "").append(GRAIN[i]);
    }
    return sql.toString();
  }

  private static void configureS3(Statement stmt, String tablePath) throws SQLException {
    String keyId = ModelOperand.getString("fiscal.s3Config.accessKeyId");
    String secret = ModelOperand.getString("fiscal.s3Config.secretAccessKey");
    String endpoint = ModelOperand.getString("fiscal.s3Config.endpoint");
    String region = ModelOperand.getString("fiscal.s3Config.region");
    if (keyId == null || keyId.isEmpty() || secret == null || secret.isEmpty()) {
      if (tablePath.startsWith("s3://")) {
        throw new SQLException("no S3 credentials in the model at fiscal.s3Config for "
            + tablePath);
      }
      return;
    }
    StringBuilder sql = new StringBuilder(
        "CREATE OR REPLACE SECRET usaspending_summary_s3 (TYPE s3, PROVIDER config");
    sql.append(", KEY_ID '").append(keyId.replace("'", "''")).append("'");
    sql.append(", SECRET '").append(secret.replace("'", "''")).append("'");
    if (region != null && !region.isEmpty()) {
      sql.append(", REGION '").append(region).append("'");
    }
    if (endpoint != null && !endpoint.isEmpty()) {
      String host = endpoint.startsWith("https://") ? endpoint.substring("https://".length())
          : endpoint.startsWith("http://") ? endpoint.substring("http://".length()) : endpoint;
      sql.append(", ENDPOINT '").append(host).append("'");
      sql.append(", URL_STYLE 'path'");
      sql.append(", USE_SSL ").append(!endpoint.startsWith("http://"));
    }
    sql.append(")");
    stmt.execute(sql.toString());
  }

  private static void closeQuietly(Statement stmt, Connection conn) {
    try {
      if (stmt != null) {
        stmt.close();
      }
    } catch (SQLException e) {
      LOGGER.debug("closing statement: {}", e.getMessage());
    }
    try {
      if (conn != null) {
        conn.close();
      }
    } catch (SQLException e) {
      LOGGER.debug("closing connection: {}", e.getMessage());
    }
  }

  /** Streams the result set as rows and releases the DuckDB connection when it is exhausted. */
  private static final class ResultSetIterator implements Iterator<Map<String, Object>> {
    private final Connection conn;
    private final Statement stmt;
    private final ResultSet rs;
    private final int fiscalYear;
    private boolean peeked;
    private boolean hasRow;
    private long rows;

    ResultSetIterator(Connection conn, Statement stmt, ResultSet rs, int fiscalYear) {
      this.conn = conn;
      this.stmt = stmt;
      this.rs = rs;
      this.fiscalYear = fiscalYear;
    }

    @Override public boolean hasNext() {
      if (!peeked) {
        try {
          hasRow = rs.next();
        } catch (SQLException e) {
          closeQuietly(stmt, conn);
          throw new IllegalStateException("usaspending_contracts_summary: reading fiscal year "
              + fiscalYear + " failed after " + rows + " rows", e);
        }
        peeked = true;
        if (!hasRow) {
          LOGGER.info("usaspending_contracts_summary: fiscal year {}: {} rows", fiscalYear, rows);
          closeQuietly(stmt, conn);
        }
      }
      return hasRow;
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      peeked = false;
      rows++;
      try {
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        for (String col : GRAIN) {
          row.put(col, rs.getString(col));
        }
        for (String col : LABELS) {
          row.put(col, rs.getString(col));
        }
        double sum = rs.getDouble("federal_action_obligation");
        row.put("federal_action_obligation", rs.wasNull() ? null : Double.valueOf(sum));
        row.put("action_count", rs.getLong("action_count"));
        return row;
      } catch (SQLException e) {
        closeQuietly(stmt, conn);
        throw new IllegalStateException("usaspending_contracts_summary: reading fiscal year "
            + fiscalYear + " failed at row " + rows, e);
      }
    }
  }
}
