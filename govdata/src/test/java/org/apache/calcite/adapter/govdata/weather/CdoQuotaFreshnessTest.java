/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.adapter.govdata.weather;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Every NOAA CDO request counts against a daily token quota shared by all workers, and the CDO
 * tables have no period dimension, so each must carry a pre-download freshness gate that skips the
 * whole table with one metadata request. A {@code hash} gate would not: it fetches first.
 */
@Tag("unit")
class CdoQuotaFreshnessTest {

  private static final String CDO_API = "https://www.ncdc.noaa.gov/cdo-web/api/v2/";

  @Test void cdoTablesAreGatedByTheDatasetMaxdate() throws Exception {
    List<String> gated = new ArrayList<String>();
    try (InputStream in =
        CdoQuotaFreshnessTest.class.getResourceAsStream("/weather/weather-schema.yaml")) {
      assertNotNull(in, "weather-schema.yaml on the classpath");
      JsonNode root = new ObjectMapper(new YAMLFactory()).readTree(in);
      for (JsonNode table : root.get("partitionedTables")) {
        if (!table.path("source").path("url").asText().startsWith(CDO_API)) {
          continue;
        }
        String name = table.get("name").asText();
        JsonNode freshness = table.path("freshness");
        assertEquals("version", freshness.path("type").asText(), name);
        assertEquals("maxdate", freshness.path("version_field").asText(), name);
        // A non-templated probe URL is what lets one request skip every state.
        String probeUrl = freshness.path("probe_url").asText();
        assertEquals(true, probeUrl.startsWith(CDO_API + "datasets/") && !probeUrl.contains("{"),
            name + " probe_url: " + probeUrl);
        gated.add(name);
      }
    }
    assertEquals(Arrays.asList("cdo_stations", "climate_normals_monthly"), gated);
  }
}
