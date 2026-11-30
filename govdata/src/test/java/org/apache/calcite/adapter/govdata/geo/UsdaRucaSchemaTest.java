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
package org.apache.calcite.adapter.govdata.geo;

import org.apache.calcite.adapter.file.etl.ColumnConfig;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Checks that every column declared for geo.ruca_codes resolves to a value in the records
 * {@link UsdaDataProvider} emits, using the same effective-source name the writer looks up.
 */
@Tag("unit")
class UsdaRucaSchemaTest {

  private static final String CSV =
      "TractFIPS20,StateFIPS20,CountyFIPS20,PrimaryRUCA,PrimaryRUCADescription,"
          + "SecondaryRUCA,Population\n"
          + "01001020100,01,01001,10,\"Rural area\",10.3,1775\n";

  @SuppressWarnings("unchecked")
  private static List<ColumnConfig> rucaColumns() throws IOException {
    LoaderOptions options = new LoaderOptions();
    options.setMaxAliasesForCollections(500);
    try (InputStream in = UsdaRucaSchemaTest.class.getResourceAsStream("/geo/geo-schema.yaml")) {
      assertNotNull(in, "geo-schema.yaml is not on the classpath");
      Map<String, Object> schema = new Yaml(options).load(in);
      for (Object o : (List<Object>) schema.get("partitionedTables")) {
        Map<String, Object> table = (Map<String, Object>) o;
        if ("ruca_codes".equals(table.get("name"))) {
          return ColumnConfig.fromList((List<?>) table.get("columns"));
        }
      }
    }
    return fail("ruca_codes is not declared in geo-schema.yaml");
  }

  @Test void everyDeclaredColumnIsFilledFromTheSourceFile() throws IOException {
    Map<String, Object> record = new UsdaDataProvider().parseRucaCsv(CSV, "2020").get(0);

    Map<String, Object> expected = new java.util.LinkedHashMap<String, Object>();
    expected.put("tract_fips_20", "01001020100");
    expected.put("state_fips_20", "01");
    expected.put("county_fips_20", "01001");
    expected.put("primary_ruca", 10);
    expected.put("secondary_ruca", 10.3);
    expected.put("primary_ruca_description", "Rural area");
    expected.put("population", 1775);

    Map<String, Object> actual = new java.util.LinkedHashMap<String, Object>();
    for (ColumnConfig column : rucaColumns()) {
      Object value = null;
      for (Map.Entry<String, Object> field : record.entrySet()) {
        if (field.getKey().equalsIgnoreCase(column.getEffectiveSource())) {
          value = field.getValue();
        }
      }
      actual.put(column.getName(), value);
    }

    assertEquals(expected, actual);
  }
}
