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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A declared primary key identifies a row, so it cannot consist of partition columns alone: every
 * row of one data file shares those values.
 */
@Tag("unit")
public class EconPrimaryKeyGrainTest {

  @Test public void noPrimaryKeyIsMadeOfPartitionColumnsOnly() throws IOException {
    Map<String, Object> econ = load("/econ/econ-schema.yaml");
    Map<?, ?> constraints = (Map<?, ?>) econ.get("constraints");

    List<String> partitionOnly = new ArrayList<String>();
    int checked = 0;
    for (Object candidate : (List<?>) econ.get("partitionedTables")) {
      Map<?, ?> table = (Map<?, ?>) candidate;
      Map<?, ?> declared = (Map<?, ?>) constraints.get(table.get("name"));
      if (declared == null || declared.get("primaryKey") == null) {
        continue;
      }
      List<?> key = (List<?>) declared.get("primaryKey");
      Map<?, ?> materialize = (Map<?, ?>) table.get("materialize");
      Map<?, ?> partition = (Map<?, ?>) materialize.get("partition");
      List<?> partitionColumns = (List<?>) partition.get("columns");
      checked++;
      if (partitionColumns.containsAll(key)) {
        partitionOnly.add(table.get("name") + " " + key);
      }
    }

    assertTrue(checked > 0, "no econ table with a primary key was checked");
    assertEquals(new ArrayList<String>(), partitionOnly);
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> load(String resource) throws IOException {
    LoaderOptions options = new LoaderOptions();
    options.setMaxAliasesForCollections(500);
    try (InputStream in = EconPrimaryKeyGrainTest.class.getResourceAsStream(resource)) {
      assertNotNull(in, resource);
      return (Map<String, Object>) new Yaml(options).load(in);
    }
  }
}
