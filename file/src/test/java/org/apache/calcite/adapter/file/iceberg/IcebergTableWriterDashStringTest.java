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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * A "-" value is a real code in a STRING column (NNDSS flag "-" = no reported cases) and must
 * survive the write; in a numeric column it stays a missing-value marker.
 */
@Tag("unit")
class IcebergTableWriterDashStringTest {

  @TempDir
  Path tempDir;

  @AfterEach
  void tearDown() {
    IcebergCatalogManager.clearCache();
  }

  @Test void dashKeptInStringColumnAndNullInIntegerColumn() throws Exception {
    Map<String, Object> catalogConfig = new HashMap<>();
    catalogConfig.put("catalogType", "hadoop");
    catalogConfig.put("warehousePath", tempDir.resolve("warehouse").toString());
    Table table = IcebergCatalogManager.createTable(catalogConfig, "dash",
        new Schema(
            Types.NestedField.optional(1, "flag", Types.StringType.get()),
            Types.NestedField.optional(2, "n", Types.IntegerType.get())),
        PartitionSpec.unpartitioned());
    IcebergTableWriter writer = new IcebergTableWriter(table, new LocalFileStorageProvider());

    Map<String, Object> r = new HashMap<>();
    r.put("flag", "-");
    r.put("n", "-");
    List<Map<String, Object>> records = new ArrayList<>();
    records.add(r);
    DataFile df = writer.writeRecords(records, null);
    writer.commitDataFiles(java.util.Collections.singletonList(df), null);

    table.refresh();
    try (CloseableIterable<Record> rows = IcebergGenerics.read(table).build()) {
      int count = 0;
      for (Record rec : rows) {
        count++;
        assertEquals("-", rec.getField("flag"));
        assertNull(rec.getField("n"));
      }
      assertEquals(1, count);
    }
  }
}
