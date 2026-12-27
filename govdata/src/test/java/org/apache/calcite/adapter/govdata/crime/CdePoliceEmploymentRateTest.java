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
package org.apache.calcite.adapter.govdata.crime;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests that officers_per_1000 counts sworn officers only. */
@Tag("unit")
class CdePoliceEmploymentRateTest {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Test void ohio2006ExcludesCivilians() {
    ObjectNode row = MAPPER.createObjectNode();
    row.put("male_officers", 19063L - 1000L);
    row.put("female_officers", 1000L);
    row.put("male_civilians", 3290L);
    row.put("female_civilians", 5028L);
    row.put("participated_population", 10476045L);
    CdePoliceEmploymentTransformer.putSwornPer1000(row);
    assertEquals(19063 * 1000.0 / 10476045, row.get("officers_per_1000").asDouble(), 1e-9);
  }

  @Test void missingPopulationIsNull() {
    ObjectNode row = MAPPER.createObjectNode();
    row.put("male_officers", 10L);
    row.putNull("participated_population");
    CdePoliceEmploymentTransformer.putSwornPer1000(row);
    assertTrue(row.get("officers_per_1000").isNull());
  }
}
