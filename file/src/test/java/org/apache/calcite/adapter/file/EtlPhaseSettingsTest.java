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

import org.apache.calcite.adapter.file.etl.ModelOperand;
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
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests that a schema resource's settings are readable while its hooks and ETL run. */
@Tag("unit")
@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("network-outage-wait")
class EtlPhaseSettingsTest {

  private static final String RESOURCE = "/etl-phase-settings-schema.yaml";

  @TempDir
  File tempDir;

  @BeforeEach @AfterEach void reset() {
    ModelOperand.clear();
    NetworkOutageWait.configureMinutes(0);
  }

  @Test void settingsAreReadableWhileHooksAreConfigured() {
    final List<Object> seen = new ArrayList<>();
    SubSchemaFactory factory = new SubSchemaFactory() {
      @Override public String getSchemaResourceName() {
        return RESOURCE;
      }

      @Override public void configureHooks(FileSchemaBuilder builder,
          Map<String, Object> operand) {
        seen.add(ModelOperand.getString("mounted.probeSetting"));
        seen.add(ModelOperand.getString("mounted.overriddenSetting"));
        seen.add(NetworkOutageWait.maxWaitMs());
      }
    };
    Map<String, Object> operand = new HashMap<>();
    operand.put("overriddenSetting", "from-model");
    operand.put("directory", tempDir.getAbsolutePath());
    operand.put("operatingDirectory", tempDir.getAbsolutePath());
    operand.put("autoDownload", false);

    ModelLifecycleProcessor.builder()
        .materializedStorage(new LocalFileStorageProvider())
        .addSchema("mounted", factory, operand)
        .build()
        .process();

    assertEquals(Arrays.<Object>asList("from-yaml", "from-model", 7L * 60_000L), seen);
  }

  @Test void settingsAreReadableDuringEtl() {
    final List<Object> seen = new ArrayList<>();
    Map<String, Object> source = new LinkedHashMap<>();
    source.put("type", "http");
    source.put("url", "http://127.0.0.1:1/never-requested");
    Map<String, Object> output = new LinkedHashMap<>();
    output.put("location", tempDir.getAbsolutePath());
    Map<String, Object> materialize = new LinkedHashMap<>();
    materialize.put("output", output);
    Map<String, Object> table = new LinkedHashMap<>();
    table.put("name", "probe");
    table.put("source", source);
    table.put("materialize", materialize);

    FileSchemaBuilder builder = FileSchemaBuilder.create()
        .schemaResource(RESOURCE)
        .storageProvider(new LocalFileStorageProvider())
        .operand("partitionedTables", Arrays.asList(table))
        .operand("materializeDirectory", tempDir.getAbsolutePath())
        .operand("operatingDirectory", tempDir.getAbsolutePath());
    builder.isEnabled("probe", context -> {
      seen.add(ModelOperand.getString("etl_phase_settings.probeSetting"));
      return false;
    });
    builder.runEtl();

    assertEquals(Arrays.<Object>asList("from-yaml"), seen);
  }
}
