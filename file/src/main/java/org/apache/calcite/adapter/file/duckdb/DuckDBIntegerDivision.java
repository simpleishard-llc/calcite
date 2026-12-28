/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.adapter.file.duckdb;

import org.apache.calcite.rex.RexBuilder;
import org.apache.calcite.rex.RexCall;
import org.apache.calcite.rex.RexNode;
import org.apache.calcite.rex.RexShuttle;
import org.apache.calcite.sql.SqlBinaryOperator;
import org.apache.calcite.sql.SqlKind;
import org.apache.calcite.sql.fun.SqlStdOperatorTable;
import org.apache.calcite.sql.type.OperandTypes;
import org.apache.calcite.sql.type.ReturnTypes;
import org.apache.calcite.sql.type.SqlTypeFamily;

import java.util.ArrayList;
import java.util.List;

/**
 * Makes integer division pushed to DuckDB truncate, as it does in Calcite and PostgreSQL.
 *
 * <p>DuckDB's {@code /} always returns DOUBLE; its {@code //} operator is the one that performs
 * integer division. A division whose Calcite result type is an exact integer type is therefore
 * rewritten to {@link #INTEGER_DIVIDE}, which unparses as {@code a // b}, before the Project or
 * Filter containing it is pushed down.
 */
final class DuckDBIntegerDivision {
  /** DuckDB's integer division operator, with the precedence of {@code /}. */
  static final SqlBinaryOperator INTEGER_DIVIDE =
      new SqlBinaryOperator("//", SqlKind.OTHER, SqlStdOperatorTable.DIVIDE.getLeftPrec(), true,
          ReturnTypes.ARG0_NULLABLE, null, OperandTypes.NUMERIC_NUMERIC);

  private DuckDBIntegerDivision() {
  }

  /** Rewrites every integer-typed division in {@code node}. */
  static RexNode rewrite(RexBuilder rexBuilder, RexNode node) {
    return node.accept(new Rewriter(rexBuilder));
  }

  /** Rewrites every integer-typed division in {@code nodes}. */
  static List<RexNode> rewrite(RexBuilder rexBuilder, List<? extends RexNode> nodes) {
    final List<RexNode> result = new ArrayList<>(nodes.size());
    for (RexNode node : nodes) {
      result.add(rewrite(rexBuilder, node));
    }
    return result;
  }

  /** Replaces integer-typed {@code DIVIDE} calls with {@link #INTEGER_DIVIDE}. */
  private static final class Rewriter extends RexShuttle {
    private final RexBuilder rexBuilder;

    Rewriter(RexBuilder rexBuilder) {
      this.rexBuilder = rexBuilder;
    }

    @Override public RexNode visitCall(RexCall call) {
      final RexCall visited = (RexCall) super.visitCall(call);
      if (visited.getKind() == SqlKind.DIVIDE
          && visited.getOperands().size() == 2
          && SqlTypeFamily.INTEGER.contains(visited.getType())) {
        return rexBuilder.makeCall(visited.getType(), INTEGER_DIVIDE, visited.getOperands());
      }
      return visited;
    }
  }
}
