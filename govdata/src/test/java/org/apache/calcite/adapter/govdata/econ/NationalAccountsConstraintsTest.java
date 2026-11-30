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
package org.apache.calcite.adapter.govdata.econ;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The declared keys of {@code econ.national_accounts} match its grain and name real columns,
 * and its numeric columns are declared with numeric types.
 */
@Tag("unit")
public class NationalAccountsConstraintsTest {

  @Test public void primaryKeyIsOneRowPerTableLineAndPeriod() throws IOException {
    Map<String, Object> econ = load("/econ/econ-schema.yaml");
    List<String> key = strings(constraints(econ).get("primaryKey"));

    assertEquals(Arrays.asList("table_id", "line_number", "time_period"), key);
    List<String> columns = columnNames(econ, "national_accounts");
    assertTrue(columns.containsAll(key), "primary key columns missing from " + columns);
  }

  @Test public void foreignKeyNamesColumnsOfBothTables() throws IOException {
    Map<String, Object> econ = load("/econ/econ-schema.yaml");
    Map<String, Object> reference = load("/econ/econ-reference-schema.yaml");
    List<?> foreignKeys = (List<?>) constraints(econ).get("foreignKeys");
    assertEquals(1, foreignKeys.size());
    Map<?, ?> foreignKey = (Map<?, ?>) foreignKeys.get(0);

    assertEquals("nipa_tables", foreignKey.get("targetTable"));
    assertEquals(Arrays.asList("table_id"), strings(foreignKey.get("columns")));
    assertEquals(Arrays.asList("table_name"), strings(foreignKey.get("targetColumns")));
    assertTrue(columnNames(econ, "national_accounts").contains("table_id"));
    assertTrue(columnNames(reference, "nipa_tables").contains("table_name"));
  }

  @Test public void numericColumnsDeclareNumericTypes() throws IOException {
    Map<String, Object> econ = load("/econ/econ-schema.yaml");

    assertEquals("integer", column(econ, "national_accounts", "line_number").get("type"));
    assertEquals("double", column(econ, "national_accounts", "value").get("type"));
  }

  private static Map<?, ?> column(Map<String, Object> schema, String table, String name) {
    for (Object candidate : (List<?>) schema.get("partitionedTables")) {
      Map<?, ?> definition = (Map<?, ?>) candidate;
      if (table.equals(definition.get("name"))) {
        for (Object column : (List<?>) definition.get("columns")) {
          if (name.equals(((Map<?, ?>) column).get("name"))) {
            return (Map<?, ?>) column;
          }
        }
      }
    }
    throw new AssertionError("column not declared: " + table + "." + name);
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> constraints(Map<String, Object> schema) {
    Map<String, Object> all = (Map<String, Object>) schema.get("constraints");
    return (Map<String, Object>) all.get("national_accounts");
  }

  private static List<String> columnNames(Map<String, Object> schema, String table) {
    for (Object candidate : (List<?>) schema.get("partitionedTables")) {
      Map<?, ?> definition = (Map<?, ?>) candidate;
      if (table.equals(definition.get("name"))) {
        List<String> names = new ArrayList<String>();
        for (Object column : (List<?>) definition.get("columns")) {
          names.add((String) ((Map<?, ?>) column).get("name"));
        }
        return names;
      }
    }
    throw new AssertionError("table not declared: " + table);
  }

  private static List<String> strings(Object value) {
    List<String> out = new ArrayList<String>();
    for (Object item : (List<?>) value) {
      out.add((String) item);
    }
    return out;
  }

  private static Map<String, Object> load(String resource) throws IOException {
    LoaderOptions options = new LoaderOptions();
    options.setMaxAliasesForCollections(500);
    try (InputStream in = NationalAccountsConstraintsTest.class.getResourceAsStream(resource)) {
      assertNotNull(in, "missing resource " + resource);
      return new Yaml(options).load(in);
    }
  }
}
