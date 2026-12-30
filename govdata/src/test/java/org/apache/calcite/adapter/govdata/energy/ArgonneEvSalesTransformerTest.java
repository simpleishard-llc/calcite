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
package org.apache.calcite.adapter.govdata.energy;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Parsing of Argonne's monthly EV sales PDF text and its page link. */
@Tag("unit")
class ArgonneEvSalesTransformerTest {

  private static final String PDF_TEXT =
      "LDV Total Sales of PEV and HEV by Month (updated through November 2026)\n"
      + "PEV\n"
      + "Month BEV PHEV HEV Total LDV Note:\n"
      + "Dec-10 19          326     28,592       1,144,840 PEV Plug-in Elec\n"
      + "Jan-11 103          321     19,540           819,938 BEV Battery Ele\n"
      + "Oct-26 90,260 15,852 224,972 1,330,796\n";

  @Test void rejectsNonContiguousMonths() {
    String text = PDF_TEXT.replace("Oct-26 90,260 15,852 224,972 1,330,796\n", "")
        + "Nov-26 74,422 16,243 192,757 1,198,349\n\n"
        + "PEV Sales by Size (updated through November 2026)\nCompact 20,958 1.9%\n";
    // Dec-10 .. Jan-11 then a gap to Nov-26 must be rejected as non-contiguous
    assertThrows(IllegalStateException.class, () -> ArgonneEvSalesTransformer.parse(text, "t"));
  }

  @Test void parsesContiguousRows() {
    String text = "LDV Total Sales of PEV and HEV by Month (updated through November 2026)\n"
        + "Month BEV PHEV HEV Total LDV Note:\n"
        + "Oct-26 90,260 15,852 224,972 1,330,796\n"
        + "Nov-26 74,422 16,243 192,757 1,198,349\n\n"
        + "PEV Sales by Size (updated through November 2026)\nCompact 20,958 1.9%\n";
    List<Map<String, Object>> rows = ArgonneEvSalesTransformer.parse(text, "t");
    assertEquals(2, rows.size());
    Map<String, Object> nov = rows.get(1);
    assertEquals(2026, nov.get("report_year"));
    assertEquals(11, nov.get("report_month"));
    assertEquals("2026-11", nov.get("period"));
    assertEquals(90665L, nov.get("pev_sales"));
    assertEquals(7.5658, nov.get("pev_share_pct"));
  }

  @Test void rejectsPowertrainsAboveTotal() {
    String text = "LDV Total Sales of PEV and HEV by Month\n"
        + "Nov-26 74,422 16,243 192,757 100,000\n";
    assertThrows(IllegalStateException.class, () -> ArgonneEvSalesTransformer.parse(text, "t"));
  }

  @Test void rejectsLayoutWithoutRows() {
    assertThrows(IllegalStateException.class,
        () -> ArgonneEvSalesTransformer.parse("LDV Total Sales of PEV and HEV by Month\n", "t"));
  }

  @Test void findsMonthlyPdfLink() {
    String html = "<a href=\"/sites/www/files/2026-12/Total%20Sales%20for%20Website_November%202026.pdf\">x</a>"
        + "<a href=\"/sites/www/files/css/a.css\">";
    assertEquals("https://www.anl.gov/sites/www/files/2026-12/Total%20Sales%20for%20Website_November%202026.pdf",
        ArgonneEvSalesTransformer.pdfLink(html));
    String wrapped = "<a class=\"reference-teaser__link\" href=\"\n            "
        + "/sites/www/files/2026-12/Total%20Sales%20for%20Website_November%202026.pdf\n      \">Download PDF</a>";
    assertEquals("https://www.anl.gov/sites/www/files/2026-12/Total%20Sales%20for%20Website_November%202026.pdf",
        ArgonneEvSalesTransformer.pdfLink(wrapped));
    assertThrows(IllegalStateException.class, () -> ArgonneEvSalesTransformer.pdfLink("<html></html>"));
  }
}
