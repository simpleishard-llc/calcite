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
package org.apache.calcite.adapter.govdata;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Checks every schema YAML {@code constraints} entry against the tables the YAMLs declare: the
 * constrained table exists, each key and foreign-key column is a declared column or partition
 * column, and each foreign-key target table and column exists. The constraint loader skips an
 * unknown key column and binds an unknown target column by position, so a wrong name is never
 * reported at query time.
 */
@Tag("unit")
class ConstraintColumnsDeclaredTest {

  private static final List<String> SCHEMA_RESOURCES =
      Arrays.asList("ag/ag", "banking/banking", "census/census", "cftc/cftc", "crime/crime",
          "cyber/cyber-threat", "cyber/cyber-vuln", "disasters/disasters", "econ/econ",
          "econ/econ-reference", "edu/edu", "energy/energy", "environment/environment",
          "fec/fec", "fedregister/fedregister", "fiscal/fiscal", "fisheries/fisheries",
          "geo/geo", "health/health", "housing/housing", "lands/lands", "law/law",
          "officials/officials", "patents/patents", "ref/ref", "research/research", "sec/sec",
          "transport/transport", "weather/weather");

  private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{[^:}]+:([^}]*)}");
  private static final Pattern PATTERN_PARTITION = Pattern.compile("(\\w+)=");

  /** Schema name to table name to declared column names; a view has no column set (empty). */
  private static final Map<String, Map<String, Set<String>>> TABLES = new LinkedHashMap<>();
  private static final Map<String, Map<?, ?>> CONSTRAINTS = new LinkedHashMap<>();

  @BeforeAll
  static void loadSchemas() throws IOException {
    for (String resource : SCHEMA_RESOURCES) {
      String path = "/" + resource + "-schema.yaml";
      String schema = resource.substring(resource.indexOf('/') + 1).replace('-', '_');
      LoaderOptions options = new LoaderOptions();
      options.setMaxAliasesForCollections(500);
      options.setCodePointLimit(Integer.MAX_VALUE);
      try (InputStream in = ConstraintColumnsDeclaredTest.class.getResourceAsStream(path)) {
        if (in == null) {
          throw new IllegalStateException("Could not find " + path);
        }
        Map<?, ?> root = new Yaml(options).load(in);
        Map<String, Set<String>> tables = new LinkedHashMap<>();
        for (String section : Arrays.asList("partitionedTables", "tables", "views")) {
          for (Object item : list(root.get(section))) {
            Map<?, ?> table = (Map<?, ?>) item;
            tables.put(String.valueOf(table.get("name")), declaredColumns(table));
          }
        }
        TABLES.put(schema, tables);
        Object constraints = root.get("constraints");
        CONSTRAINTS.put(schema,
            constraints == null ? Collections.emptyMap() : (Map<?, ?>) constraints);
      }
    }
  }

  private static Set<String> declaredColumns(Map<?, ?> table) {
    Set<String> columns = new LinkedHashSet<>();
    for (Object column : list(table.get("columns"))) {
      columns.add(String.valueOf(((Map<?, ?>) column).get("name")));
    }
    if (columns.isEmpty()) {
      return columns;
    }
    Object materialize = table.get("materialize");
    if (materialize instanceof Map) {
      Object partition = ((Map<?, ?>) materialize).get("partition");
      if (partition instanceof Map) {
        for (Object column : list(((Map<?, ?>) partition).get("columns"))) {
          columns.add(String.valueOf(
              column instanceof Map ? ((Map<?, ?>) column).get("name") : column));
        }
      }
    }
    Object pattern = table.get("pattern");
    if (pattern != null) {
      Matcher matcher = PATTERN_PARTITION.matcher(pattern.toString());
      while (matcher.find()) {
        columns.add(matcher.group(1));
      }
    }
    return columns;
  }

  private static List<?> list(Object value) {
    if (value == null) {
      return Collections.emptyList();
    }
    return value instanceof List ? (List<?>) value : Collections.singletonList(value);
  }

  private static String resolve(Object value) {
    return PLACEHOLDER.matcher(String.valueOf(value)).replaceAll("$1");
  }

  @Test void everyConstrainedTableIsDeclared() {
    List<String> problems = new ArrayList<>();
    CONSTRAINTS.forEach((schema, constraints) -> {
      for (Object table : constraints.keySet()) {
        if (!TABLES.get(schema).containsKey(String.valueOf(table))) {
          problems.add(schema + "." + table);
        }
      }
    });
    assertEquals(Collections.emptyList(), problems);
  }

  @Test void everyKeyColumnIsDeclared() {
    List<String> problems = new ArrayList<>();
    int[] checked = {0};
    CONSTRAINTS.forEach((schema, constraints) -> constraints.forEach((table, value) -> {
      Set<String> columns = TABLES.get(schema).get(String.valueOf(table));
      if (columns == null || columns.isEmpty()) {
        return;
      }
      Map<?, ?> constraint = (Map<?, ?>) value;
      List<Object> keyColumns = new ArrayList<>(list(constraint.get("primaryKey")));
      for (String uniqueName : Arrays.asList("unique", "uniqueKeys")) {
        for (Object key : list(constraint.get(uniqueName))) {
          keyColumns.addAll(list(key));
        }
      }
      for (Object fk : list(constraint.get("foreignKeys"))) {
        keyColumns.addAll(list(((Map<?, ?>) fk).get("columns")));
      }
      for (Object column : keyColumns) {
        checked[0]++;
        if (!columns.contains(String.valueOf(column))) {
          problems.add(schema + "." + table + "." + column);
        }
      }
    }));
    assertFalse(checked[0] == 0, "no constraint columns were read");
    assertEquals(Collections.emptyList(), problems);
  }

  @Test void everyForeignKeyTargetIsDeclared() {
    List<String> problems = new ArrayList<>();
    CONSTRAINTS.forEach((schema, constraints) -> constraints.forEach((table, value) -> {
      for (Object item : list(((Map<?, ?>) value).get("foreignKeys"))) {
        Map<?, ?> fk = (Map<?, ?>) item;
        List<?> qualified = list(fk.get("targetTable"));
        String targetTable = String.valueOf(qualified.get(qualified.size() - 1));
        String targetSchema = qualified.size() > 1
            ? resolve(qualified.get(0))
            : fk.get("targetSchema") == null ? schema : resolve(fk.get("targetSchema"));
        String where = schema + "." + table + " -> " + targetSchema + "." + targetTable;
        Map<String, Set<String>> targetTables = TABLES.get(targetSchema);
        Set<String> columns = targetTables == null ? null : targetTables.get(targetTable);
        if (columns == null) {
          problems.add(where);
          continue;
        }
        if (columns.isEmpty()) {
          continue;
        }
        for (Object column : list(fk.get("targetColumns"))) {
          if (!columns.contains(String.valueOf(column))) {
            problems.add(where + "." + column);
          }
        }
      }
    }));
    assertEquals(Collections.emptyList(), problems);
  }
}
