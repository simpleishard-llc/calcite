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
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests for {@link CwoFosterCareProvider} against a trimmed Maryland state page. */
@Tag("unit")
class CwoFosterCareProviderTest {

  private static final String URL = "https://cwoutcomes.acf.hhs.gov/cwodatasite/byState/maryland/";

  private static String page() throws IOException {
    try (InputStream in = CwoFosterCareProviderTest.class
        .getResourceAsStream("/health/cwo-foster-care-maryland.html")) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  @Test void parsesOneRowPerFiscalYear() throws IOException {
    List<Map<String, Object>> rows = CwoFosterCareProvider.parseStatePage(page(), URL);
    assertEquals(5, rows.size());
    Map<String, Object> last = rows.get(4);
    assertEquals(Integer.valueOf(2024), last.get("fiscal_year"));
    assertEquals("MD", last.get("state_abbr"));
    assertEquals("Maryland", last.get("state_name"));
    Long oct1 = (Long) last.get("in_care_oct_1");
    Long entered = (Long) last.get("entered_care");
    Long exited = (Long) last.get("exited_care");
    assertEquals(last.get("in_care_sep_30"), Long.valueOf(oct1 + entered - exited));
    assertNull(last.get("children_adopted"));
  }

  @Test void dataQualitySuppressedYearIsNull() throws IOException {
    Map<String, Object> first = CwoFosterCareProvider.parseStatePage(page(), URL).get(0);
    assertEquals(Integer.valueOf(2020), first.get("fiscal_year"));
    assertNull(first.get("in_care_sep_30"));
    assertNull(first.get("entered_care"));
    assertNull(first.get("exit_adoption_pct"));
  }

  @Test void missingTableThrows() throws IOException {
    String html = page().replace("Overview Foster Care Information", "Renamed");
    assertThrows(IOException.class, () -> CwoFosterCareProvider.parseStatePage(html, URL));
  }

  @Test void unknownTokenThrows() {
    assertThrows(IOException.class, () -> CwoFosterCareProvider.count("<.1", URL));
    assertThrows(IOException.class, () -> CwoFosterCareProvider.decimal("TBD", URL));
  }

  @Test void indexLinksStatePagesOnce() {
    String html = "<a href=\"/cwodatasite/byState/\">All</a>"
        + "<a href=\"/cwodatasite/byState/iowa/\">Iowa</a>"
        + "<a href=\"/cwodatasite/byState/iowa/\">Iowa</a>";
    Set<URI> pages = CwoFosterCareProvider.statePages(html,
        URI.create("https://cwoutcomes.acf.hhs.gov/cwodatasite/byState/"));
    assertEquals(1, pages.size());
    assertEquals("https://cwoutcomes.acf.hhs.gov/cwodatasite/byState/iowa/",
        pages.iterator().next().toString());
  }
}
