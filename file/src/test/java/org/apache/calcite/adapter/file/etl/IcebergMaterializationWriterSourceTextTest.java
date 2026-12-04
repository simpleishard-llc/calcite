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
import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests that expression and direct columns of {@link IcebergMaterializationWriter} receive
 * date- and time-like source strings exactly as the source printed them.
 */
@Tag("unit")
public class IcebergMaterializationWriterSourceTextTest {

  @TempDir
  Path tempDir;

  private IcebergMaterializationWriter writer;

  @AfterEach
  void tearDown() throws IOException {
    if (writer != null) {
      writer.close();
    }
    IcebergCatalogManager.clearCache();
  }

  @Test void dayMonthAmbiguousDatesReachExpressionsUnchanged() throws Exception {
    List<Map<String, Object>> result =
        transform(
            Arrays.asList(expression("parsed",
                "CAST(TRY_STRPTIME(src.\"listed\", '%m-%d-%Y') AS DATE)::VARCHAR"),
                direct("listed")),
            rows("listed", "03-11-1967", "04-05-1970"));

    assertEquals("1967-03-11", result.get(0).get("parsed"));
    assertEquals("1970-04-05", result.get(1).get("parsed"));
    assertEquals("03-11-1967", result.get(0).get("listed"));
  }

  @Test void temporalLookingStringsAreNotRewritten() throws Exception {
    String[] values = {
        "24-03-05", "2024-3-5", "25-03-2024 10:11:12", "2024-03-05T10:11:12Z",
        "2024-03-05T10:11:12-05:00", "9:11", "10:11:12.500000"
    };
    for (String value : values) {
      List<Map<String, Object>> result =
          transform(Arrays.asList(expression("seen", "src.\"raw\"")), rows("raw", value));
      assertEquals(value, result.get(0).get("seen"));
      writer.close();
    }
  }

  @Test void nestedDatesAndOtherColumnTypesSurviveATimeColumn() throws Exception {
    Map<String, Object> nested = new LinkedHashMap<String, Object>();
    nested.put("when", "03-11-1967");
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("it's at", "9:11");
    row.put("count", 7);
    row.put("nested", nested);
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    rows.add(row);

    List<Map<String, Object>> result =
        transform(
            Arrays.asList(expression("at", "src.\"it's at\""),
                expression("total", "src.\"count\""),
                expression("inner_when", "src.\"nested\"")),
            rows);

    assertEquals("9:11", result.get(0).get("at"));
    assertEquals("7", result.get(0).get("total"));
    assertEquals("{'when': 03-11-1967}", result.get(0).get("inner_when"));
  }

  private static ColumnConfig expression(String name, String sql) {
    return ColumnConfig.builder().name(name).expression(sql).build();
  }

  private static ColumnConfig direct(String name) {
    return ColumnConfig.builder().name(name).source(name).build();
  }

  private static List<Map<String, Object>> rows(String key, String... values) {
    List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
    for (String value : values) {
      Map<String, Object> row = new LinkedHashMap<String, Object>();
      row.put(key, value);
      rows.add(row);
    }
    return rows;
  }

  @SuppressWarnings("unchecked")
  private List<Map<String, Object>> transform(List<ColumnConfig> columns,
      List<Map<String, Object>> rows) throws Exception {
    writer =
        new IcebergMaterializationWriter(new LocalFileStorageProvider(),
            tempDir.resolve("warehouse").toString(), null, tempDir.toFile());
    Field configField = IcebergMaterializationWriter.class.getDeclaredField("config");
    configField.setAccessible(true);
    configField.set(writer, MaterializeConfig.builder()
        .enabled(true)
        .format(MaterializeConfig.Format.ICEBERG)
        .columns(columns)
        .output(MaterializeOutputConfig.builder().build())
        .build());
    Method method =
        IcebergMaterializationWriter.class.getDeclaredMethod("transformRows", List.class, Map.class);
    method.setAccessible(true);
    return (List<Map<String, Object>>) method.invoke(writer, rows, null);
  }
}
