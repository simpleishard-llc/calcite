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
package org.apache.calcite.adapter.govdata.research;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("unit")
class NihAppropriationsByInstituteTransformerTest {

  private static final String PAGE =
      "NATIONAL INSTITUTES OF HEALTH\n"
      + "FISCAL\n"
      + "YEAR NCIi NHLBI NIAIDiii\n"
      + "2011 5,058,577 3,069,723 4,775,968 4/\n"
      + "2017 5,689,329 3,206,589 4,906,638 10/, 12/\n"
      + "<Footnotes are displayed on page 2.>\n"
      + "FISCAL NCCAM/\n"
      + "YEAR NIDA NCRR NCCIH1 NCATS2 B&F TOTAL\n"
      + "2011 1,050,542 1,257,754 127,713 .. 49,900 30,916,345 4/\n"
      + "2000 685,781 $68,390 .. .. 165,376 17,840,587  1/\n"
      + "YEAR Labor/HHSa) Construction Total\n"
      + "2011 5,050,728 7,849 5,058,577\n";

  @Test void parsesBothBlocksAndSkipsMarkers() {
    List<Map<String, Object>> rows = NihAppropriationsByInstituteTransformer.parseText(PAGE, "t");
    // 6 block-one values, 5 + 4 block-two values (".." skipped); supplementary table ignored.
    assertEquals(6 + 5 + 4, rows.size());
    assertEquals(2011, rows.get(0).get("fiscal_year"));
    assertEquals("NCI", rows.get(0).get("institute"));
    assertEquals(5058577L, rows.get(0).get("appropriation_thousands_usd"));
    assertEquals("NIAID", rows.get(2).get("institute"));
    assertEquals("NCCIH", rows.get(8).get("institute"));
    assertEquals("TOTAL", rows.get(10).get("institute"));
    assertEquals(68390L, rows.get(12).get("appropriation_thousands_usd"));
  }

  @Test void codeStripsFootnoteSuffixOnly() {
    assertEquals("NIDDK", NihAppropriationsByInstituteTransformer.code("NIDDKii"));
    assertEquals("NIA", NihAppropriationsByInstituteTransformer.code("NIA"));
    assertEquals("NIAMS", NihAppropriationsByInstituteTransformer.code("NIAMS"));
    assertEquals(null, NihAppropriationsByInstituteTransformer.code("Labor/HHSa)"));
  }

  @Test void columnCountMismatchFails() {
    String bad = "YEAR NCI NHLBI\n2011 1,000 2,000 3,000\n";
    assertThrows(IllegalStateException.class,
        () -> NihAppropriationsByInstituteTransformer.parseText(bad, "t"));
  }

  @Test void noRowsFails() {
    assertThrows(IllegalStateException.class,
        () -> NihAppropriationsByInstituteTransformer.parseText("nothing here\n", "t"));
  }
}
