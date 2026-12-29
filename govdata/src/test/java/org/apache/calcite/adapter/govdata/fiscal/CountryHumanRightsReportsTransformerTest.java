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
package org.apache.calcite.adapter.govdata.fiscal;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class CountryHumanRightsReportsTransformerTest {

  private static String excerpt() throws IOException {
    InputStream in = CountryHumanRightsReportsTransformerTest.class.getResourceAsStream(
        "/fiscal/state-human-rights-cuba-2023-excerpt.html");
    byte[] buf = new byte[1 << 20];
    int n = 0;
    int r;
    while ((r = in.read(buf, n, buf.length - n)) > 0) {
      n += r;
    }
    return new String(buf, 0, n, StandardCharsets.UTF_8);
  }

  @Test void parsesSectionsOfCubaPage() throws IOException {
    List<Map<String, Object>> rows =
        CountryHumanRightsReportsTransformer.parseCountry(excerpt(), 2023, "cuba");
    assertEquals("Cuba", rows.get(0).get("country"));
    assertEquals("EXECUTIVE SUMMARY", rows.get(0).get("subsection"));
    boolean killings = false;
    boolean corruption = false;
    for (Map<String, Object> r : rows) {
      assertEquals(2023, r.get("year"));
      String sub = (String) r.get("subsection");
      if (sub.startsWith("a. Arbitrary Deprivation of Life")) {
        killings = ((String) r.get("text")).contains("Sergio Pozo");
        assertEquals("Respect for the Integrity of the Person", r.get("section"));
      }
      if ("Corruption in Government".equals(sub)) {
        corruption = ((String) r.get("text")).contains("black market");
      }
      assertTrue(!((String) r.get("text")).contains("On This Page"));
    }
    assertTrue(killings, "killings subsection text");
    assertTrue(corruption, "section without subsections keeps its body");
  }

  @Test void countryNameDropsReportTitlePrefix() {
    String html = "<article class=\"state_report\"><h1>2024 Country Reports on Human Rights "
        + "Practices: Afghanistan</h1><h2 class=\"report__section-title\">EXECUTIVE SUMMARY</h2>"
        + "<p>Text.</p></article>";
    assertEquals("Afghanistan",
        CountryHumanRightsReportsTransformer.parseCountry(html, 2024, "afghanistan")
            .get(0).get("country"));
  }

  @Test void pageWithoutArticleFails() {
    assertThrows(IllegalStateException.class,
        () -> CountryHumanRightsReportsTransformer.parseCountry("<html></html>", 2023, "x"));
  }

  @Test void slugsOfOneYearOnly() {
    String base = "https://www.state.gov/reports/";
    String idx = "<a href=\"" + base + "2023-country-reports-on-human-rights-practices/cote-divoire/"
        + "\"></a><option value=\"" + base + "2023-country-reports-on-human-rights-practices/cuba/"
        + "\"><option value=\"" + base + "2022-country-reports-on-human-rights-practices/chad/"
        + "\"><option value=\"" + base + "2023-country-reports-on-human-rights-practices/"
        + "cote-divoire__trashed/\"><option value=\"" + base
        + "2023-country-reports-on-human-rights-practices/cuba/\">";
    assertEquals(Arrays.asList("cuba", "cote-divoire__trashed"),
        CountryHumanRightsReportsTransformer.countrySlugs(idx, 2023));
    assertThrows(IllegalStateException.class,
        () -> CountryHumanRightsReportsTransformer.countrySlugs("<html></html>", 2023));
  }
}
