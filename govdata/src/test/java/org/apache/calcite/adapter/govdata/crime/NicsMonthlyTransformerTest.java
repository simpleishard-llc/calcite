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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link NicsMonthlyTransformer}, on the text the FBI "NICS Firearm Background
 * Checks: Month/Year" PDF extracts to.
 */
@Tag("unit")
class NicsMonthlyTransformerTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String TEXT = "NICS Firearm Background Checks:\n"
      + "Year January February March April May June July August September October November"
      + " December Grand Total\n"
      + "2020 2,702,702 2,802,467 3,740,688 2,911,128 3,091,455 3,931,607 3,639,224 3,115,063"
      + " 2,892,115 3,305,465 3,626,335 3,937,066 39,695,315\n"
      + "2026 2,387,031 2,151,807 2,450,414 2,131,861 1,942,981 2,060,462 2,194,363 2,111,146"
      + " 2,000,629 2,221,553 2,636,639 24,288,886\n"
      + "Program-to-Date (1998 to present) Total: 551,536,182\n"
      + "1998 0 0 0 0 0 0 0 0 0 0 21,196 871,644 892,840\n"
      + "2019 2,165,094 2,053,886 2,644,851 2,334,249 2,349,309 2,312,309 2,030,661 2,366,824"
      + " 2,207,312 2,393,609 2,574,752 2,936,894 28,369,750\n";

  @Test void parsesMonthsAndSkipsMonthsBeforeTheProgram() throws Exception {
    JsonNode rows = MAPPER.readTree(NicsMonthlyTransformer.parse(TEXT));
    // 2020: 12, 2026: 11 (partial year), 1998: 2 (November, December), 2019: 12
    assertEquals(37, rows.size());
    assertEquals(21196L, find(rows, 1998, 11).get("checks").asLong());
    assertEquals(2936894L, find(rows, 2019, 12).get("checks").asLong());
    assertEquals(2636639L, find(rows, 2026, 11).get("checks").asLong());
  }

  @Test void rejectsRowWhoseMonthsDoNotAddUp() {
    String bad = TEXT.replace("2,702,702", "2,702,703");
    assertThrows(IllegalStateException.class, () -> NicsMonthlyTransformer.parse(bad));
  }

  private static JsonNode find(JsonNode rows, int year, int month) {
    for (JsonNode row : rows) {
      if (row.get("year").asInt() == year && row.get("month").asInt() == month) {
        return row;
      }
    }
    throw new AssertionError("no row for " + year + "-" + month);
  }
}
