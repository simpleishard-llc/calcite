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

import org.apache.calcite.adapter.jdbc.JdbcConvention;
import org.apache.calcite.adapter.jdbc.JdbcRules;
import org.apache.calcite.plan.Convention;
import org.apache.calcite.plan.RelOptRule;
import org.apache.calcite.plan.RelOptRuleCall;
import org.apache.calcite.rel.InvalidRelException;
import org.apache.calcite.rel.RelNode;
import org.apache.calcite.rel.convert.ConverterRule;
import org.apache.calcite.rel.core.Join;
import org.apache.calcite.rel.core.JoinRelType;

import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Rule to convert a {@link Join} to a {@link JdbcRules.JdbcJoin}, registered in place of (not
 * alongside) core Calcite's stock {@code JdbcJoinRule}. The stock rule accepts a join condition
 * only when it is built from comparisons, boolean connectives and casts, so a condition holding
 * any other call, for example a {@code LIKE} on a text column that
 * {@code FILTER_INTO_JOIN} folded in from a predicate spanning both inputs, kept the whole join
 * in Enumerable. Both inputs were then pulled into the JVM, which for a join against a table
 * with a large text column exhausts the heap. DuckDB evaluates any condition its dialect can
 * unparse, so this rule applies the same test {@link DuckDBFilterRule} does: no unrecognized
 * user-defined function and no array read off a correlation variable.
 * Semi and anti joins stay declined, as in the stock rule, since they have fewer columns than a
 * regular join.
 */
public class DuckDBJoinRule extends ConverterRule {
  /** Creates a DuckDBJoinRule. */
  public static DuckDBJoinRule create(JdbcConvention out) {
    return Config.INSTANCE
        .withConversion(Join.class,
            join -> join.getJoinType() != JoinRelType.SEMI
                && join.getJoinType() != JoinRelType.ANTI
                && !DuckDBFunctionMapping.hasUnsupportedUserDefinedFunction(join.getCondition())
                && !DuckDBFunctionMapping.hasUnbindableCorrelateArrayReference(
                    join.getCondition()),
            Convention.NONE, out, "DuckDBJoinRule")
        .withRuleFactory(DuckDBJoinRule::new)
        .toRule(DuckDBJoinRule.class);
  }

  /** Called from the Config. */
  protected DuckDBJoinRule(Config config) {
    super(config);
  }

  @Override public boolean matches(RelOptRuleCall call) {
    final Join join = call.rel(0);
    return ((JdbcConvention) getOutConvention()).dialect.supportsJoinType(join.getJoinType());
  }

  @Override public @Nullable RelNode convert(RelNode rel) {
    final Join join = (Join) rel;
    final List<RelNode> newInputs = new ArrayList<>();
    for (RelNode input : join.getInputs()) {
      newInputs.add(RelOptRule.convert(input, input.getTraitSet().replace(out)));
    }
    try {
      return new JdbcRules.JdbcJoin(
          join.getCluster(),
          join.getTraitSet().replace(out),
          newInputs.get(0),
          newInputs.get(1),
          join.getCondition(),
          join.getVariablesSet(),
          join.getJoinType());
    } catch (InvalidRelException e) {
      return null;
    }
  }
}
