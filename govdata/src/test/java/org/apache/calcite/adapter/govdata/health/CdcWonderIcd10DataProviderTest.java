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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link CdcWonderIcd10DataProvider} against canned WONDER responses. */
@Tag("unit")
class CdcWonderIcd10DataProviderTest {

  private static String page(String rows) {
    return "<?xml version=\"1.0\"?><page><response><data-table>" + rows
        + "</data-table></response></page>";
  }

  private static String value(String xml, String name) {
    Matcher m = Pattern.compile("<name>" + Pattern.quote(name) + "</name><value>([^<]*)</value>")
        .matcher(xml);
    return m.find() ? m.group(1) : null;
  }

  private static String row(String labels, String deaths, String rate) {
    return "<r>" + labels + "<c v=\"" + deaths + "\"/><c v=\"1,000,000\"/><c v=\"" + rate
        + "\"/></r>";
  }

  @Test void byCodeAsksOneYearPerRequestAndKeepsSuppressedRows() throws IOException {
    List<String> asked = new ArrayList<>();
    CdcWonderIcd10DataProvider.Transport t = (db, xml) -> {
      String year = value(xml, "F_" + db + ".V1");
      if ("*None*".equals(value(xml, "B_2"))) {
        return page(row("<c l=\"2018\"/>", "5,000", "1.0")
            + row("<c l=\"2024 \"/>", "5,000", "1.0"));
      }
      asked.add(db + ":" + year);
      assertEquals("true", value(xml, "O_show_suppressed"));
      return page(
          row("<c l=\"" + year + "\"/><c l=\"Tubal pregnancy\" cd=\"O00.1\"/>",
              "Suppressed", "Suppressed")
          + row("<c l=\"Stroke\" cd=\"I64\"/>", "1,234", "12.3"));
    };
    List<Map<String, Object>> rows = CdcWonderIcd10DataProvider.fetchTable(
        CdcWonderIcd10DataProvider.BY_CODE, "x", t);

    assertEquals(21, asked.size());
    assertEquals("D76:1999", asked.get(0));
    assertEquals("D76:2017", asked.get(18));
    assertEquals("D158:2024", asked.get(20));
    assertEquals(42, rows.size());
    Map<String, Object> suppressed = rows.get(0);
    assertEquals(1999, suppressed.get("year"));
    assertEquals("O00.1", suppressed.get("icd_code"));
    assertEquals("O00", suppressed.get("icd_category"));
    assertNull(suppressed.get("deaths"));
    assertEquals(Boolean.TRUE, suppressed.get("is_suppressed"));
    assertEquals(1_000_000L, suppressed.get("population"));
    Map<String, Object> carried = rows.get(1);
    assertEquals(1999, carried.get("year"));
    assertEquals("I64", carried.get("icd_category"));
    assertEquals(1234L, carried.get("deaths"));
    assertEquals(12.3, carried.get("crude_rate"));
    assertEquals("x", carried.get("type"));
  }

  @Test void byCodeRejectsAnIgnoredYearFilter() {
    CdcWonderIcd10DataProvider.Transport t = (db, xml) ->
        page(row("<c l=\"2020\"/><c l=\"Stroke\" cd=\"I64\"/>", "12", "Unreliable"));
    assertThrows(IOException.class, () -> CdcWonderIcd10DataProvider.fetchTable(
        CdcWonderIcd10DataProvider.BY_CODE, "x", t));
  }

  @Test void truncatedResultAndMissingTableAreRejected() {
    CdcWonderIcd10DataProvider.Transport truncated = (db, xml) -> page("")
        + "<message>The full results are too long to be displayed.</message>";
    CdcWonderIcd10DataProvider.Transport error = (db, xml) ->
        "<page><message>too many rows</message></page>";
    for (CdcWonderIcd10DataProvider.Transport t : List.of(truncated, error)) {
      assertThrows(IOException.class, () -> CdcWonderIcd10DataProvider.fetchTable(
          CdcWonderIcd10DataProvider.BY_113_CAUSE, "x", t));
    }
  }

  @Test void causeListSplitsTitleCodesLevelAndRankFlag() throws IOException {
    CdcWonderIcd10DataProvider.Transport t = (db, xml) -> {
      assertEquals(db + ".V4", value(xml, "O_ucd"));
      return page(row("<c l=\"2014\"/><c l=\"#Tuberculosis (A16-A19)\" h=\"1\"/>", "493", "0.2")
          + row("<c l=\"Other (and unspecified) tuberculosis (A17-A19)\" h=\"2\"/>",
              "154", "0.0"));
    };
    List<Map<String, Object>> rows = CdcWonderIcd10DataProvider.fetchTable(
        CdcWonderIcd10DataProvider.BY_113_CAUSE, "x", t);
    assertEquals(4, rows.size());
    assertEquals("Tuberculosis", rows.get(0).get("cause_113"));
    assertEquals("A16-A19", rows.get(0).get("icd_codes"));
    assertEquals(Boolean.TRUE, rows.get(0).get("is_rankable"));
    assertEquals(1, rows.get(0).get("hierarchy_level"));
    assertEquals("Other (and unspecified) tuberculosis", rows.get(1).get("cause_113"));
    assertEquals(Boolean.FALSE, rows.get(1).get("is_rankable"));
    assertEquals(2014, rows.get(1).get("year"));
  }

  @Test void pregnancyCategoriesTakeEachYearFromOneDatabase() throws IOException {
    CdcWonderIcd10DataProvider.Transport t = (db, xml) -> {
      boolean multiple = "D77".equals(db) || "D157".equals(db);
      String filter = multiple ? "V_" + db + ".V13" : "F_" + db + ".V2";
      assertNotNull(value(xml, filter));
      assertEquals("*None*", value(xml, "B_2"));
      return page(row("<c l=\"2017\"/>", "11", "Unreliable")
          + row("<c l=\"2018\"/>", "25", "0.0"));
    };
    List<Map<String, Object>> rows = CdcWonderIcd10DataProvider.fetchTable(
        CdcWonderIcd10DataProvider.BY_PREGNANCY_CATEGORY, "x", t);
    // Bridged databases contribute only 2017; single-race ones answer with both years here.
    assertEquals(2 * 9 * 3, rows.size());
    assertTrue(rows.stream().noneMatch(r -> (Integer) r.get("year") == 2018
        && ("D76".equals(r.get("wonder_database")) || "D77".equals(r.get("wonder_database")))));
  }

  @Test void pregnancyCategoriesRejectAllCauseTotals() {
    CdcWonderIcd10DataProvider.Transport t = (db, xml) ->
        page(row("<c l=\"2014\"/>", "2,600,000", "800.0"));
    assertThrows(IOException.class, () -> CdcWonderIcd10DataProvider.fetchTable(
        CdcWonderIcd10DataProvider.BY_PREGNANCY_CATEGORY, "x", t));
  }

  @Test void setParameterReplacesEveryOccurrence() throws IOException {
    String xml = CdcWonderIcd10DataProvider.template("D76");
    String out = CdcWonderIcd10DataProvider.setParameter(xml, "M_2", "a", "b");
    assertEquals(1, out.split("<name>M_2</name>", -1).length - 1);
    assertTrue(out.contains("<name>M_2</name><value>a</value><value>b</value></parameter>"));
    assertTrue(out.trim().endsWith("</request-parameters>"));
  }
}
