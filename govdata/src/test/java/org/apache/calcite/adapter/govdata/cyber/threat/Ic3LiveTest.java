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
package org.apache.calcite.adapter.govdata.cyber.threat;

import org.apache.calcite.adapter.file.etl.RequestContext;
import org.apache.calcite.adapter.file.etl.ResponseTransformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs every IC3 transformer against ic3.gov for every data year its table carries. */
@Tag("integration")
class Ic3LiveTest {

  private static final Logger LOGGER = LoggerFactory.getLogger(Ic3LiveTest.class);
  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final int LATEST_YEAR = 2025;

  private static void run(ResponseTransformer transformer, int firstYear, int minRows)
      throws IOException {
    for (int year = firstYear; year <= LATEST_YEAR; year++) {
      RequestContext context = RequestContext.builder()
          .url("https://www.ic3.gov/")
          .dimensionValues(Collections.singletonMap("effective_year", String.valueOf(year)))
          .build();
      JsonNode rows = MAPPER.readTree(transformer.transform("", context));
      int ransomware = 0;
      for (JsonNode row : rows) {
        if ("Ransomware".equals(row.path("crime_type").asText())
            || "ransomware".equals(row.path("threat_type").asText())) {
          ransomware++;
          LOGGER.info("{} {} {}", transformer.getClass().getSimpleName(), year,
              ransomware <= 3 || !row.has("state_abbr") ? row : "");
        }
      }
      LOGGER.info("{} {}: {} rows, {} ransomware", transformer.getClass().getSimpleName(), year,
          rows.size(), ransomware);
      assertTrue(rows.size() >= minRows, year + ": " + rows.size() + " rows");
      assertTrue(ransomware > 0, year + ": no ransomware row");
    }
  }

  @Test void crimeTypes() throws IOException {
    run(new Ic3CrimeTypeTransformer(), 2018, 20);
  }

  @Test void criticalInfrastructure() throws IOException {
    run(new Ic3CriticalInfrastructureTransformer(), 2021, 14);
  }

  @Test void states() throws IOException {
    run(new Ic3StateCrimeTypeTransformer(), 2016, 1000);
  }
}
