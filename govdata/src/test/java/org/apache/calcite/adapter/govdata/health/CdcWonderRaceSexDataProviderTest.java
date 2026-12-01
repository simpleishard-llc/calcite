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

import org.apache.calcite.adapter.file.etl.RawCache;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link CdcWonderRaceSexDataProvider} against canned WONDER responses. */
@Tag("unit")
class CdcWonderRaceSexDataProviderTest {

  private static String page(String rows) {
    return "<?xml version=\"1.0\"?><page><response><data-table>" + rows
        + "</data-table></response></page>";
  }

  private static String parameter(String xml, String name) {
    Matcher m = Pattern.compile("<name>" + Pattern.quote(name) + "</name><value>([^<]*)</value>")
        .matcher(xml);
    return m.find() ? m.group(1) : null;
  }

  private static List<String> values(String xml, String name) {
    Matcher p = Pattern.compile("<name>" + Pattern.quote(name) + "</name>(.*?)</parameter>")
        .matcher(xml);
    List<String> values = new ArrayList<>();
    if (p.find()) {
      Matcher v = Pattern.compile("<value>([^<]*)</value>").matcher(p.group(1));
      while (v.find()) {
        values.add(v.group(1));
      }
    }
    return values;
  }

  /**
   * Answers a request with one row per requested year, laid out by its grouping parameters.
   * D158 publishes 2018 only.
   */
  private static CdcWonderIcd10DataProvider.Transport wonder(String deaths, String population,
      String rate, List<String> requests) {
    return (db, xml) -> {
      requests.add(db + " " + xml);
      List<String> years = values(xml, "F_" + db + ".V1");
      if (years.isEmpty() || years.contains("*All*")) {
        years = List.of("2018");
      }
      StringBuilder rows = new StringBuilder();
      for (String year : years) {
        rows.append("<r><c l=\"").append(year).append("\"/>");
        for (int level = 2; level <= 5; level++) {
          String group = parameter(xml, "B_" + level);
          if (group == null || "*None*".equals(group)) {
            continue;
          }
          String variable = group.substring(group.indexOf('.') + 1);
          if ("V4".equals(variable)) {
            rows.append("<c l=\"#Assault (homicide) (*U01-*U02,X85-Y09,Y87.1)\" h=\"1\"/>");
          } else if ("V17".equals(variable)) {
            rows.append("<c l=\"Not Stated\"/>");
          } else if ("V7".equals(variable)) {
            rows.append("<c l=\"Male\"/>");
          } else {
            rows.append("<c l=\"White\"/>");
          }
        }
        boolean notStated = xml.contains(db + ".V17</value>");
        rows.append("<c v=\"").append(deaths).append("\"/><c v=\"")
            .append(notStated ? "Not Applicable" : population).append("\"/><c v=\"")
            .append(notStated ? "Not Applicable" : rate).append("\"/><c v=\"")
            .append(notStated ? "Not Applicable" : rate).append("\" a=\"c\">")
            .append("<l v=\"(1.0 - 2.0)\"/></c></r>");
      }
      return page(rows.toString());
    };
  }

  private static List<Map<String, Object>> fetch(CdcWonderIcd10DataProvider.Transport t)
      throws IOException {
    return CdcWonderRaceSexDataProvider.fetchRows(
        new CdcWonderIcd10DataProvider.Source(t, RawCache.passthrough()));
  }

  private static Map<String, Object> find(List<Map<String, Object>> rows, int year,
      String origin, String sex, String cause) {
    return rows.stream()
        .filter(r -> r.get("year").equals(year) && r.get("hispanic_origin").equals(origin)
            && r.get("sex").equals(sex) && r.get("cause_113").equals(cause))
        .findFirst().orElseThrow(() -> new AssertionError("no row " + year + " " + origin));
  }

  @Test void requestsEveryGroupingAndLabelsTheRows() throws IOException {
    List<String> requests = new ArrayList<>();
    List<Map<String, Object>> rows = fetch(wonder("1,449", "1000000", "12.5", requests));

    // 19 D76 years and 1 D158 year: all causes with and without sex, causes by year,
    // each with and without Hispanic origin.
    assertEquals(20 * 2 * 3, rows.size());
    Map<String, Object> total = find(rows, 1999, "All origins", "Both sexes", "All causes");
    assertEquals(0, total.get("hierarchy_level"));
    assertEquals("bridged", total.get("race_classification"));
    assertEquals(1449L, total.get("deaths"));
    assertEquals(12.5, total.get("age_adjusted_rate"));

    Map<String, Object> homicide =
        find(rows, 2018, "All origins", "Male", "Assault (homicide)");
    assertEquals("*U01-*U02,X85-Y09,Y87.1", homicide.get("icd_codes"));
    assertEquals("single", homicide.get("race_classification"));

    Map<String, Object> notStated = find(rows, 2017, "Not Stated", "Male", "All causes");
    assertNull(notStated.get("population"));
    assertNull(notStated.get("age_adjusted_rate"));

    for (String request : requests) {
      assertFalse(request.startsWith("D76") && values(request, "F_D76.V1").contains("2018"),
          "D76 must stop at 2017");
    }
  }

  @Test void keepsSuppressedAndUnreliableValuesAsNull() throws IOException {
    List<Map<String, Object>> rows =
        fetch(wonder("Suppressed", "1000000", "Unreliable", new ArrayList<>()));
    Map<String, Object> row = find(rows, 2000, "All origins", "Male", "All causes");
    assertNull(row.get("deaths"));
    assertEquals(true, row.get("is_suppressed"));
    assertNull(row.get("age_adjusted_rate"));
  }

  @Test void rejectsAnAnswerThatDropsRequestedYears() {
    CdcWonderIcd10DataProvider.Transport complete =
        wonder("20", "1000000", "12.5", new ArrayList<>());
    // Every D76 answer stops after its first year.
    CdcWonderIcd10DataProvider.Transport truncated = (db, xml) -> {
      String response = complete.post(db, xml);
      return "D76".equals(db)
          ? response.substring(0, response.indexOf("</r>") + 4) + "</data-table></response></page>"
          : response;
    };
    IOException e = assertThrows(IOException.class, () -> fetch(truncated));
    assertTrue(e.getMessage().contains("asked for years"), e.getMessage());
  }
}
