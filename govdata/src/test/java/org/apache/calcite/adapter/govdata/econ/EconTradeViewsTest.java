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
package org.apache.calcite.adapter.govdata.econ;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * trade_statistics takes the direction of a NIPA T40205B line from its position in the table, and
 * trade_balance_summary pairs each export line with the import line for the same product.
 */
@Tag("unit")
public class EconTradeViewsTest {

  /** Line number, series code, description, value. Product labels repeat across and within flows. */
  private static final String[][] LINES = {
      {"1", "B020RC", "Exports of goods and services", "1000"},
      {"2", "A253RC", "Exports of goods", "600"},
      {"3", "B638RC", "Foods, feeds, and beverages", "100"},
      {"4", "B686RC", "Durable goods", "300"},
      {"5", "B690RC", "Durable goods", "200"},
      {"6", "Y975RC", "Net exports of goods under merchanting", "5"},
      {"7", "A646RC", "Exports of services", "400"},
      {"8", "Y800RC", "Transport", "40"},
      {"9", "B021RC", "Imports of goods and services", "1500"},
      {"10", "A255RC", "Imports of goods", "1200"},
      {"11", "B647RC", "Foods, feeds, and beverages", "150"},
      {"12", "A820RC", "Durable goods", "500"},
      {"13", "B697RC", "Durable goods", "550"},
      {"14", "B656RC", "Imports of services", "300"},
      {"15", "Y804RC", "Transport", "70"},
      {"16", "A332RC", "Exports of durable goods", "450"},
      {"17", "A333RC", "Imports of durable goods", "900"},
  };

  private static String viewSql(String name) throws Exception {
    LoaderOptions options = new LoaderOptions();
    options.setMaxAliasesForCollections(10000);
    options.setCodePointLimit(Integer.MAX_VALUE);
    try (InputStream in =
        EconTradeViewsTest.class.getResourceAsStream("/econ/econ-schema.yaml")) {
      JsonNode root = new ObjectMapper().valueToTree(new Yaml(options).load(in));
      for (JsonNode table : root.path("tables")) {
        if (name.equals(table.path("name").asText())) {
          return table.path("sql").asText().replace("${ECON_SCHEMA_NAME:econ}", "econ");
        }
      }
    }
    throw new AssertionError("view not declared: " + name);
  }

  private static List<String> query(Statement statement, String sql) throws SQLException {
    List<String> rows = new ArrayList<String>();
    try (ResultSet rs = statement.executeQuery(sql)) {
      int columns = rs.getMetaData().getColumnCount();
      while (rs.next()) {
        StringBuilder row = new StringBuilder();
        for (int i = 1; i <= columns; i++) {
          row.append(i == 1 ? "" : "|").append(rs.getString(i));
        }
        rows.add(row.toString());
      }
    }
    return rows;
  }

  private static void createViews(Statement statement) throws Exception {
    statement.execute("CREATE SCHEMA econ");
    statement.execute("CREATE TABLE econ.national_accounts (tablename VARCHAR, "
        + "line_number VARCHAR, line_description VARCHAR, series_code VARCHAR, year INTEGER, "
        + "time_period VARCHAR, value VARCHAR, units VARCHAR, frequency VARCHAR)");
    for (String period : new String[] {"2024", "2024Q1"}) {
      for (String[] line : LINES) {
        statement.execute("INSERT INTO econ.national_accounts VALUES ('T40205B', '" + line[0]
            + "', '" + line[2] + "', '" + line[1] + "', 2024, '" + period + "', '" + line[3]
            + "', 'Level', '" + (period.contains("Q") ? "Q" : "A") + "')");
      }
    }
    statement.execute("CREATE VIEW econ.trade_statistics AS " + viewSql("trade_statistics"));
    statement.execute(
        "CREATE VIEW econ.trade_balance_summary AS " + viewSql("trade_balance_summary"));
  }

  @Test void directionAndSectionFollowTheLinePosition() throws Exception {
    try (Connection connection = DriverManager.getConnection("jdbc:duckdb:");
        Statement statement = connection.createStatement()) {
      createViews(statement);
      assertEquals(
          java.util.Arrays.asList(
              "1|exports|total", "2|exports|goods", "3|exports|goods", "4|exports|goods",
              "5|exports|goods", "6|exports|goods", "7|exports|services", "8|exports|services",
              "9|imports|total", "10|imports|goods", "11|imports|goods", "12|imports|goods",
              "13|imports|goods", "14|imports|services", "15|imports|services",
              "16|exports|addenda", "17|imports|addenda"),
          query(statement, "SELECT line_number, trade_type, trade_section "
              + "FROM econ.trade_statistics WHERE time_period = '2024' "
              + "ORDER BY CAST(line_number AS INTEGER)"));
    }
  }

  @Test void balancePairsExportAndImportLinesOfOneProduct() throws Exception {
    try (Connection connection = DriverManager.getConnection("jdbc:duckdb:");
        Statement statement = connection.createStatement()) {
      createViews(statement);
      assertEquals(
          java.util.Arrays.asList(
              "Goods and services|total|1|9|1000.0|1500.0|-500.0",
              "Goods|goods|2|10|600.0|1200.0|-600.0",
              "Foods, feeds, and beverages|goods|3|11|100.0|150.0|-50.0",
              "Durable goods|goods|4|12|300.0|500.0|-200.0",
              "Durable goods|goods|5|13|200.0|550.0|-350.0",
              "Net exports of goods under merchanting|goods|6|null|5.0|null|null",
              "Services|services|7|14|400.0|300.0|100.0",
              "Transport|services|8|15|40.0|70.0|-30.0",
              "Durable goods|addenda|16|17|450.0|900.0|-450.0"),
          query(statement, "SELECT line_description, trade_section, export_line_number, "
              + "import_line_number, total_exports, total_imports, net_trade_balance "
              + "FROM econ.trade_balance_summary WHERE year = 2024 AND quarter IS NULL "
              + "ORDER BY CAST(export_line_number AS INTEGER)"));
      assertEquals(
          java.util.Collections.singletonList("9"),
          query(statement,
              "SELECT COUNT(*) FROM econ.trade_balance_summary WHERE quarter = 1"));
    }
  }
}
