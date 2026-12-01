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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link CdcWonderDrugOverdoseDataProvider} against canned WONDER responses. */
@Tag("unit")
class CdcWonderDrugOverdoseDataProviderTest {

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

  private static boolean drugFiltered(String db, String xml) {
    return values(xml, "V_" + db + ".V13").stream().anyMatch(v -> v.startsWith("T"));
  }

  /**
   * Answers with one row per requested year (D157 publishes 2018 only): {@code total} deaths
   * without a drug filter, {@code filtered} with one.
   */
  private static CdcWonderIcd10DataProvider.Transport wonder(String total, String filtered,
      List<String> requests) {
    return (db, xml) -> {
      requests.add(db + " " + xml);
      List<String> years = "D77".equals(db) ? values(xml, "F_D77.V1") : List.of("2018");
      StringBuilder rows = new StringBuilder();
      for (String year : years) {
        rows.append("<r><c l=\"").append(year).append("\"/><c v=\"")
            .append(drugFiltered(db, xml) ? filtered : total)
            .append("\"/><c v=\"279,040,168\"/><c v=\"0.3\" a=\"c\">")
            .append("<l v=\"(0.2 - 0.4)\"/></c><c v=\"0.4\"/></r>");
      }
      return "<?xml version=\"1.0\"?><page><response><data-table>" + rows
          + "</data-table></response></page>";
    };
  }

  private static List<Map<String, Object>> fetch(CdcWonderIcd10DataProvider.Transport t)
      throws IOException {
    return CdcWonderDrugOverdoseDataProvider.fetchRows(
        new CdcWonderIcd10DataProvider.Source(t, RawCache.passthrough()));
  }

  @Test void returnsOneRowPerYearAndDrugClass() throws IOException {
    List<String> requests = new ArrayList<>();
    List<Map<String, Object>> rows = fetch(wonder("16,849", "730", requests));

    // 19 D77 years and 1 D157 year for each class.
    assertEquals(20 * CdcWonderDrugOverdoseDataProvider.DRUG_CLASSES.size(), rows.size());
    Map<String, Object> synthetic = rows.stream()
        .filter(r -> r.get("year").equals(1999)
            && r.get("drug_class").equals("Synthetic opioids other than methadone"))
        .findFirst().orElseThrow(AssertionError::new);
    assertEquals(730L, synthetic.get("deaths"));
    assertEquals("T40.4", synthetic.get("icd_codes"));
    assertEquals(279040168L, synthetic.get("population"));
    assertEquals(0.3, synthetic.get("crude_rate"));
    assertEquals(0.4, synthetic.get("age_adjusted_rate"));
    assertEquals("D77", synthetic.get("wonder_database"));
    assertNull(rows.get(0).get("icd_codes"));
    assertEquals(16849L, rows.get(0).get("deaths"));

    for (String request : requests) {
      String db = request.substring(0, request.indexOf(' '));
      if (request.contains("<value>D157.M4</value>") || request.contains("<value>D77.M4</value>")) {
        assertTrue(values(request, "F_" + db + ".V2").contains("X42"),
            "every count is limited to drug overdose underlying causes");
      }
      if ("D77".equals(db)) {
        assertTrue(!values(request, "F_D77.V1").contains("2018"), "D77 must stop at 2017");
      }
    }
  }

  @Test void rejectsAnIgnoredDrugFilter() {
    IOException e = assertThrows(IOException.class,
        () -> fetch(wonder("16,849", "16,849", new ArrayList<>())));
    assertTrue(e.getMessage().contains("drug filter was not applied"), e.getMessage());
  }

  @Test void rejectsAnIgnoredUnderlyingCauseFilter() {
    IOException e = assertThrows(IOException.class,
        () -> fetch(wonder("2,391,399", "730", new ArrayList<>())));
    assertTrue(e.getMessage().contains("underlying-cause filter was not applied"),
        e.getMessage());
  }
}
