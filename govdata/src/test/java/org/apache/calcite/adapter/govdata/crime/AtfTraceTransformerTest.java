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
package org.apache.calcite.adapter.govdata.crime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Parsing of the ATF trace pages (trimmed copies of the atf.gov markup). */
@Tag("unit")
class AtfTraceTransformerTest {

  private static String statePage(String title, String sourcesTable) {
    String t = "<table><tbody><tr><th>X</th><td><p>1,000</p></td></tr></tbody></table>";
    return "<html><head><title>" + title + " | ATF</title></head><body>"
        + "<h4>Total Number of Firearms Recovered and Traced in Alabama in Calendar Year 2025</h4>"
        + "<p>12,516</p>"
        + "<p><a class=\"ck-anchor\" id=\"types\"></a></p><h4>t</h4>" + t
        + "<p><a class=\"ck-anchor\" id=\"calibers\"></a></p><h4>t</h4>" + t
        + "<p><a class=\"ck-anchor\" id=\"categories\"></a></p><h4>t</h4>" + t
        + "<p><a class=\"ck-anchor\" id=\"sources\"></a></p><h4>t</h4>" + sourcesTable
        + "<p><a class=\"ck-anchor\" id=\"time-to-crime\"></a></p><h4>t</h4>" + t
        + "<p><a class=\"ck-anchor\" id=\"age\"></a></p><h4>t</h4>" + t
        + "<p><a class=\"ck-anchor\" id=\"cities\"></a></p><h4>t</h4>"
        + "<table><tbody><tr><th>Mobile</th><td>1,412</td></tr></tbody></table>"
        + "</body></html>";
  }

  @Test void parsesStatePage() {
    String src = "<table><tbody><tr><th>Georgia</th><td><p>446</p></td></tr>"
        + "<tr><th>Texas</th><td><p>111</p></td></tr></tbody></table>";
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    AtfTraceStateTransformer.parsePage(statePage("Firearms Trace Data: Alabama - 2025", src),
        "Alabama", 2025, "u", out);
    assertEquals(9, out.size());
    assertEquals(Long.valueOf(12516L), out.get(0).get("traces"));
    assertEquals("source_state", out.get(4).get("section"));
    assertEquals("Georgia", out.get(4).get("category"));
    assertEquals(Long.valueOf(446L), out.get(4).get("traces"));
  }

  @Test void rejectsWrongYearAndBadCount() {
    String src = "<table><tbody><tr><th>Georgia</th><td>n/a</td></tr></tbody></table>";
    assertThrows(IllegalStateException.class, () ->
        AtfTraceStateTransformer.parsePage(statePage("Firearms Trace Data: Alabama - 2024", src),
            "Alabama", 2025, "u", new ArrayList<Map<String, Object>>()));
    assertThrows(IllegalStateException.class, () ->
        AtfTraceStateTransformer.parsePage(statePage("Firearms Trace Data: Alabama - 2025", src),
            "Alabama", 2025, "u", new ArrayList<Map<String, Object>>()));
  }

  private static String row(String... cells) {
    StringBuilder b = new StringBuilder("<tr>");
    for (String c : cells) {
      b.append("<td>").append(c).append("</td>");
    }
    return b.append("</tr>").toString();
  }

  private static String intl(String pctHeader, String group) {
    return "<table><tbody>" + row("Calendar Year", "CY 2024", "CY 2025")
        + row("# of Traces", pctHeader, "# of Traces", pctHeader)
        + row("Category – " + group)
        + row("Manufactured in the United States", "13,349", "49.9", "16,406", "51.0")
        + row("Subtotal", "18,718", "70.0", "22,817", "71.0")
        + row("Total", "26,759", "", "32,144", "") + "</tbody></table>";
  }

  @Test void parsesInternationalPage() {
    String html = "<html><body>" + intl("% of all Traces", "U.S. Sourced Firearms")
        + intl("% of U.S. Sourced Traces", "U.S. Sourced Firearms")
        + intl("% of all Traces", "Types of Firearms") + "</body></html>";
    List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
    AtfTraceInternationalTransformer.parse(html, "Mexico", 2025, "u", out,
        new HashSet<String>());
    assertEquals(9, out.size());
    assertEquals("source_country", out.get(0).get("section"));
    assertEquals("purchaser_status", out.get(3).get("section"));
    assertEquals("firearm_type", out.get(6).get("section"));
    assertEquals(Long.valueOf(16406L), out.get(0).get("traces"));
    assertEquals(Double.valueOf(51.0), out.get(0).get("pct_of_traces"));
    assertEquals(Long.valueOf(32144L), out.get(2).get("traces"));
  }
}
