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
package org.apache.calcite.adapter.govdata.econ;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Edition labelling and page-break handling of {@link UsitcAdditionalDutyListsTransformer}, over
 * excerpts of the Chapter 99 PDF text.
 */
@Tag("unit")
public class UsitcAdditionalDutyListsTransformerTest {

  /** Four lists, each with a page break between its two code lines. */
  private static String chapter99(String edition) {
    String header = "Harmonized Tariff Schedule of the United States " + edition;
    StringBuilder text = new StringBuilder(header).append('\n');
    String[][] lists = {
        {"(b) Heading 9903.88.01 applies to all products of China", "9903.88.01", "25", "01"},
        {"(d) Heading 9903.88.02 applies to all products of China", "9903.88.02", "25", "02"},
        {"(f) Heading 9903.88.03 applies to all products of China", "9903.88.03", "25", "03"},
        {"(s) Heading 9903.88.15 applies to:", "9903.88.15", "7.5", "15"}};
    for (String[] list : lists) {
      text.append("additional ").append(list[2])
          .append(" percent ad valorem rate of duty imposed by heading ").append(list[1])
          .append('\n')
          .append(list[0]).append('\n')
          .append("8401.10.").append(list[3]).append('\n')
          .append(header).append('\n')
          .append("Annotated for Statistical Reporting Purposes\n")
          .append("XXII\n")
          .append("99 - III - 12\n")
          .append("U.S. Notes (con.)\n")
          .append("8402.20.").append(list[3]).append('\n')
          .append("End of list.\n");
    }
    return text.toString();
  }

  @Test void basicEditionCarriesNoRevisionNumber() throws IOException {
    List<Map<String, Object>> rows =
        UsitcAdditionalDutyListsTransformer.parse(chapter99("(2027)"));
    assertEquals(8, rows.size());
    assertEquals("Basic Edition (2027)", rows.get(0).get("hts_revision"));
    assertEquals(2027, rows.get(0).get("year"));
    assertEquals("84022001", rows.get(1).get("hts8"));
  }

  @Test void revisionNumberIsKeptInTheLabel() throws IOException {
    List<Map<String, Object>> rows =
        UsitcAdditionalDutyListsTransformer.parse(chapter99("Revision 24 (2026)"));
    assertEquals(8, rows.size());
    assertEquals("Revision 24 (2026)", rows.get(0).get("hts_revision"));
    assertEquals(2026, rows.get(0).get("year"));
  }

  @Test void missingEditionHeaderFails() {
    assertThrows(IOException.class,
        () -> UsitcAdditionalDutyListsTransformer.parse("U.S. Notes\n"));
  }
}
