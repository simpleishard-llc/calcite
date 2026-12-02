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

import org.apache.calcite.adapter.file.DuckDbSpill;
import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Aggregates the Deportation Data Project's record-level ICE arrests file into monthly counts.
 *
 * <p>The Deportation Data Project (UC Berkeley Law, CC0) publishes ICE ERO arrest records
 * released under FOIA as {@code data/arrests-latest.parquet} in the public GitHub repository
 * {@code deportationdata/ice}; the file is stored with Git LFS. The configured source URL is
 * the file's raw LFS pointer (about 130 bytes: {@code version}, {@code oid sha256:<hash>},
 * {@code size}). The pointer is the response this transformer receives, so the pipeline's hash
 * freshness gate sees a change exactly when the data file is replaced. This class then
 * downloads the real file from the LFS media endpoint, aggregates it with an in-memory DuckDB
 * (rows flagged {@code duplicate_drop_row} are excluded) and returns one JSON object per
 * month + area of responsibility + criminality + arrest method.
 */
public class IceArrestsMonthlyTransformer implements ResponseTransformer {

  private static final Logger LOGGER = LoggerFactory.getLogger(IceArrestsMonthlyTransformer.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String MEDIA_URL =
      "https://media.githubusercontent.com/media/deportationdata/ice/main/data/arrests-latest.parquet";
  private static final Pattern POINTER_OID = Pattern.compile("oid sha256:([0-9a-f]{64})");

  /**
   * Source criminality values carry a sort prefix ("1 Convicted Criminal"); the prefix is
   * stripped so the labels match ice_detention_population_by_criminality.
   */
  private static final String AGGREGATE_SQL =
      "SELECT strftime(date_trunc('month', apprehension_date), '%Y-%m-%d') AS month_start, "
          + "apprehension_aor AS area_of_responsibility, "
          + "regexp_replace(apprehension_criminality, '^[0-9]+ ', '') AS criminality, "
          + "apprehension_method_simple AS arrest_method, "
          + "count(*) AS arrests "
          + "FROM read_parquet(?) "
          + "WHERE apprehension_date IS NOT NULL AND NOT coalesce(duplicate_drop_row, false) "
          + "GROUP BY 1, 2, 3, 4 ORDER BY 1, 2, 3, 4";

  @Override public String transform(String response, RequestContext context) {
    if (response == null || !POINTER_OID.matcher(response).find()) {
      throw new IllegalStateException(
          "ICE arrests: expected a Git LFS pointer from " + context.getUrl()
              + " but got " + (response == null ? "null" : response.length() + " chars"));
    }
    Path file = null;
    try {
      file = Files.createTempFile("ice-arrests-", ".parquet");
      download(MEDIA_URL, file);
      Matcher oid = POINTER_OID.matcher(response);
      oid.find();
      LOGGER.info("ICE arrests: downloaded {} bytes for LFS oid {}", Files.size(file),
          oid.group(1));
      return aggregate(file);
    } catch (IOException | java.sql.SQLException e) {
      throw new IllegalStateException("ICE arrests: aggregation failed: " + e.getMessage(), e);
    } finally {
      if (file != null) {
        try {
          Files.deleteIfExists(file);
        } catch (IOException e) {
          LOGGER.warn("ICE arrests: could not delete temp file {}: {}", file, e.getMessage());
        }
      }
    }
  }

  private static String aggregate(Path file) throws java.sql.SQLException {
    ArrayNode result = MAPPER.createArrayNode();
    try (Connection conn = DuckDbSpill.openInMemory();
         PreparedStatement ps = conn.prepareStatement(AGGREGATE_SQL)) {
      ps.setString(1, file.toString());
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          ObjectNode row = MAPPER.createObjectNode();
          row.put("month_start", rs.getString(1));
          row.put("area_of_responsibility", rs.getString(2));
          row.put("criminality", rs.getString(3));
          row.put("arrest_method", rs.getString(4));
          row.put("arrests", rs.getLong(5));
          result.add(row);
        }
      }
    }
    if (result.size() == 0) {
      throw new IllegalStateException("ICE arrests: aggregation produced no rows");
    }
    LOGGER.info("ICE arrests: {} monthly rows", result.size());
    return result.toString();
  }

  private static void download(String url, Path target) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setConnectTimeout(30000);
    conn.setReadTimeout(300000);
    conn.setRequestProperty("User-Agent", "GovData/1.0");
    NetworkOutageWait.connect(conn);
    int status = conn.getResponseCode();
    if (status != 200) {
      throw new IOException("HTTP " + status + " from " + url);
    }
    try (InputStream in = conn.getInputStream()) {
      Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
    }
  }
}
