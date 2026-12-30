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
package org.apache.calcite.adapter.govdata.officials;

import org.apache.calcite.adapter.file.DuckDbSpill;
import org.apache.calcite.adapter.file.ParquetCodecGuard;
import org.apache.calcite.adapter.file.etl.CachingDataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.RawCache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Federal civilian separations and accessions (personnel actions) by effective month, agency,
 * sub-agency, occupational series and category, from OPM's Federal Workforce Data
 * (data.opm.gov, keyless public API).
 *
 * <p>The list endpoints {@code /api/v1/files/separations} and {@code /api/v1/files/accessions}
 * name one current parquet per month (record-level, {@code count} = 1, a few thousand to tens of
 * thousands of rows). Each file holds the actions OPM received that month, so a file can carry
 * effective months before its own month; the months are kept apart ({@code file_month} against
 * {@code effective_month}) and never merged. For every month of the pipeline's {@code year}
 * dimension both files are fetched through the raw cache and aggregated by an embedded DuckDB
 * query; a flow with no file for the year yields no rows.
 */
public class OpmFederalWorkforceFlowsProvider implements CachingDataProvider {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(OpmFederalWorkforceFlowsProvider.class);
  private static final String[] FLOWS = {"separations", "accessions"};

  private static String aggregateSql(String flow) {
    String prefix = flow.equals("separations") ? "separation" : "accession";
    return "SELECT "
        + "  '" + prefix + "' AS flow_type, "
        + "  CAST(? AS VARCHAR) AS file_month, "
        + "  CAST(personnel_action_effective_date_yyyymm AS VARCHAR) AS effective_month, "
        + "  " + OpmFederalWorkforceProvider.t("agency_code") + " AS agency_code, "
        + "  " + OpmFederalWorkforceProvider.t("agency") + " AS agency, "
        + "  " + OpmFederalWorkforceProvider.t("agency_subelement_code") + " AS agency_subelement_code, "
        + "  " + OpmFederalWorkforceProvider.t("agency_subelement") + " AS agency_subelement, "
        + "  " + OpmFederalWorkforceProvider.t("occupational_group_code") + " AS occupational_group_code, "
        + "  " + OpmFederalWorkforceProvider.t("occupational_group") + " AS occupational_group, "
        + "  " + OpmFederalWorkforceProvider.t("occupational_series_code") + " AS occupational_series_code, "
        + "  " + OpmFederalWorkforceProvider.t("occupational_series") + " AS occupational_series, "
        + "  " + OpmFederalWorkforceProvider.t(prefix + "_category_code") + " AS category_code, "
        + "  " + OpmFederalWorkforceProvider.t(prefix + "_category") + " AS category, "
        + "  CAST(SUM(CAST(\"count\" AS BIGINT)) AS BIGINT) AS personnel_actions "
        + "FROM read_parquet(?) "
        + "GROUP BY ALL";
  }

  private final OpmFederalWorkforceProvider files = new OpmFederalWorkforceProvider();

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables, RawCache rawCache) throws IOException {
    String year = variables.get("year");
    if (year == null || year.isEmpty()) {
      throw new IOException("OPM federal workforce flows: no year in dimension variables "
          + variables);
    }
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (String flow : FLOWS) {
      String base = OpmFederalWorkforceProvider.API_ROOT + "/" + flow;
      List<String[]> listed = OpmFederalWorkforceProvider.listFiles(base, year);
      for (String[] f : listed) {
        String month = f[0];
        String url = base + "/" + year + "/" + month + "/" + f[1] + "/download";
        File temp = org.apache.calcite.adapter.file.StagingDirectory.newTempFile(
            "opm-" + flow + "-" + year + month + "-", ".parquet");
        try {
          LOGGER.info("OPM {} {}-{} v{}: fetching {} (through raw cache)", flow, year, month,
              f[1], url);
          files.copyThroughCache(rawCache, url, temp);
          int before = rows.size();
          aggregate(temp, flow, year, month, rows);
          LOGGER.info("OPM {} {}-{}: {} aggregate rows", flow, year, month, rows.size() - before);
        } catch (SQLException e) {
          throw new IOException("OPM " + flow + " " + year + "-" + month
              + ": DuckDB aggregation failed", e);
        } finally {
          if (!temp.delete()) {
            LOGGER.warn("OPM federal workforce flows: failed to delete temp file {}", temp);
          }
        }
      }
      LOGGER.info("OPM {} {}: {} files", flow, year, listed.size());
    }
    return rows.iterator();
  }

  static void aggregate(File parquet, String flow, String year, String month,
      List<Map<String, Object>> rows) throws SQLException {
    try (Connection conn = DuckDbSpill.openInMemory();
         Statement init = conn.createStatement()) {
      init.execute("PRAGMA memory_limit='1GB'");
      ParquetCodecGuard.rejectBrotli(conn, parquet.getAbsolutePath());
      try (PreparedStatement ps = conn.prepareStatement(aggregateSql(flow))) {
        ps.setString(1, year + month);
        ps.setString(2, parquet.getAbsolutePath());
        try (ResultSet rs = ps.executeQuery()) {
          ResultSetMetaData meta = rs.getMetaData();
          int cols = meta.getColumnCount();
          while (rs.next()) {
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            for (int i = 1; i <= cols; i++) {
              row.put(meta.getColumnLabel(i), rs.getObject(i));
            }
            row.put("type", "federal_workforce_flows");
            row.put("year", Integer.valueOf(year));
            rows.add(row);
          }
        }
      }
    }
  }
}
