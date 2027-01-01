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

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests for reading the FBI's bulk Law Enforcement Employees file. */
@Tag("unit")
class CdeAgencyPoliceEmploymentFileTest {

  private static final String HEADER = "data_year,ori,pub_agency_name,pub_agency_unit,state_abbr,"
      + "county_name,agency_type_name,population,male_officer_ct,male_cilvilian_ct,"
      + "female_officer_ct,female_cilvilian_ct\n";

  private static CdeAgencyPoliceEmploymentProvider.StateCodes states() {
    Map<String, Object> source = new HashMap<String, Object>();
    source.put("stateAbbrs", Arrays.asList("AR", "NE"));
    source.put("excludedStateAbbrs", Arrays.asList("PR"));
    source.put("stateAbbrAliases", Collections.singletonMap("NB", "NE"));
    return new CdeAgencyPoliceEmploymentProvider.StateCodes(source);
  }

  private static List<Map<String, Object>> read(String body, int year) throws IOException {
    return CdeAgencyPoliceEmploymentProvider.readYear(
        new BufferedReader(new StringReader(HEADER + body)), year, states(),
        Collections.<String>emptySet(), Collections.singletonMap("AR0010000", "Other Town PD"));
  }

  private static JsonNode json(String text) throws IOException {
    return new ObjectMapper().readTree(text);
  }

  @Test void rosterNameWinsOverTheFileName() throws Exception {
    Map<String, Object> row = read("2009,AR0010000,Other,NULL,AR,ADAMS,County,2000,3,1,1,2\n", 2009)
        .get(0);
    assertEquals("Other Town PD", row.get("agency_name"));
  }

  @Test void offRosterAgencyTakesItsLatestName() throws Exception {
    Map<String, Object> row = read("2009,AR0020000,Old,NULL,AR,ADAMS,City,1,1,0,0,0\n"
        + "2012,AR0020000,New,NULL,AR,ADAMS,City,1,1,0,0,0\n"
        + "2010,AR0020000,Middle,NULL,AR,ADAMS,City,1,1,0,0,0\n", 2009).get(0);
    assertEquals("New", row.get("agency_name"));
  }

  @Test void stepsBackAYearWhenTheNewerFileIsNotPublished() throws Exception {
    String address = CdeAgencyPoliceEmploymentProvider.newestFile(2027,
        lastYear -> json(lastYear == 2025 ? "{\"k\":\"https://x/2025\"}" : "{}"));
    assertEquals("https://x/2025", address);
  }

  @Test void takesTheNewerFileOnceItIsPublished() throws Exception {
    String address = CdeAgencyPoliceEmploymentProvider.newestFile(2027,
        lastYear -> json("{\"k\":\"https://x/" + lastYear + "\"}"));
    assertEquals("https://x/2026", address);
  }

  @Test void noFileInEitherYearIsAnError() {
    assertThrows(IOException.class,
        () -> CdeAgencyPoliceEmploymentProvider.newestFile(2027, lastYear -> json("{}")));
  }

  @Test void rosterNamesDropTheZeroWidthSpace() throws Exception {
    Map<String, String> names = new HashMap<String, String>();
    CdeAgencyPoliceEmploymentProvider.addRoster(names,
        json("{\"ADAMS\":[{\"ori\":\"\\u200BAR0010000\",\"agency_name\":\"A PD\"}]}"), "AR");
    assertEquals("A PD", names.get("AR0010000"));
  }

  @Test void emptyRosterIsAnError() {
    assertThrows(IOException.class,
        () -> CdeAgencyPoliceEmploymentProvider.addRoster(
            new HashMap<String, String>(), json("{}"), "AR"));
  }

  @Test void keepsTheYearAndTheTableStates() throws Exception {
    List<Map<String, Object>> rows =
        read("2009,NB0010000,Adams,NULL,NB,ADAMS,County,2000,3,1,1,2\n"
            + "2009,PR0000000,San Juan,NULL,PR,NOT SPECIFIED,City,10,1,0,0,0\n"
            + "2008,AR0010000,Other,NULL,AR,ADAMS,County,2000,3,1,1,2\n", 2009);
    assertEquals(1, rows.size());
    assertEquals("NE", rows.get(0).get("state_abbr"));
    assertEquals(2.0, rows.get(0).get("officers_per_1000"));
  }

  @Test void joinsUnitToNameAndLeavesNoRateWithoutPopulation() throws Exception {
    Map<String, Object> row = read("2009,AR0600100,State Park:,\"Marks' Mills, North  \",AR,"
        + "\"PULASKI, SALINE\",Other,0,3,0,0,0\n", 2009).get(0);
    assertEquals("State Park: Marks' Mills, North", row.get("agency_name"));
    assertEquals("PULASKI, SALINE", row.get("county_name"));
    assertNull(row.get("officers_per_1000"));
  }

  @Test void unknownStateCodeIsAnError() {
    assertThrows(IllegalStateException.class,
        () -> read("2009,XX0000000,A,NULL,XX,A,City,1,1,0,0,0\n", 2009));
  }

  @Test void shortDownloadIsAnError() {
    InputStream in = CdeAgencyPoliceEmploymentProvider.completeStream(
        new ByteArrayInputStream(new byte[3]), 4);
    assertThrows(IOException.class, () -> {
      byte[] buffer = new byte[8];
      while (in.read(buffer, 0, buffer.length) >= 0) {
        continue;
      }
    });
  }
}
