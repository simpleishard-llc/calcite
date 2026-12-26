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
package org.apache.calcite.adapter.govdata.officials;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for {@link DcasCasualtiesProvider} parsing. */
@Tag("unit")
class DcasCasualtiesProviderTest {
  private static final String[] CONFLICT = {"oefu", "Operation Epic Fury"};

  private static JsonNode report(String rows) throws IOException {
    return new ObjectMapper().readTree(("{'tableData':[" + rows
        + "],'extractionDate':'December 16, 2026'}").replace('\'', '"'));
  }

  private static String category(String name, String army, String total) {
    return "{'casualty_CATEGORIES':'" + name + "','army':'" + army + "','navy':'0','marines':'0',"
        + "'airforce':'0','spaceforce':'0','total':'" + total + "'}";
  }

  private static String month(String label, int kia, int wia) {
    StringBuilder b = new StringBuilder("{'month_Year':'" + label + "'");
    for (String p : new String[] {"a", "n", "mc", "af", "sf"}) {
      boolean army = "a".equals(p);
      b.append(",'").append(p).append("_kia':'").append(army ? kia : 0).append('\'');
      b.append(",'").append(p).append("_acc':'0'");
      b.append(",'").append(p).append("_total':'").append(army ? kia : 0).append('\'');
      b.append(",'").append(p).append("_wia':'").append(army ? wia : 0).append('\'');
    }
    return b.append('}').toString();
  }

  @Test void categoryTotalRowIsCheckedAndNotEmitted() throws IOException {
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    DcasCasualtiesProvider.parseCategory(CONFLICT, "Hostile death", "TOTAL HOSTILE DEATHS",
        report(category("KILLED IN ACTION", "1,006", "1,006") + ","
            + category("TOTAL HOSTILE DEATHS", "1,006", "1,006")), out);
    assertEquals(5, out.size());
    assertEquals(Long.valueOf(1006), out.get(0).get("casualties"));
    assertEquals("2026-12-16", out.get(0).get("data_as_of"));
    assertEquals("OEFU", out.get(0).get("conflict_code"));
  }

  @Test void categoryThatDoesNotAddUpFails() {
    assertThrows(IOException.class, () ->
        DcasCasualtiesProvider.parseCategory(CONFLICT, "Hostile death", "TOTAL HOSTILE DEATHS",
            report(category("KILLED IN ACTION", "6", "6") + ","
                + category("TOTAL HOSTILE DEATHS", "7", "7")),
            new ArrayList<Map<String, Object>>()));
  }

  @Test void monthlySkipsTotalRows() throws IOException {
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    DcasCasualtiesProvider.parseMonthly(CONFLICT, report(month("MARCH 2026", 7, 345) + ","
        + month("2026 TOTAL", 7, 345) + "," + month("GRAND TOTAL", 7, 345)), out);
    assertEquals(5, out.size());
    assertEquals("2026-03", out.get(0).get("month"));
    assertEquals(Long.valueOf(345), out.get(0).get("wounded_in_action"));
  }

  private static String undated(int kia) {
    return month("x", kia, 0).replace("'month_Year':'x',", "");
  }

  @Test void undatedRowPairIsEmittedOnceWithNullMonth() throws IOException {
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    DcasCasualtiesProvider.parseMonthly(CONFLICT, report(month("MARCH 2026", 7, 0) + ","
        + undated(1) + "," + undated(1) + "," + month("GRAND TOTAL", 8, 0)), out);
    assertEquals(10, out.size());
    assertEquals(null, out.get(5).get("month"));
    assertEquals(Long.valueOf(1), out.get(5).get("hostile_deaths"));
  }

  @Test void singleUndatedRowFails() {
    assertThrows(IOException.class, () ->
        DcasCasualtiesProvider.parseMonthly(CONFLICT,
            report(undated(1) + "," + month("GRAND TOTAL", 1, 0)),
            new ArrayList<Map<String, Object>>()));
  }

  @Test void monthlyThatDoesNotAddUpFails() {
    assertThrows(IOException.class, () ->
        DcasCasualtiesProvider.parseMonthly(CONFLICT,
            report(month("MARCH 2026", 7, 345) + "," + month("GRAND TOTAL", 8, 345)),
            new ArrayList<Map<String, Object>>()));
  }
}
