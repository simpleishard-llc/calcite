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

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The resolver hands a full-snapshot table every published partition file. */
@Tag("unit")
class OpenFdaPartitionResolverTest {

  @Test void returnsEveryPublishedPartitionNewestFirst() throws IOException {
    String json = "{\"results\":{\"drug\":{\"event\":{\"partitions\":["
        + "{\"file\":\"https://h/drug/event/2004q1/a.json.zip\"},"
        + "{\"file\":\"https://h/drug/event/all_other/c.json.zip\"},"
        + "{\"file\":\"https://h/drug/event/2026q3/b.json.zip\"}]}}}}";

    assertEquals(
        Arrays.asList(
            "https://h/drug/event/all_other/c.json.zip",
            "https://h/drug/event/2026q3/b.json.zip",
            "https://h/drug/event/2004q1/a.json.zip"),
        OpenFdaPartitionResolver.partitionFiles(new ObjectMapper().readTree(json),
            "results.drug.event"));
  }
}
