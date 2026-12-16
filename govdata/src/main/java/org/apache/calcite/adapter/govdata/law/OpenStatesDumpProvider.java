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
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.file.StagingDirectory;
import org.apache.calcite.adapter.file.etl.DataProvider;
import org.apache.calcite.adapter.file.etl.EtlPipelineConfig;
import org.apache.calcite.adapter.file.etl.ModelOperand;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Properties;

/**
 * DataProvider for the state-legislature tables of the {@code law} schema, read from the monthly
 * Open States dump ({@link OpenStatesDump}): {@code state_bills}, {@code state_bill_sponsors},
 * {@code state_roll_call_votes} and {@code state_legislator_votes}.
 *
 * <p>Scope: the 50 state legislatures, the District of Columbia and Puerto Rico (Congress, which
 * the dump also carries, is in the other {@code law} tables), and bills whose first action - or,
 * when the source records none, whose session start - is in {@value #FIRST_YEAR} or later. Sponsors
 * and votes are those of the bills in scope. Rows are streamed from DuckDB, never held in memory.
 */
public class OpenStatesDumpProvider implements DataProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(OpenStatesDumpProvider.class);

  static final String FIRST_YEAR = "2019";

  /** Dump tables each warehouse table reads, keyed by warehouse table name. */
  private static final Map<String, String[]> INPUTS = new LinkedHashMap<String, String[]>();

  static {
    INPUTS.put("state_bills", new String[] {"opencivicdata_jurisdiction",
        "opencivicdata_legislativesession", "opencivicdata_bill", "opencivicdata_organization"});
    INPUTS.put("state_bill_sponsors", new String[] {"opencivicdata_jurisdiction",
        "opencivicdata_legislativesession", "opencivicdata_bill",
        "opencivicdata_billsponsorship", "opencivicdata_person"});
    INPUTS.put("state_roll_call_votes", new String[] {"opencivicdata_jurisdiction",
        "opencivicdata_legislativesession", "opencivicdata_bill", "opencivicdata_organization",
        "opencivicdata_voteevent", "opencivicdata_votecount"});
    INPUTS.put("state_legislator_votes", new String[] {"opencivicdata_jurisdiction",
        "opencivicdata_legislativesession", "opencivicdata_bill", "opencivicdata_voteevent",
        "opencivicdata_personvote", "opencivicdata_person"});
  }

  /** Columns holding a PostgreSQL array literal, published as "; "-separated text. */
  private static final String[] ARRAY_COLUMNS =
      {"bill_classification", "subjects", "motion_classification"};

  /** Postal and FIPS codes of the jurisdictions in scope, as a SQL VALUES list. */
  private static final String STATE_VALUES = "('AL','01'),('AK','02'),('AZ','04'),('AR','05'),"
      + "('CA','06'),('CO','08'),('CT','09'),('DE','10'),('DC','11'),('FL','12'),('GA','13'),"
      + "('HI','15'),('ID','16'),('IL','17'),('IN','18'),('IA','19'),('KS','20'),('KY','21'),"
      + "('LA','22'),('ME','23'),('MD','24'),('MA','25'),('MI','26'),('MN','27'),('MS','28'),"
      + "('MO','29'),('MT','30'),('NE','31'),('NV','32'),('NH','33'),('NJ','34'),('NM','35'),"
      + "('NY','36'),('NC','37'),('ND','38'),('OH','39'),('OK','40'),('OR','41'),('PA','42'),"
      + "('RI','44'),('SC','45'),('SD','46'),('TN','47'),('TX','48'),('UT','49'),('VT','50'),"
      + "('VA','51'),('WA','53'),('WV','54'),('WI','55'),('WY','56'),('PR','72')";

  @Override public Iterator<Map<String, Object>> fetch(EtlPipelineConfig config,
      Map<String, String> variables) throws IOException {
    String table = config.getName();
    String[] inputs = INPUTS.get(table);
    if (inputs == null) {
      throw new IOException("Open States dump provider does not build table " + table);
    }
    String month = variables.get("dump_month");
    if (month == null) {
      throw new IOException(table + ": the dump_month dimension is not set");
    }
    String pgRestore = ModelOperand.getString("law.pgRestoreCommand");
    if (pgRestore == null || pgRestore.trim().isEmpty()) {
      throw new IOException(table + ": law.pgRestoreCommand is not set in the law schema model");
    }
    Map<String, OpenStatesDump.Table> extracted =
        new LinkedHashMap<String, OpenStatesDump.Table>();
    for (String input : inputs) {
      extracted.put(input, OpenStatesDump.table(month, input, pgRestore.trim()));
    }
    return query(table, extracted);
  }

  /** Runs the table's join over the extracted dump tables and streams the rows. */
  static Iterator<Map<String, Object>> query(String table,
      Map<String, OpenStatesDump.Table> extracted) throws IOException {
    Properties properties = new Properties();
    properties.setProperty("jdbc_stream_results", "true");
    Connection connection = null;
    boolean opened = false;
    try {
      connection = DriverManager.getConnection("jdbc:duckdb:", properties);
      Statement statement = connection.createStatement();
      statement.execute("SET memory_limit='4GB'");
      statement.execute("SET preserve_insertion_order=false");
      File spill = StagingDirectory.newTempDirectory("openstates-duckdb-").toFile();
      spill.deleteOnExit();
      statement.execute("SET temp_directory='" + literal(spill.getAbsolutePath()) + "'");
      for (Map.Entry<String, OpenStatesDump.Table> e : extracted.entrySet()) {
        statement.execute(view(e.getKey(), e.getValue()));
      }
      statement.execute(billsInScope());
      for (String step : preparation(table)) {
        statement.execute(step);
      }
      ResultSet rows = statement.executeQuery(sql(table));
      opened = true;
      return new RowIterator(table, connection, rows);
    } catch (SQLException e) {
      throw new IOException(table + ": DuckDB failed reading the Open States dump: "
          + e.getMessage(), e);
    } finally {
      if (!opened && connection != null) {
        close(connection);
      }
    }
  }

  /** A view over one extracted COPY text file: every column text, {@code \N} null. */
  private static String view(String name, OpenStatesDump.Table table) {
    StringBuilder columns = new StringBuilder();
    for (String column : table.columns) {
      columns.append(columns.length() == 0 ? "" : ", ")
          .append('\'').append(literal(column)).append("': 'VARCHAR'");
    }
    return "CREATE VIEW " + name + " AS SELECT * FROM read_csv('"
        + literal(table.file.getAbsolutePath()) + "', delim='\t', header=false, quote='', "
        + "escape='', nullstr='\\N', auto_detect=false, max_line_size=16777216, columns={"
        + columns + "})";
  }

  private static String billsInScope() {
    String started = "coalesce(nullif(b.first_action_date, ''), nullif(s.start_date, ''))";
    return "CREATE TEMP TABLE bills_in_scope AS "
        + "SELECT b.id AS bill_id, st.postal AS state_postal, st.fips AS state_fips, "
        + "s.identifier AS session_identifier, s.name AS session_name, "
        + "substr(" + started + ", 1, 4) AS start_year "
        + "FROM opencivicdata_bill b "
        + "JOIN opencivicdata_legislativesession s ON s.id = b.legislative_session_id "
        + "JOIN opencivicdata_jurisdiction j ON j.id = s.jurisdiction_id "
        + "JOIN (VALUES " + STATE_VALUES + ") st(postal, fips) ON st.postal = "
        + "upper(regexp_extract(j.id, '/(state|district|territory):([a-z]{2})/government$', 2)) "
        + "WHERE substr(" + started + ", 1, 4) >= '" + FIRST_YEAR + "'";
  }

  /**
   * Statements run before the table's query. Member votes are the one join over a dump table far
   * larger than memory: the small sides are materialized first and the join order is pinned, so
   * the member votes are the streamed probe side. Left to the optimizer, which cannot size a CSV
   * view, DuckDB builds on them instead and spills tens of gigabytes.
   */
  private static String[] preparation(String table) {
    if (!"state_legislator_votes".equals(table)) {
      return new String[0];
    }
    return new String[] {
        "CREATE TEMP TABLE votes_in_scope AS SELECT v.id AS vote_event_id, s.bill_id, "
            + "s.state_postal, substr(v.start_date, 1, 4) AS year "
            + "FROM bills_in_scope s JOIN opencivicdata_voteevent v ON v.bill_id = s.bill_id "
            + "WHERE v.start_date <> ''",
        "CREATE TEMP TABLE person_party AS "
            + "SELECT id, primary_party FROM opencivicdata_person",
        "SET disabled_optimizers='join_order,build_side_probe_side'"};
  }

  static String sql(String table) {
    if ("state_bills".equals(table)) {
      return "SELECT s.start_year AS year, s.bill_id, s.state_postal, s.state_fips, "
          + "s.session_identifier, s.session_name, b.identifier AS bill_identifier, b.title, "
          + "b.classification AS bill_classification, b.subject AS subjects, "
          + "o.classification AS chamber, "
          + "nullif(substr(b.first_action_date, 1, 10), '') AS first_action_date, "
          + "nullif(substr(b.latest_action_date, 1, 10), '') AS latest_action_date, "
          + "nullif(b.latest_action_description, '') AS latest_action_description, "
          + "nullif(substr(b.latest_passage_date, 1, 10), '') AS latest_passage_date "
          + "FROM bills_in_scope s JOIN opencivicdata_bill b ON b.id = s.bill_id "
          + "LEFT JOIN opencivicdata_organization o ON o.id = b.from_organization_id";
    }
    if ("state_bill_sponsors".equals(table)) {
      return "SELECT s.start_year AS year, sp.id AS sponsorship_id, s.bill_id, s.state_postal, "
          + "sp.name AS sponsor_name, sp.entity_type, "
          + "nullif(sp.classification, '') AS sponsor_role, "
          + "sp.\"primary\" AS is_primary, sp.person_id, "
          + "nullif(p.primary_party, '') AS party "
          + "FROM bills_in_scope s "
          + "JOIN opencivicdata_billsponsorship sp ON sp.bill_id = s.bill_id "
          + "LEFT JOIN opencivicdata_person p ON p.id = sp.person_id";
    }
    if ("state_roll_call_votes".equals(table)) {
      return "WITH counts AS (SELECT vote_event_id, "
          + "coalesce(sum(value::INTEGER) FILTER (WHERE \"option\" = 'yes'), 0)::INTEGER AS yes_count, "
          + "coalesce(sum(value::INTEGER) FILTER (WHERE \"option\" = 'no'), 0)::INTEGER AS no_count, "
          + "coalesce(sum(value::INTEGER) FILTER (WHERE \"option\" NOT IN ('yes', 'no')), 0)::INTEGER "
          + "AS other_count "
          + "FROM opencivicdata_votecount GROUP BY vote_event_id) "
          + "SELECT substr(v.start_date, 1, 4) AS year, v.id AS vote_event_id, s.bill_id, "
          + "s.state_postal, s.state_fips, o.classification AS chamber, o.name AS body_name, "
          + "substr(v.start_date, 1, 10) AS vote_date, "
          + "nullif(v.motion_text, '') AS motion_text, v.motion_classification, "
          + "v.result, c.yes_count, c.no_count, c.other_count "
          + "FROM bills_in_scope s JOIN opencivicdata_voteevent v ON v.bill_id = s.bill_id "
          + "LEFT JOIN opencivicdata_organization o ON o.id = v.organization_id "
          + "LEFT JOIN counts c ON c.vote_event_id = v.id "
          + "WHERE v.start_date <> ''";
    }
    if ("state_legislator_votes".equals(table)) {
      return "SELECT v.year, pv.id AS legislator_vote_id, v.vote_event_id, v.bill_id, "
          + "v.state_postal, pv.voter_id AS person_id, pv.voter_name, "
          + "nullif(p.primary_party, '') AS party, pv.\"option\" AS vote_cast "
          + "FROM opencivicdata_personvote pv "
          + "JOIN votes_in_scope v ON v.vote_event_id = pv.vote_event_id "
          + "LEFT JOIN person_party p ON p.id = pv.voter_id";
    }
    throw new IllegalArgumentException("Open States dump provider does not build table " + table);
  }

  private static String literal(String value) {
    return value.replace("'", "''");
  }

  private static void close(Connection connection) {
    try {
      connection.close();
    } catch (SQLException e) {
      LOGGER.warn("Open States dump: closing DuckDB failed: {}", e.getMessage());
    }
  }

  /** Decodes the backslash escapes of PostgreSQL COPY text format. */
  static String unescapeCopy(String value) {
    if (value.indexOf('\\') < 0) {
      return value;
    }
    StringBuilder out = new StringBuilder(value.length());
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (c != '\\' || i + 1 == value.length()) {
        out.append(c);
        continue;
      }
      char next = value.charAt(++i);
      switch (next) {
      case 'b':
        out.append('\b');
        break;
      case 'f':
        out.append('\f');
        break;
      case 'n':
        out.append('\n');
        break;
      case 'r':
        out.append('\r');
        break;
      case 't':
        out.append('\t');
        break;
      case 'v':
        out.append((char) 11);
        break;
      default:
        out.append(next);
      }
    }
    return out.toString();
  }

  /**
   * The elements of a PostgreSQL text-array literal ({@code {a,"b, c"}}) joined with "; ", or null
   * for an empty array.
   */
  static String joinArray(String literal) {
    if (literal.length() < 2 || literal.charAt(0) != '{'
        || literal.charAt(literal.length() - 1) != '}') {
      throw new IllegalArgumentException("Not a PostgreSQL array literal: " + literal);
    }
    List<String> elements = new ArrayList<String>();
    StringBuilder element = new StringBuilder();
    boolean quoted = false;
    for (int i = 1; i < literal.length() - 1; i++) {
      char c = literal.charAt(i);
      if (c == '\\') {
        element.append(literal.charAt(++i));
      } else if (c == '"') {
        quoted = !quoted;
      } else if (c == ',' && !quoted) {
        elements.add(element.toString());
        element.setLength(0);
      } else {
        element.append(c);
      }
    }
    if (literal.length() > 2) {
      elements.add(element.toString());
    }
    return elements.isEmpty() ? null : String.join("; ", elements);
  }

  /** Converts one result column's text to the published value. */
  static Object value(String column, String raw) {
    if (raw == null) {
      return null;
    }
    String text = unescapeCopy(raw);
    if ("year".equals(column)) {
      return Integer.valueOf(text);
    }
    if ("is_primary".equals(column)) {
      if (!"t".equals(text) && !"f".equals(text)) {
        throw new IllegalArgumentException("Not a PostgreSQL boolean: " + text);
      }
      return Boolean.valueOf("t".equals(text));
    }
    for (String array : ARRAY_COLUMNS) {
      if (array.equals(column)) {
        return joinArray(text);
      }
    }
    return text;
  }

  /** Streams a result set as row maps; an empty result fails, since no table here can be empty. */
  private static final class RowIterator implements Iterator<Map<String, Object>> {
    private final String table;
    private final Connection connection;
    private final ResultSet rows;
    private final String[] columns;
    private Map<String, Object> next;
    private long count;
    private boolean done;

    RowIterator(String table, Connection connection, ResultSet rows) throws SQLException {
      this.table = table;
      this.connection = connection;
      this.rows = rows;
      ResultSetMetaData meta = rows.getMetaData();
      this.columns = new String[meta.getColumnCount()];
      for (int i = 0; i < columns.length; i++) {
        columns[i] = meta.getColumnLabel(i + 1);
      }
    }

    @Override public boolean hasNext() {
      if (next == null && !done) {
        advance();
      }
      return next != null;
    }

    private void advance() {
      try {
        if (rows.next()) {
          Map<String, Object> row = new LinkedHashMap<String, Object>();
          for (int i = 0; i < columns.length; i++) {
            Object raw = rows.getObject(i + 1);
            row.put(columns[i], raw instanceof String ? value(columns[i], (String) raw) : raw);
          }
          next = row;
          count++;
          return;
        }
        done = true;
        close(connection);
        if (count == 0) {
          throw new UncheckedIOException(
              new IOException(table + ": the Open States dump produced no rows"));
        }
        LOGGER.info("{}: {} rows from the Open States dump", table, Long.valueOf(count));
      } catch (SQLException e) {
        throw new UncheckedIOException(
            new IOException(table + ": reading rows failed: " + e.getMessage(), e));
      }
    }

    @Override public Map<String, Object> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      Map<String, Object> row = next;
      next = null;
      return row;
    }
  }
}
