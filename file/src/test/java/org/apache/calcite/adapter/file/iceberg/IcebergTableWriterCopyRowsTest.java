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

import org.apache.iceberg.DataFile;
import org.apache.iceberg.PartitionSpec;
import org.apache.iceberg.Schema;
import org.apache.iceberg.Table;
import org.apache.iceberg.data.IcebergGenerics;
import org.apache.iceberg.data.Record;
import org.apache.iceberg.io.CloseableIterable;
import org.apache.iceberg.types.Types;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Rows of a file written under one schema move into a table whose columns were renumbered by a
 * rebuild, matching by name.
 */
@Tag("unit")
class IcebergTableWriterCopyRowsTest {

  @TempDir
  Path tempDir;

  @AfterEach
  void tearDown() {
    IcebergCatalogManager.clearCache();
  }

  private Table create(String name, Schema schema) {
    Map<String, Object> catalogConfig = new HashMap<String, Object>();
    catalogConfig.put("catalogType", "hadoop");
    catalogConfig.put("warehousePath", tempDir.resolve("warehouse").toString());
    return IcebergCatalogManager.createTable(catalogConfig, name, schema,
        PartitionSpec.builderFor(schema).identity("year").build());
  }

  private static Schema oldSchema() {
    return new Schema(
        Types.NestedField.optional(1, "first_name", Types.StringType.get()),
        Types.NestedField.optional(2, "last_name", Types.StringType.get()),
        Types.NestedField.optional(3, "year", Types.StringType.get()));
  }

  private static Schema renumberedSchema() {
    return new Schema(
        Types.NestedField.optional(1, "first_name", Types.StringType.get()),
        Types.NestedField.optional(2, "middle_name", Types.StringType.get()),
        Types.NestedField.optional(3, "last_name", Types.StringType.get()),
        Types.NestedField.optional(4, "year", Types.StringType.get()));
  }

  private DataFile writeOldFile() throws Exception {
    Table old = create("old_layout", oldSchema());
    IcebergTableWriter writer = new IcebergTableWriter(old, new LocalFileStorageProvider());
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (String[] r : new String[][] {{"ADA", "LOVELACE"}, {"ALAN", "TURING"}}) {
      Map<String, Object> row = new HashMap<String, Object>();
      row.put("first_name", r[0]);
      row.put("last_name", r[1]);
      row.put("year", "2018");
      rows.add(row);
    }
    return writer.writeRecords(rows, Collections.singletonMap("year", "2018"));
  }

  @Test void namedColumnsFollowTheirNamesNotTheirFieldIds() throws Exception {
    DataFile source = writeOldFile();
    Table target = create("new_layout", renumberedSchema());
    IcebergTableWriter writer = new IcebergTableWriter(target, new LocalFileStorageProvider());

    DataFile copied = writer.copyRowsFromParquet(source.path().toString(), oldSchema(),
        new HashSet<String>(Arrays.asList("middle_name")),
        Collections.singletonMap("year", "2018"));
    writer.bulkCommitDataFiles(Collections.singletonList(copied));

    target.refresh();
    Set<String> seen = new HashSet<String>();
    try (CloseableIterable<Record> records = IcebergGenerics.read(target).build()) {
      for (Record r : records) {
        assertNull(r.getField("middle_name"));
        assertEquals("2018", r.getField("year"));
        seen.add(r.getField("first_name") + " " + r.getField("last_name"));
      }
    }
    assertEquals(new HashSet<String>(Arrays.asList("ADA LOVELACE", "ALAN TURING")), seen);
    assertEquals(2, copied.recordCount());
  }

  @Test void aMissingColumnNotListedAsNullIsRefused() throws Exception {
    DataFile source = writeOldFile();
    Table target = create("new_layout", renumberedSchema());
    IcebergTableWriter writer = new IcebergTableWriter(target, new LocalFileStorageProvider());
    LinkedHashMap<String, String> partition = new LinkedHashMap<String, String>();
    partition.put("year", "2018");

    assertThrows(IllegalArgumentException.class,
        () -> writer.copyRowsFromParquet(source.path().toString(), oldSchema(),
            new HashSet<String>(), partition));
  }

  @Test void aSourceColumnTheTargetLacksIsRefused() throws Exception {
    DataFile source = writeOldFile();
    Schema narrower = new Schema(
        Types.NestedField.optional(1, "first_name", Types.StringType.get()),
        Types.NestedField.optional(2, "year", Types.StringType.get()));
    Table target = create("narrow", narrower);
    IcebergTableWriter writer = new IcebergTableWriter(target, new LocalFileStorageProvider());

    assertThrows(IllegalArgumentException.class,
        () -> writer.copyRowsFromParquet(source.path().toString(), oldSchema(),
            new HashSet<String>(), Collections.singletonMap("year", "2018")));
  }
}
