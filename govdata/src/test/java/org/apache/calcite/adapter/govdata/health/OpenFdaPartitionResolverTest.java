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
package org.apache.calcite.adapter.govdata.health;

import org.apache.calcite.adapter.file.etl.DimensionConfig;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The resolver's file list depends on the coverage floor and DQ mode, not the run window. */
@Tag("unit")
class OpenFdaPartitionResolverTest {

  private static final String BASE = "https://h/drug/event/";
  private static final String UNDATED = BASE + "all_other/u.json.zip";

  private static JsonNode downloadJson() throws IOException {
    ObjectMapper mapper = new ObjectMapper();
    ObjectNode root = mapper.createObjectNode();
    ArrayNode partitions = root.putObject("results").putObject("drug").putObject("event")
        .putArray("partitions");
    partitions.addObject().put("file", UNDATED);
    for (int year = 2008; year <= 2026; year++) {
      for (int quarter = 1; quarter <= 2; quarter++) {
        partitions.addObject().put("file", file(year, quarter));
      }
    }
    return root;
  }

  private static String file(int year, int quarter) {
    return BASE + year + "q" + quarter + "/f.json.zip";
  }

  private static DimensionConfig config(String dqMode) {
    return config(dqMode, "false");
  }

  private static DimensionConfig config(String dqMode, String groupByQuarter) {
    Map<String, String> properties = new HashMap<String, String>();
    properties.put("minYear", "2010");
    properties.put("dqMode", dqMode);
    properties.put("dqSampleYears", "4");
    properties.put("groupByQuarter", groupByQuarter);
    return DimensionConfig.builder()
        .name("partition_file")
        .properties(properties)
        .build();
  }

  @Test void keepsEveryFileFromTheFloorOnNewestFirst() throws IOException {
    List<String> files = OpenFdaPartitionResolver.resolveFiles(downloadJson(),
        "results.drug.event", config("false"));

    assertEquals(35, files.size());
    assertEquals(UNDATED, files.get(0));
    assertEquals(file(2026, 2), files.get(1));
    assertEquals(file(2010, 1), files.get(34));
  }

  @Test void keepsEveryFileWithoutAFloor() throws IOException {
    assertEquals(39,
        OpenFdaPartitionResolver.partitionFiles(downloadJson(), "results.drug.event", null)
            .size());
  }

  @Test void groupsByQuarterDirectory() throws IOException {
    List<String> directories = OpenFdaPartitionResolver.resolveFiles(downloadJson(),
        "results.drug.event", config("false", "true"));

    assertEquals(35, directories.size());
    assertEquals(BASE + "all_other/", directories.get(0));
    assertEquals(BASE + "2010q1/", directories.get(34));
    assertEquals(Arrays.asList(file(2010, 1)),
        OpenFdaPartitionResolver.filesInDirectory(downloadJson(), "results.drug.event",
            BASE + "2010q1/"));
  }

  @Test void dqModeSamplesYearsAcrossTheCoveredSpan() throws IOException {
    assertEquals(
        Arrays.asList(file(2026, 1), file(2020, 1), file(2015, 1), file(2010, 1)),
        OpenFdaPartitionResolver.resolveFiles(downloadJson(), "results.drug.event",
            config("true")));
  }
}
