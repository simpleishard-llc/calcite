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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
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

  private static List<Map<String, Object>> fetch(String table,
      CdcWonderIcd10DataProvider.Transport t) throws IOException {
    return CdcWonderIcd10DataProvider.fetchTable(table, "x",
        new CdcWonderIcd10DataProvider.Source(t, RawCache.passthrough()));
  }

  /** The ungrouped, unfiltered request that asks which years a database publishes. */
  private static boolean isYearsQuestion(String xml) {
    return "*None*".equals(value(xml, "B_2")) && !xml.contains("<value>O0");
  }

  /** An in-memory raw cache that commits an entry only when its supplier succeeds. */
  private static final class MapCache implements RawCache {
    final Map<String, byte[]> entries = new HashMap<>();

    @Override public InputStream openStream(String url) {
      throw new UnsupportedOperationException(url);
    }

    @Override public InputStream openStream(String key, ContentSupplier onMiss)
        throws IOException {
      byte[] bytes = entries.get(key);
      if (bytes == null) {
        try (InputStream in = onMiss.open()) {
          bytes = in.readAllBytes();
        }
        entries.put(key, bytes);
      }
      return new ByteArrayInputStream(bytes);
    }

    @Override public boolean isEnabled() {
      return true;
    }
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
    List<Map<String, Object>> rows = fetch(
        CdcWonderIcd10DataProvider.BY_CODE, t);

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
    assertThrows(IOException.class, () -> fetch(
        CdcWonderIcd10DataProvider.BY_CODE, t));
  }

  @Test void truncatedResultAndMissingTableAreRejected() {
    CdcWonderIcd10DataProvider.Transport truncated = (db, xml) -> page("")
        + "<message>The full results are too long to be displayed.</message>";
    CdcWonderIcd10DataProvider.Transport error = (db, xml) ->
        "<page><message>too many rows</message></page>";
    for (CdcWonderIcd10DataProvider.Transport t : List.of(truncated, error)) {
      assertThrows(IOException.class, () -> fetch(
          CdcWonderIcd10DataProvider.BY_113_CAUSE, t));
    }
  }

  @Test void causeListSplitsTitleCodesLevelAndRankFlag() throws IOException {
    CdcWonderIcd10DataProvider.Transport t = (db, xml) -> {
      if (isYearsQuestion(xml)) {
        return page(row("<c l=\"2018\"/>", "5,000", "1.0"));
      }
      assertEquals(db + ".V4", value(xml, "O_ucd"));
      return page(row("<c l=\"2014\"/><c l=\"#Tuberculosis (A16-A19)\" h=\"1\"/>", "493", "0.2")
          + row("<c l=\"Other (and unspecified) tuberculosis (A17-A19)\" h=\"2\"/>",
              "154", "0.0")
          + row("<c l=\"All other diseases (Residual) \" h=\"1\"/>", "200", "0.0"));
    };
    List<Map<String, Object>> rows = fetch(
        CdcWonderIcd10DataProvider.BY_113_CAUSE, t);
    assertEquals(6, rows.size());
    assertEquals("All other diseases (Residual)", rows.get(2).get("cause_113"));
    assertNull(rows.get(2).get("icd_codes"));
    assertEquals("Tuberculosis", rows.get(0).get("cause_113"));
    assertEquals("A16-A19", rows.get(0).get("icd_codes"));
    assertEquals(Boolean.TRUE, rows.get(0).get("is_rankable"));
    assertEquals(1, rows.get(0).get("hierarchy_level"));
    assertEquals("Other (and unspecified) tuberculosis", rows.get(1).get("cause_113"));
    assertEquals(Boolean.FALSE, rows.get(1).get("is_rankable"));
    assertEquals(2014, rows.get(1).get("year"));
  }

  @Test void causeAgeAsksOneYearPerRequestAndCarriesCauseAcrossAgeGroups() throws IOException {
    List<String> asked = new ArrayList<>();
    CdcWonderIcd10DataProvider.Transport t = (db, xml) -> {
      if (isYearsQuestion(xml)) {
        return page(row("<c l=\"2018\"/>", "5,000", "1.0"));
      }
      String year = value(xml, "F_" + db + ".V1");
      asked.add(db + ":" + year);
      assertEquals(db + ".V4", value(xml, "B_2"));
      assertEquals(db + ".V5", value(xml, "B_3"));
      assertEquals(db + ".V4", value(xml, "O_ucd"));
      assertEquals("true", value(xml, "O_show_suppressed"));
      return page(row("<c l=\"" + year
              + "\"/><c l=\"#Accidental drowning and submersion (W65-W74)\" h=\"2\"/>"
              + "<c l=\"&lt; 1 year\"/>", "Suppressed", "Suppressed")
          + row("<c l=\"1-4 years\"/>", "400", "2.5")
          + "<r><c l=\"Not Stated\"/><c v=\"12\"/><c v=\"Not Applicable\"/>"
          + "<c v=\"Not Applicable\"/></r>");
    };
    List<Map<String, Object>> rows = fetch(CdcWonderIcd10DataProvider.BY_113_CAUSE_AGE, t);

    assertEquals(20, asked.size());
    assertEquals("D76:1999", asked.get(0));
    assertEquals("D158:2018", asked.get(19));
    assertEquals(60, rows.size());
    Map<String, Object> unknownAge = rows.get(2);
    assertEquals("Not Stated", unknownAge.get("age_group"));
    assertEquals(12L, unknownAge.get("deaths"));
    assertNull(unknownAge.get("population"));
    assertNull(unknownAge.get("crude_rate"));
    Map<String, Object> first = rows.get(0);
    assertEquals("Accidental drowning and submersion", first.get("cause_113"));
    assertEquals("W65-W74", first.get("icd_codes"));
    assertEquals("< 1 year", first.get("age_group"));
    assertNull(first.get("deaths"));
    Map<String, Object> carried = rows.get(1);
    assertEquals("W65-W74", carried.get("icd_codes"));
    assertEquals(2, carried.get("hierarchy_level"));
    assertEquals("1-4 years", carried.get("age_group"));
    assertEquals(400L, carried.get("deaths"));
  }

  @Test void pregnancyCategoriesTakeEachYearFromOneDatabase() throws IOException {
    CdcWonderIcd10DataProvider.Transport t = (db, xml) -> {
      boolean multiple = "D77".equals(db) || "D157".equals(db);
      if (isYearsQuestion(xml)) {
        return page(row("<c l=\"2018\"/>", "5,000", "1.0"));
      }
      String filter = multiple ? "V_" + db + ".V13" : "F_" + db + ".V2";
      assertNotNull(value(xml, filter));
      assertEquals("*None*", value(xml, "B_2"));
      return page(row("<c l=\"2017\"/>", "11", "Unreliable")
          + row("<c l=\"2018\"/>", "25", "0.0"));
    };
    List<Map<String, Object>> rows = fetch(
        CdcWonderIcd10DataProvider.BY_PREGNANCY_CATEGORY, t);
    // Bridged databases contribute only 2017; single-race ones answer with both years here.
    assertEquals(2 * 8 * 3, rows.size());
    assertTrue(rows.stream().noneMatch(r -> (Integer) r.get("year") == 2018
        && ("D76".equals(r.get("wonder_database")) || "D77".equals(r.get("wonder_database")))));
  }

  @Test void pregnancyCategoriesRejectAllCauseTotals() {
    CdcWonderIcd10DataProvider.Transport t = (db, xml) ->
        page(row("<c l=\"2014\"/>", "2,600,000", "800.0"));
    assertThrows(IOException.class, () -> fetch(
        CdcWonderIcd10DataProvider.BY_PREGNANCY_CATEGORY, t));
  }

  @Test void cachedResponsesAreReusedUntilANewYearIsPublished() throws IOException {
    int[] latest = {2018};
    List<String> live = new ArrayList<>();
    CdcWonderIcd10DataProvider.Transport t = (db, xml) -> {
      live.add(db);
      if (isYearsQuestion(xml)) {
        StringBuilder years = new StringBuilder();
        for (int y = 2018; y <= latest[0]; y++) {
          years.append(row("<c l=\"" + y + "\"/>", "5,000", "1.0"));
        }
        return page(years.toString());
      }
      return page(row("<c l=\"2014\"/><c l=\"#Tuberculosis (A16-A19)\" h=\"1\"/>",
          "493", "0.2"));
    };
    MapCache cache = new MapCache();
    CdcWonderIcd10DataProvider.Source source =
        new CdcWonderIcd10DataProvider.Source(t, cache);
    String table = CdcWonderIcd10DataProvider.BY_113_CAUSE;

    CdcWonderIcd10DataProvider.fetchTable(table, "x", source);
    assertEquals(List.of("D76", "D158", "D158"), live);

    live.clear();
    CdcWonderIcd10DataProvider.fetchTable(table, "x", source);
    assertEquals(List.of("D158"), live, "only the published-years question is live");

    live.clear();
    latest[0] = 2019;
    CdcWonderIcd10DataProvider.fetchTable(table, "x", source);
    assertEquals(List.of("D158", "D158"), live);
  }

  @Test void errorPagesAreNotCached() {
    MapCache cache = new MapCache();
    CdcWonderIcd10DataProvider.Source source = new CdcWonderIcd10DataProvider.Source(
        (db, xml) -> "<page><message>too many rows</message></page>", cache);
    assertThrows(IOException.class, () -> source.fetch("D76", "closed", "<x/>"));
    assertTrue(cache.entries.isEmpty());
  }

  @Test void setParameterReplacesEveryOccurrence() throws IOException {
    String xml = CdcWonderIcd10DataProvider.template("D76");
    String out = CdcWonderIcd10DataProvider.setParameter(xml, "M_2", "a", "b");
    assertEquals(1, out.split("<name>M_2</name>", -1).length - 1);
    assertTrue(out.contains("<name>M_2</name><value>a</value><value>b</value></parameter>"));
    assertTrue(out.trim().endsWith("</request-parameters>"));
  }
}
