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
package org.apache.calcite.adapter.file;

import org.apache.calcite.adapter.file.etl.NetworkOutageWait;
import org.apache.calcite.adapter.file.storage.LocalFileStorageProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests that a schema's network outage wait limit is in force while its ETL runs. */
@Tag("unit")
@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("network-outage-wait")
class FileSchemaBuilderOutageWaitTest {

  @TempDir
  File tempDir;

  @BeforeEach @AfterEach void noWait() {
    NetworkOutageWait.configureMinutes(0);
  }

  @Test void schemaLimitIsInForceDuringEtl() {
    List<Long> seen = new ArrayList<>();
    runEtl(builder(schema("25")), seen);
    assertEquals(Collections.singletonList(25L * 60_000L), seen);
  }

  @Test void operandOverridesSchemaLimit() {
    List<Long> seen = new ArrayList<>();
    runEtl(builder(schema("25")).operand("networkOutageWaitMinutes", 3), seen);
    assertEquals(Collections.singletonList(3L * 60_000L), seen);
  }

  @Test void nonNumericLimitFails() {
    FileSchemaBuilder builder = builder(schema("soon"));
    assertThrows(NumberFormatException.class, builder::runEtl);
  }

  private FileSchemaBuilder builder(Map<String, Object> config) {
    return FileSchemaBuilder.create()
        .schemaConfig(config)
        .storageProvider(new LocalFileStorageProvider())
        .operand("operatingDirectory", tempDir.getAbsolutePath());
  }

  /** Runs the ETL with its one table disabled, recording the limit seen at that point. */
  private static void runEtl(FileSchemaBuilder builder, List<Long> seen) {
    builder.isEnabled("probe", context -> {
      seen.add(NetworkOutageWait.maxWaitMs());
      return false;
    });
    builder.runEtl();
  }

  private Map<String, Object> schema(String minutes) {
    Map<String, Object> source = new LinkedHashMap<>();
    source.put("type", "http");
    source.put("url", "http://127.0.0.1:1/never-requested");
    Map<String, Object> table = new LinkedHashMap<>();
    table.put("name", "probe");
    table.put("source", source);
    Map<String, Object> output = new LinkedHashMap<>();
    output.put("location", tempDir.getAbsolutePath());
    Map<String, Object> materialize = new LinkedHashMap<>();
    materialize.put("output", output);
    table.put("materialize", materialize);
    Map<String, Object> config = new LinkedHashMap<>();
    config.put("name", "outage_test");
    config.put("networkOutageWaitMinutes", minutes);
    config.put("materializeDirectory", tempDir.getAbsolutePath());
    config.put("partitionedTables", Collections.singletonList(table));
    return config;
  }
}
