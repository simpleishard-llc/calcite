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
package org.apache.calcite.adapter.govdata.law;

import org.apache.calcite.adapter.govdata.law.ClemencyGrantsPage.Grant;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Layouts of the Office of the Pardon Attorney's clemency pages. */
@Tag("unit")
class ClemencyGrantsPageTest {

  private static final String BASE = "https://www.justice.gov/pardon/x";

  private static String page(String body) {
    return "<html><body><div class=\"field_body\">" + body + "</div></body></html>";
  }

  @Test void columnsAreFoundByHeaderAndWarrantFallsBackToTheDayWarrant() {
    List<Grant> g = ClemencyGrantsPage.parse(page(
        "<h2>April&nbsp;26, 2022</h2>"
        + "<p><a href=\"/media/1/dl?inline\">Download PDF Clemency Warrant</a></p>"
        + "<table><thead><tr><th>NAME</th><th>DISTRICT</th><th>SENTENCED</th><th>OFFENSE</th>"
        + "<th>PUBLIC DISCLOSURE</th></tr></thead><tbody><tr><td><strong>Jane Roe</strong></td>"
        + "<td>D. Md.</td><td>10 years</td><td>Fraud</td><td>See above download</td></tr>"
        + "</tbody></table>"), "commutation", BASE);
    assertEquals(1, g.size());
    assertEquals("2022-04-26", g.get(0).grantDate);
    assertEquals("commutation", g.get(0).clemencyType);
    assertEquals("Jane Roe", g.get(0).recipientName);
    assertEquals("https://www.justice.gov/media/1/dl?inline", g.get(0).warrantUrl);
  }

  @Test void mixedPageTypeComesFromASingleTypeHeadingElseNull() {
    String head = "<thead><tr><th>NAME and WARRANT</th><th>DISTRICT</th><th>SENTENCED</th>"
        + "<th>OFFENSE</th></tr></thead>";
    String row = "<tr><td><a href=\"/pardon/media/2/dl?inline\">A B</a></td><td>D</td><td>S</td>"
        + "<td>O</td></tr>";
    List<Grant> g = ClemencyGrantsPage.parse(page(
        "<h3>March 4, 2025 - 1 Commutation</h3><table>" + head + "<tbody>" + row + "</tbody></table>"
        + "<h3>May 28, 2025 &ndash; 16 Pardons and 6 Commutations</h3><table>" + head + "<tbody>"
        + row + "</tbody></table>"
        + "<h3>October 1, 2025 - 1 Commutation (Amended)</h3><table>" + head + "<tbody>" + row
        + "</tbody></table>"), null, BASE);
    assertEquals("commutation", g.get(0).clemencyType);
    assertNull(g.get(1).clemencyType);
    assertEquals("2025-05-28", g.get(1).grantDate);
    assertEquals("https://www.justice.gov/pardon/media/2/dl?inline", g.get(0).warrantUrl);
    assertTrue(g.get(2).amended);
  }

  @Test void groupGrantYieldsOneRowWithTheRecipientCount() {
    List<Grant> g = ClemencyGrantsPage.parse(page(
        "<h2>December 12, 2024</h2><table><thead><tr><th>DESCRIPTION</th>"
        + "<th>PUBLIC DISCLOSURE</th></tr></thead><tbody><tr><td>Commutation granted to 1,499 "
        + "individuals</td><td><p><a href=\"/pardon/media/3/dl\">Download PDF Clemency "
        + "Warrant</a></p></td></tr></tbody></table>"), "commutation", BASE);
    assertEquals(1, g.size());
    assertNull(g.get(0).recipientName);
    assertEquals(Integer.valueOf(1499), g.get(0).recipientCount);
    assertEquals("commutation", g.get(0).clemencyType);
  }

  @Test void unknownColumnFailsLoudly() {
    assertThrows(IllegalArgumentException.class, () -> ClemencyGrantsPage.parse(page(
        "<h2>April 26, 2022</h2><table><thead><tr><th>NAME</th><th>BOGUS</th></tr></thead>"
        + "<tbody><tr><td>a</td><td>b</td></tr></tbody></table>"), "pardon", BASE));
  }
}
