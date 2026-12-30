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
package org.apache.calcite.adapter.file.etl;

import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A config with fewer partition columns than the live table spec must fail before any write. */
@Tag("integration")
public class PartitionSpecCoverageTest {

  private static final String TABLE = "tickers";

  @TempDir File tempDir;

  private static MaterializeConfig config(File warehouse, List<String> partitionColumns) {
    List<MaterializePartitionConfig.ColumnDefinition> defs =
        new ArrayList<MaterializePartitionConfig.ColumnDefinition>();
    for (String c : partitionColumns) {
      defs.add(new MaterializePartitionConfig.ColumnDefinition(c, "VARCHAR"));
    }
    return MaterializeConfig.builder()
        .enabled(true)
        .format(MaterializeConfig.Format.ICEBERG)
        .name(TABLE)
        .targetTableId(TABLE)
        .output(MaterializeOutputConfig.builder().build())
        .columns(Arrays.asList(ColumnConfig.builder().name("symbol").type("VARCHAR").build()))
        .partition(MaterializePartitionConfig.builder()
            .columns(partitionColumns).columnDefinitions(defs).build())
        .iceberg(MaterializeConfig.IcebergConfig.builder()
            .catalogType(MaterializeConfig.IcebergConfig.CatalogType.HADOOP)
            .warehousePath(warehouse.getAbsolutePath())
            .namespace("default")
            .build())
        .build();
  }

  private void init(File warehouse, List<String> partitionColumns, String tag) throws Exception {
    try (IcebergMaterializationWriter writer =
             new IcebergMaterializationWriter(new LocalFileStorageProvider(),
                 warehouse.getAbsolutePath(), null, new File(tempDir, "work-" + tag))) {
      writer.initialize(config(warehouse, partitionColumns));
    }
  }

  @Test void fewerConfigColumnsThanSpecFailsNamingTableAndBothLists() throws Exception {
    File warehouse = new File(tempDir, "wh");
    init(warehouse, Arrays.asList("type", "as_of"), "create");
    IllegalStateException e = assertThrows(IllegalStateException.class,
        () -> init(warehouse, Collections.singletonList("type"), "narrow"));
    assertTrue(e.getMessage().contains(TABLE), e.getMessage());
    assertTrue(e.getMessage().contains("[type, as_of]"), e.getMessage());
    assertTrue(e.getMessage().contains("[type]"), e.getMessage());
    assertTrue(e.getMessage().contains("[as_of]"), e.getMessage());
  }

  @Test void matchingConfigLoads() throws Exception {
    File warehouse = new File(tempDir, "wh");
    init(warehouse, Arrays.asList("type", "as_of"), "create");
    assertDoesNotThrow(() -> init(warehouse, Arrays.asList("type", "as_of"), "same"));
  }

  @Test void widerConfigStillTakesTheRebuildPath() throws Exception {
    File warehouse = new File(tempDir, "wh");
    init(warehouse, Collections.singletonList("type"), "create");
    assertDoesNotThrow(() -> init(warehouse, Arrays.asList("type", "as_of"), "wide"));
  }
}
