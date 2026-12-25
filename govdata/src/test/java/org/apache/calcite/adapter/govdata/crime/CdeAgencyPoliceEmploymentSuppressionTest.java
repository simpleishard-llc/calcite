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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for the suppression list in {@link CdeAgencyPoliceEmploymentProvider}. */
@Tag("unit")
class CdeAgencyPoliceEmploymentSuppressionTest {

  private static Map<String, Object> row(String ori, int year) {
    Map<String, Object> r = new LinkedHashMap<String, Object>();
    r.put("ori", ori);
    r.put("year", year);
    r.put("male_officers", 2L);
    r.put("female_officers", 9000L);
    r.put("male_civilians", 2000L);
    r.put("female_civilians", 2000L);
    r.put("participated_population", 24336L);
    r.put("officers_per_1000", 534.27);
    return r;
  }

  private static Map<String, Object> source(String ori, Object year) {
    Map<String, Object> entry = new HashMap<String, Object>();
    entry.put("ori", ori);
    entry.put("year", year);
    List<Object> list = new ArrayList<Object>();
    list.add(entry);
    Map<String, Object> source = new HashMap<String, Object>();
    source.put("suppressedAgencyYears", list);
    return source;
  }

  @Test void listedRowHasCountsAndRateNulledButKeepsPopulation() {
    Set<String> s = CdeAgencyPoliceEmploymentProvider.suppressedAgencyYears(
        source("OR0240500", 2011));
    Map<String, Object> r = row("OR0240500", 2011);
    CdeAgencyPoliceEmploymentProvider.suppressIfListed(r, s);
    assertNull(r.get("male_officers"));
    assertNull(r.get("female_officers"));
    assertNull(r.get("male_civilians"));
    assertNull(r.get("female_civilians"));
    assertNull(r.get("officers_per_1000"));
    assertEquals(24336L, r.get("participated_population"));
  }

  @Test void sameOriOtherYearAndOtherOriAreUntouched() {
    Set<String> s = CdeAgencyPoliceEmploymentProvider.suppressedAgencyYears(
        source("OR0240500", 2011));
    Map<String, Object> otherYear = row("OR0240500", 2012);
    Map<String, Object> otherOri = row("OR0240501", 2011);
    CdeAgencyPoliceEmploymentProvider.suppressIfListed(otherYear, s);
    CdeAgencyPoliceEmploymentProvider.suppressIfListed(otherOri, s);
    assertEquals(9000L, otherYear.get("female_officers"));
    assertEquals(9000L, otherOri.get("female_officers"));
  }

  @Test void missingListIsAnError() {
    assertThrows(IllegalStateException.class,
        () -> CdeAgencyPoliceEmploymentProvider.suppressedAgencyYears(
            Collections.<String, Object>emptyMap()));
  }

  @Test void schemaYamlListsTheFiveConfirmedRows() throws Exception {
    java.io.InputStream in = getClass().getResourceAsStream("/crime/crime-schema.yaml");
    assertNotNull(in);
    String text = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
    for (String key : new String[] {"OR0240500, year: 2011", "OR0240800, year: 2011",
        "OR0240300, year: 2011", "GA0220300, year: 2016", "WI0420400, year: 2024"}) {
      assertTrue(text.contains("{ori: " + key + "}"), key);
    }
  }
}
