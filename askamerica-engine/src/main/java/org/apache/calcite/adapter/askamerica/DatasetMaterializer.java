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
package org.apache.calcite.adapter.askamerica;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Turns the rows of a dataset's SELECT into a self-contained SELECT over an inline
 * {@code VALUES} list, so a registered dataset is computed once and later statements read the
 * captured rows instead of re-running the definition's joins.
 *
 * <p>Every column is cast to the type the definition produced, so an all-NULL column or an
 * integer column holding small values keeps the type the original SELECT had.
 */
final class DatasetMaterializer {
  /** Default maximum number of rows a dataset may hold. */
  static final int DEFAULT_MAX_ROWS = 20_000;

  private DatasetMaterializer() {
  }

  /**
   * Reads at most {@code maxRows} rows from {@code rs} and returns the equivalent SELECT.
   *
   * @throws IllegalArgumentException if the result has more than {@code maxRows} rows or a
   *     column type that cannot be written as a literal; the message names {@code dataset}
   */
  static String toValuesSelect(String dataset, ResultSet rs, int maxRows) throws SQLException {
    ResultSetMetaData meta = rs.getMetaData();
    int cols = meta.getColumnCount();
    String[] names = new String[cols];
    String[] sqlTypes = new String[cols];
    int[] jdbcTypes = new int[cols];
    for (int i = 0; i < cols; i++) {
      names[i] = quoteIdent(meta.getColumnLabel(i + 1));
      jdbcTypes[i] = meta.getColumnType(i + 1);
      sqlTypes[i] = castType(dataset, meta.getColumnLabel(i + 1), jdbcTypes[i],
          meta.getPrecision(i + 1), meta.getScale(i + 1));
    }
    StringBuilder values = new StringBuilder();
    int rows = 0;
    while (rs.next()) {
      if (++rows > maxRows) {
        throw new IllegalArgumentException("Dataset '" + dataset + "' has more than " + maxRows
            + " rows. Aggregate it or narrow its definition (a WHERE on year or state, or a "
            + "GROUP BY) and define it again.");
      }
      if (values.length() > 0) {
        values.append(", ");
      }
      values.append('(');
      for (int i = 0; i < cols; i++) {
        if (i > 0) {
          values.append(", ");
        }
        values.append(literal(rs, i + 1, jdbcTypes[i]));
      }
      values.append(')');
    }
    StringBuilder out = new StringBuilder("SELECT ");
    for (int i = 0; i < cols; i++) {
      if (i > 0) {
        out.append(", ");
      }
      out.append("CAST(").append(rows == 0 ? "NULL" : names[i]).append(" AS ")
          .append(sqlTypes[i]).append(") AS ").append(names[i]);
    }
    if (rows == 0) {
      return out.append(" FROM (VALUES (").append(nulls(cols)).append(")) AS v WHERE 1 = 0")
          .toString();
    }
    out.append(" FROM (VALUES ").append(values).append(") AS v(");
    for (int i = 0; i < cols; i++) {
      out.append(i > 0 ? ", " : "").append(names[i]);
    }
    return out.append(')').toString();
  }

  private static String nulls(int cols) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < cols; i++) {
      sb.append(i > 0 ? ", " : "").append("NULL");
    }
    return sb.toString();
  }

  private static String literal(ResultSet rs, int col, int jdbcType) throws SQLException {
    switch (jdbcType) {
    case Types.TINYINT: case Types.SMALLINT: case Types.INTEGER: case Types.BIGINT: {
      long v = rs.getLong(col);
      return rs.wasNull() ? "NULL" : Long.toString(v);
    }
    case Types.REAL: case Types.FLOAT: case Types.DOUBLE: {
      double v = rs.getDouble(col);
      if (rs.wasNull()) {
        return "NULL";
      }
      if (Double.isNaN(v) || Double.isInfinite(v)) {
        throw new IllegalArgumentException("Column " + rs.getMetaData().getColumnLabel(col)
            + " holds a non-finite number, which cannot be stored in a dataset.");
      }
      return approximateLiteral(v);
    }
    case Types.DECIMAL: case Types.NUMERIC: {
      java.math.BigDecimal v = rs.getBigDecimal(col);
      return v == null ? "NULL" : v.toPlainString();
    }
    case Types.BOOLEAN: case Types.BIT: {
      boolean v = rs.getBoolean(col);
      return rs.wasNull() ? "NULL" : (v ? "TRUE" : "FALSE");
    }
    case Types.DATE: {
      java.sql.Date v = rs.getDate(col);
      return v == null ? "NULL" : "DATE '" + v + "'";
    }
    case Types.TIMESTAMP: {
      java.sql.Timestamp v = rs.getTimestamp(col);
      return v == null ? "NULL" : "TIMESTAMP '" + v + "'";
    }
    default: {
      String v = rs.getString(col);
      return v == null ? "NULL" : "'" + v.replace("'", "''") + "'";
    }
    }
  }

  /**
   * Writes {@code v} as an approximate-numeric literal. {@link Double#toString} gives a plain
   * decimal (e.g. {@code 1.5}) in the ordinary range and an exponent form ({@code 1.0E-9})
   * outside it; Calcite types the first as DECIMAL and the second as DOUBLE, and a VALUES
   * column holding both fails at execution with a ClassCastException. An explicit exponent on
   * every literal keeps the whole column DOUBLE.
   */
  private static String approximateLiteral(double v) {
    String text = Double.toString(v);
    return text.indexOf('E') >= 0 ? text : text + "E0";
  }

  private static String castType(String dataset, String column, int jdbcType, int precision,
      int scale) {
    switch (jdbcType) {
    case Types.TINYINT: return "TINYINT";
    case Types.SMALLINT: return "SMALLINT";
    case Types.INTEGER: return "INTEGER";
    case Types.BIGINT: return "BIGINT";
    case Types.REAL: case Types.FLOAT: case Types.DOUBLE: return "DOUBLE";
    case Types.DECIMAL: case Types.NUMERIC:
      return "DECIMAL(" + Math.max(precision, 1) + ", " + Math.max(scale, 0) + ")";
    case Types.BOOLEAN: case Types.BIT: return "BOOLEAN";
    case Types.DATE: return "DATE";
    case Types.TIMESTAMP: return "TIMESTAMP";
    case Types.CHAR: case Types.VARCHAR: case Types.LONGVARCHAR: return "VARCHAR";
    default:
      throw new IllegalArgumentException("Dataset '" + dataset + "' column '" + column
          + "' has a type (JDBC " + jdbcType + ") that a dataset cannot hold; cast it to a "
          + "number or text in the definition.");
    }
  }

  private static String quoteIdent(String name) {
    return "\"" + name.replace("\"", "\"\"") + "\"";
  }
}
