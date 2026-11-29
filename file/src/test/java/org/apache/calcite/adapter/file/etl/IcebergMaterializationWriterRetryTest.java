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

import org.apache.calcite.adapter.file.iceberg.IcebergCatalogManager;
import org.apache.calcite.adapter.file.iceberg.IcebergTableWriter;
import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;

/**
 * A data-file write that fails and is retried must not change the number of rows committed.
 */
@Tag("unit")
class IcebergMaterializationWriterRetryTest {

  private static final int ROWS = 10;

  @TempDir
  File tempDir;

  private IcebergMaterializationWriter writer;

  @AfterEach
  void tearDown() throws IOException {
    if (writer != null) {
      writer.close();
    }
    IcebergCatalogManager.clearCache();
  }

  @Test void testRetriedWriteCommitsEachRowOnce() throws Exception {
    IcebergTableWriter tableWriter = initialize("retry_once");
    Mockito.doCallRealMethod()
        .doThrow(new IOException("upload rejected"))
        .doCallRealMethod()
        .when(tableWriter).writeRecords(anyList(), anyMap());

    writer.writeBatch(rows().iterator(), partition());
    writer.commit();

    assertEquals(ROWS, writer.getCommittedRowCount());
  }

  @Test void testExhaustedRetriesFailTheBatch() throws Exception {
    IcebergTableWriter tableWriter = initialize("retry_exhausted");
    Mockito.doThrow(new IOException("upload rejected"))
        .when(tableWriter).writeRecords(anyList(), anyMap());

    assertThrows(IOException.class,
        () -> writer.writeBatch(rows().iterator(), partition()));

    Mockito.verify(tableWriter, Mockito.times(3)).writeRecords(anyList(), anyMap());
  }

  /** Creates a writer that chunks by 2 rows and flushes at 4, and spies on its file writes. */
  private IcebergTableWriter initialize(String tableName) throws Exception {
    writer =
        new IcebergMaterializationWriter(new LocalFileStorageProvider(),
            tempDir.getAbsolutePath(), null, tempDir);
    writer.initialize(MaterializeConfig.builder()
        .enabled(true)
        .format(MaterializeConfig.Format.ICEBERG)
        .name(tableName)
        .targetTableId(tableName)
        .columns(Arrays.asList(column("id", "INTEGER"), column("year", "INTEGER")))
        .partition(MaterializePartitionConfig.builder()
            .columns(Arrays.asList("year"))
            .build())
        .options(MaterializeOptionsConfig.builder().batchSize(2).build())
        .output(MaterializeOutputConfig.builder().build())
        .iceberg(MaterializeConfig.IcebergConfig.builder()
            .catalogType(MaterializeConfig.IcebergConfig.CatalogType.HADOOP)
            .warehousePath(tempDir.getAbsolutePath())
            .namespace("default")
            .retryDelayMs(1)
            .build())
        .build());
    set("batchSize", 2);
    set("flushThreshold", 4);
    Field field = IcebergMaterializationWriter.class.getDeclaredField("tableWriter");
    field.setAccessible(true);
    IcebergTableWriter spy = Mockito.spy((IcebergTableWriter) field.get(writer));
    field.set(writer, spy);
    return spy;
  }

  private void set(String name, Object value) throws Exception {
    Field field = IcebergMaterializationWriter.class.getDeclaredField(name);
    field.setAccessible(true);
    field.set(writer, value);
  }

  private static ColumnConfig column(String name, String type) {
    Map<String, Object> map = new HashMap<String, Object>();
    map.put("name", name);
    map.put("type", type);
    return ColumnConfig.fromMap(map);
  }

  private static List<Map<String, Object>> rows() {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (int i = 0; i < ROWS; i++) {
      Map<String, Object> row = new HashMap<String, Object>();
      row.put("id", i);
      rows.add(row);
    }
    return rows;
  }

  private static Map<String, String> partition() {
    Map<String, String> vars = new HashMap<String, String>();
    vars.put("year", "2021");
    return vars;
  }
}
