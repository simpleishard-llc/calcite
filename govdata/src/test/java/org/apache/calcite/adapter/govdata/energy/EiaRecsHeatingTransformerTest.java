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
package org.apache.calcite.adapter.govdata.energy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EiaRecsHeatingTransformerTest {

  private static final String HEADER =
      "DOEID,REGIONC,DIVISION,STATE_FIPS,state_postal,state_name,TYPEHUQ,EQUIPM,FUELHEAT,"
      + "AIRCOND,ACEQUIPM_PUB,NWEIGHT\n";

  private static List<Map<String, Object>> run(String body) throws IOException {
    return EiaRecsHeatingTransformer.aggregate(new BufferedReader(new StringReader(HEADER + body)));
  }

  @Test @Tag("unit") void sumsWeightsPerCombination() throws Exception {
    List<Map<String, Object>> rows = run(
        "1,SOUTH,West South Central,48,TX,Texas,2,3,5,1,1,1000.5\n"
        + "2,SOUTH,West South Central,48,TX,Texas,2,3,5,1,1,500.25\n"
        + "3,SOUTH,West South Central,48,TX,Texas,2,4,5,0,-2,200\n");

    assertEquals(2, rows.size());
    Map<String, Object> furnace = rows.get(0);
    assertEquals(2020, furnace.get("survey_year"));
    assertEquals("TX", furnace.get("state_abbr"));
    assertEquals("Central furnace", furnace.get("main_heating_equipment"));
    assertEquals("Electricity", furnace.get("main_heating_fuel"));
    assertEquals("Central air conditioner (includes central heat pump)",
        furnace.get("air_conditioning_type"));
    assertEquals(1500.75, (Double) furnace.get("households"), 1e-9);
    assertEquals(2, furnace.get("sample_units"));
    Map<String, Object> heatPump = rows.get(1);
    assertEquals("Central heat pump", heatPump.get("main_heating_equipment"));
    assertEquals("No air conditioning", heatPump.get("air_conditioning_type"));
  }

  @Test @Tag("unit") void unknownCodeFailsTheLoad() {
    assertThrows(IOException.class,
        () -> run("1,SOUTH,West South Central,48,TX,Texas,2,42,5,1,1,10\n"));
  }
}
