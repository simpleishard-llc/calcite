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

import org.apache.calcite.sql.SqlBasicCall;
import org.apache.calcite.sql.SqlCall;
import org.apache.calcite.sql.SqlIdentifier;
import org.apache.calcite.sql.SqlJoin;
import org.apache.calcite.sql.SqlKind;
import org.apache.calcite.sql.SqlNode;
import org.apache.calcite.sql.SqlNodeList;
import org.apache.calcite.sql.SqlOrderBy;
import org.apache.calcite.sql.SqlSelect;
import org.apache.calcite.sql.SqlWith;
import org.apache.calcite.sql.SqlWithItem;
import org.apache.calcite.sql.fun.SqlCase;
import org.apache.calcite.sql.parser.SqlParseException;
import org.apache.calcite.sql.parser.SqlParser;
import org.apache.calcite.sql.parser.babel.SqlBabelParserImpl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tells whether an output column of a statement is computed as a difference, such as a percent
 * change, a subtraction of two levels or a value carried from such an expression through a
 * subquery or a {@code WITH} item. A difference is legitimately negative and unbounded, whatever
 * its name says; a value read from a table is not one.
 */
final class DifferenceColumns {

  /** A {@code WITH} item or derived table, with the names visible inside it. */
  private static final class Source {
    private final String alias;
    private final SqlNode query;
    private final Map<String, Source> scope;

    private Source(String alias, SqlNode query, Map<String, Source> scope) {
      this.alias = alias;
      this.query = query;
      this.scope = scope;
    }
  }

  private final SqlNode root;

  private DifferenceColumns(SqlNode root) {
    this.root = root;
  }

  /** Parses {@code sql} as the engine runs it. */
  static DifferenceColumns of(String sql) throws SqlParseException {
    String text = McpServer.normalizeCallerSql(sql).replaceAll(";\\s*$", "");
    return new DifferenceColumns(SqlParser.create(text,
        SqlParser.config().withParserFactory(SqlBabelParserImpl.FACTORY)).parseQuery());
  }

  boolean contains(String column) {
    return column(root, column, new HashMap<String, Source>());
  }

  private static boolean column(SqlNode query, String name, Map<String, Source> scope) {
    if (query instanceof SqlOrderBy) {
      return column(((SqlOrderBy) query).query, name, scope);
    }
    if (query instanceof SqlWith) {
      Map<String, Source> inner = new HashMap<>(scope);
      for (SqlNode node : ((SqlWith) query).withList) {
        SqlWithItem item = (SqlWithItem) node;
        String alias = item.name.getSimple().toLowerCase(Locale.ROOT);
        inner.put(alias, new Source(alias, item.query, new HashMap<>(inner)));
      }
      return column(((SqlWith) query).body, name, inner);
    }
    if (query instanceof SqlSelect) {
      return selected((SqlSelect) query, name, scope);
    }
    if (isSetOperation(query)) {
      // Rows come from every branch, so each branch has to produce a difference.
      for (SqlNode branch : ((SqlCall) query).getOperandList()) {
        if (!column(branch, name, scope)) {
          return false;
        }
      }
      return true;
    }
    return false;
  }

  private static boolean isSetOperation(SqlNode node) {
    return node.getKind() == SqlKind.UNION || node.getKind() == SqlKind.INTERSECT
        || node.getKind() == SqlKind.EXCEPT;
  }

  private static boolean selected(SqlSelect select, String name, Map<String, Source> scope) {
    boolean star = false;
    for (SqlNode item : select.getSelectList()) {
      SqlNode expr = item;
      String alias = null;
      if (item.getKind() == SqlKind.AS) {
        expr = ((SqlCall) item).operand(0);
        alias = ((SqlIdentifier) ((SqlCall) item).operand(1)).getSimple();
      } else if (item instanceof SqlIdentifier) {
        SqlIdentifier id = (SqlIdentifier) item;
        if (id.isStar()) {
          star = true;
          continue;
        }
        alias = id.names.get(id.names.size() - 1);
      }
      if (alias != null && alias.equalsIgnoreCase(name)) {
        return difference(expr, select, scope);
      }
    }
    if (star) {
      for (Source source : sources(select.getFrom(), scope)) {
        if (column(source.query, name, source.scope)) {
          return true;
        }
      }
    }
    return false;
  }

