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
package org.apache.calcite.adapter.file.iceberg;

import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import org.apache.iceberg.PartitionSpec;
import org.apache.iceberg.Schema;
import org.apache.iceberg.Table;
import org.apache.iceberg.data.IcebergGenerics;
import org.apache.iceberg.data.Record;
import org.apache.iceberg.io.CloseableIterable;
import org.apache.iceberg.types.Types;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests {@link DropColumnRunner}. */
@Tag("unit")
public class DropColumnRunnerTest {

  @TempDir
  Path tempDir;

  private Table table;
  private IcebergTableWriter writer;

  @BeforeEach void setUp() throws Exception {
    Schema schema = new Schema(
        Types.NestedField.optional(1, "id", Types.IntegerType.get()),
        Types.NestedField.optional(2, "empty_col", Types.StringType.get()),
        Types.NestedField.optional(3, "year", Types.IntegerType.get()));
    Map<String, Object> catalogConfig = new HashMap<>();
    catalogConfig.put("catalogType", "hadoop");
    catalogConfig.put("warehousePath", tempDir.resolve("warehouse").toString());
    table = IcebergCatalogManager.createTable(catalogConfig, "drop_column", schema,
        PartitionSpec.builderFor(schema).identity("year").build());
    writer = new IcebergTableWriter(table, new LocalFileStorageProvider());
  }

  @AfterEach void tearDown() {
    IcebergCatalogManager.clearCache();
  }

  private void write(int year, String emptyColValue) throws Exception {
    List<Map<String, Object>> rows = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("id", i);
      row.put("empty_col", i == 0 ? emptyColValue : null);
      row.put("year", year);
      rows.add(row);
    }
    writer.replacePartitionsDataFiles(Collections.singletonList(
        writer.writeRecords(rows, Collections.singletonMap("year", String.valueOf(year)))));
  }

  private int rowCount() throws Exception {
    table.refresh();
    int count = 0;
    try (CloseableIterable<Record> records = IcebergGenerics.read(table).build()) {
      for (Record record : records) {
        assertNotNull(record.getField("id"));
        count++;
      }
    }
    return count;
  }

  @Test void dropsAnAllNullColumnAndKeepsEveryRow() throws Exception {
    write(2024, null);
    write(2025, null);
    assertTrue(DropColumnRunner.dropEmptyColumn(table, "empty_col", true));
    table.refresh();
    assertNull(table.schema().findField("empty_col"));
    assertEquals(6, rowCount());
  }

  @Test void reportOnlyLeavesTheColumn() throws Exception {
    write(2024, null);
    assertFalse(DropColumnRunner.dropEmptyColumn(table, "empty_col", false));
    table.refresh();
    assertNotNull(table.schema().findField("empty_col"));
  }

  @Test void refusesAColumnWithAValueInAnyFile() throws Exception {
    write(2024, null);
    write(2025, "x");
    IllegalStateException e = assertThrows(IllegalStateException.class,
        () -> DropColumnRunner.dropEmptyColumn(table, "empty_col", true));
    assertTrue(e.getMessage().contains("holds 1 value(s)"), e.getMessage());
    table.refresh();
    assertNotNull(table.schema().findField("empty_col"));
  }

  @Test void refusesAPartitionColumn() {
    assertThrows(IllegalArgumentException.class,
        () -> DropColumnRunner.dropEmptyColumn(table, "year", true));
  }

  @Test void refusesAnUnknownColumn() {
    assertThrows(IllegalArgumentException.class,
        () -> DropColumnRunner.dropEmptyColumn(table, "no_such_column", true));
  }
}
