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
import org.apache.calcite.adapter.file.etl.MaterializeConfig;
import org.apache.calcite.adapter.file.etl.ModelOperand;
import org.apache.calcite.adapter.file.iceberg.IcebergCatalogManager;
import org.apache.calcite.adapter.file.storage.StorageProvider;
import org.apache.calcite.adapter.file.storage.StorageProviderFactory;
import org.apache.calcite.adapter.govdata.AbstractGovDataDownloader;
import org.apache.calcite.adapter.govdata.DuckDbExtensionInstaller;
import org.apache.calcite.adapter.govdata.GovDataException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads what this schema has already published, from the warehouse the table being built is
 * written to, so a DQ run reads the DQ bucket and a production run production.
 *
 * <p>A table that does not exist yet reads as empty. A table that exists and cannot be read is an
 * error: treating it as empty would discard what it holds.
 */
final class PublishedTables {

  private final String warehouse;
  private final StorageProvider storageProvider;

  PublishedTables(String warehouse, StorageProvider storageProvider) {
    this.warehouse = warehouse;
    this.storageProvider = storageProvider;
  }

  /** The published tables in the warehouse {@code config} materializes to. */
  static PublishedTables of(EtlPipelineConfig config) {
    MaterializeConfig.IcebergConfig iceberg = config.getMaterialize().getIceberg();
    String warehouse = iceberg == null ? null : iceberg.getWarehousePath();
    if (warehouse == null || warehouse.isEmpty()) {
      throw new GovDataException(config.getName() + ": materialize.iceberg.warehousePath is "
          + "required to read the published rows");
    }
    if (!warehouse.startsWith("s3://") && !warehouse.startsWith("s3a://")) {
      return new PublishedTables(warehouse, null);
    }
    Map<String, Object> s3 = new HashMap<String, Object>();
    for (String key : new String[] {"accessKeyId", "secretAccessKey", "endpoint", "region"}) {
      String value = ModelOperand.getString("fedregister.s3Config." + key);
      if (value != null && !value.isEmpty()) {
        s3.put(key, value);
      }
    }
    if (!s3.containsKey("accessKeyId") || !s3.containsKey("secretAccessKey")) {
      throw new GovDataException("no S3 credentials in the model at fedregister.s3Config for "
          + warehouse);
    }
    return new PublishedTables(warehouse, StorageProviderFactory.createFromType("s3", s3));
  }

  /** Runs {@code sql} over {@code table}, with {@code %s} standing for it; empty when absent. */
  List<Map<String, Object>> query(String table, String sql, Object... parameters)
      throws IOException {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    if (!exists(table)) {
      return rows;
    }
    try (Connection conn = open();
         PreparedStatement stmt = conn.prepareStatement(sql.replace("%s", scan(table)))) {
      bind(stmt, parameters);
      try (ResultSet rs = stmt.executeQuery()) {
        while (rs.next()) {
          rows.add(row(rs));
        }
      }
    } catch (SQLException e) {
      throw new IOException("Cannot read published table " + table + " in " + warehouse, e);
    }
    return rows;
  }

  boolean exists(String table) {
    return IcebergCatalogManager.tableExists(
        IcebergCatalogManager.hadoopCatalogConfig(
            StorageProviderFactory.normalizeForHadoop(warehouse), storageProvider), table);
  }

  /** A DuckDB connection that can scan the warehouse. */
  Connection open() throws SQLException {
    Connection conn = AbstractGovDataDownloader.getDuckDBConnection(storageProvider);
    try (Statement stmt = conn.createStatement()) {
      String extension = DuckDbExtensionInstaller.getLocalExtensionPath("iceberg");
      if (!Files.exists(Paths.get(extension))) {
        // Nothing bundles iceberg into the jar: DuckDB's own INSTALL provisions it into the
        // directory LOAD reads, so a host that has never installed it must do so first.
        stmt.execute("INSTALL iceberg");
      }
      stmt.execute("LOAD '" + extension + "'");
    } catch (SQLException e) {
      conn.close();
      throw e;
    }
    return conn;
  }

  String scan(String table) {
    String root = warehouse.startsWith("s3a://") ? "s3://" + warehouse.substring(6) : warehouse;
    return "iceberg_scan('" + root + "/" + table + "', allow_moved_paths=true)";
  }

  static void bind(PreparedStatement stmt, Object... parameters) throws SQLException {
    for (int i = 0; i < parameters.length; i++) {
      stmt.setObject(i + 1, parameters[i]);
    }
  }

  /** The current row, keyed by column name. */
  static Map<String, Object> row(ResultSet rs) throws SQLException {
    ResultSetMetaData meta = rs.getMetaData();
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    for (int i = 1; i <= meta.getColumnCount(); i++) {
      row.put(meta.getColumnLabel(i), rs.getObject(i));
    }
    return row;
  }
}