  private static boolean difference(SqlNode expr, SqlSelect select, Map<String, Source> scope) {
    if (expr instanceof SqlIdentifier) {
      SqlIdentifier id = (SqlIdentifier) expr;
      int last = id.names.size() - 1;
      for (Source source : sources(select.getFrom(), scope)) {
        if ((last == 0 || source.alias.equalsIgnoreCase(id.names.get(last - 1)))
            && column(source.query, id.names.get(last), source.scope)) {
          return true;
        }
      }
      return false;
    }
    if (expr instanceof SqlNodeList) {
      for (SqlNode node : (SqlNodeList) expr) {
        if (difference(node, select, scope)) {
          return true;
        }
      }
      return false;
    }
    if (expr instanceof SqlSelect || expr instanceof SqlOrderBy || expr instanceof SqlWith) {
      SqlNode first = expr;
      while (first instanceof SqlOrderBy) {
        first = ((SqlOrderBy) first).query;
      }
      if (!(first instanceof SqlSelect)) {
        return false;
      }
      SqlSelect subquery = (SqlSelect) first;
      SqlNode item = subquery.getSelectList().get(0);
      if (item.getKind() == SqlKind.AS) {
        item = ((SqlCall) item).operand(0);
      }
      return difference(item, subquery, scope);
    }
    if (expr instanceof SqlCase) {
      // The WHEN conditions choose a value; only the THEN and ELSE operands supply one.
      return difference(((SqlCase) expr).getThenOperands(), select, scope)
          || difference(((SqlCase) expr).getElseOperand(), select, scope);
    }
    if (!(expr instanceof SqlCall)) {
      return false;
    }
    SqlCall call = (SqlCall) expr;
    switch (call.getKind()) {
    case MINUS:
      return true;
    case COUNT:
      return false;
    case OVER:
    case FILTER:
      // The window or filter clause does not supply the value.
      return difference(call.operand(0), select, scope);
    default:
      for (SqlNode operand : call.getOperandList()) {
        if (operand != null && difference(operand, select, scope)) {
          return true;
        }
      }
      return false;
    }
  }

  /** The derived tables and {@code WITH} items a FROM clause reads; base tables compute nothing. */
  private static List<Source> sources(SqlNode from, Map<String, Source> scope) {
    List<Source> out = new ArrayList<>();
    collect(from, null, scope, out);
    return out;
  }

  private static void collect(SqlNode from, String alias, Map<String, Source> scope,
      List<Source> out) {
    if (from == null) {
      return;
    }
    if (from instanceof SqlJoin) {
      collect(((SqlJoin) from).getLeft(), null, scope, out);
      collect(((SqlJoin) from).getRight(), null, scope, out);
    } else if (from.getKind() == SqlKind.AS) {
      SqlBasicCall as = (SqlBasicCall) from;
      collect(as.operand(0), ((SqlIdentifier) as.operand(1)).getSimple(), scope, out);
    } else if (from instanceof SqlIdentifier) {
      SqlIdentifier id = (SqlIdentifier) from;
      Source item = id.names.size() == 1
          ? scope.get(id.names.get(0).toLowerCase(Locale.ROOT)) : null;
      if (item != null) {
        out.add(new Source(alias != null ? alias : item.alias, item.query, item.scope));
      }
    } else if (from instanceof SqlSelect || from instanceof SqlOrderBy
        || from instanceof SqlWith || isSetOperation(from)) {
      out.add(new Source(alias != null ? alias : "", from, scope));
    }
  }
}
