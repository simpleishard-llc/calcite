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

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Reads two laws of volume 76 (1962): Public Law 87-733 and a private law. */
@Tag("unit")
class StatutesAtLargeProviderTest {

  private static List<Map<String, Object>> rows(int volume) throws Exception {
    File xml;
    try {
      xml = new File(StatutesAtLargeProviderTest.class.getResource("/law/statute-76-sample.xml")
          .toURI());
    } catch (URISyntaxException e) {
      throw new IllegalStateException(e);
    }
    return StatutesAtLargeProvider.parse(xml, volume, "test");
  }

  @Test void readsCubaResolution() throws Exception {
    List<Map<String, Object>> rows = rows(76);
    assertEquals(2, rows.size());
    Map<String, Object> law = null;
    for (Map<String, Object> row : rows) {
      if ("76 Stat. 697".equals(row.get("stat_citation"))) {
        law = row;
      }
    }
    assertTrue(law != null, "Public Law 87-733 is a row");
    assertEquals("Public Law", law.get("document_type"));
    assertEquals("public", law.get("public_private"));
    assertEquals("Public Law 87\u2013733", law.get("law_citation"));
    assertEquals("1962-10-03", law.get("approved_date"));
    assertEquals(Integer.valueOf(87), law.get("congress"));
    assertEquals(Integer.valueOf(2), law.get("session"));
    assertEquals("S. J. Res. 230", law.get("bill_reference"));
    assertEquals("Expressing the determination of the United States with respect to the "
        + "situation in Cuba.", law.get("official_title"));
    String text = (String) law.get("law_text");
    assertTrue(text.contains("Marxist-Leninist"), text);
    assertTrue(text.contains("Resolved by the Senate and House"), text);
    assertFalse(text.contains("76 Stat. 697"), "page markers are dropped");
  }

  @Test void privateLawHasNoBillReferenceRequirement() throws Exception {
    for (Map<String, Object> row : rows(76)) {
      if ("Private Law".equals(row.get("document_type"))) {
        assertEquals("private", row.get("public_private"));
        assertEquals("76 Stat. 1263", row.get("stat_citation"));
        assertTrue(((String) row.get("law_text")).contains("Brunken"));
      }
    }
  }

  @Test void citationOutsideTheVolumeIsFlagged() throws Exception {
    for (Map<String, Object> row : rows(75)) {
      assertEquals(Boolean.FALSE, row.get("citation_in_volume"));
    }
    for (Map<String, Object> row : rows(76)) {
      assertEquals(Boolean.TRUE, row.get("citation_in_volume"));
    }
  }

  @Test void keepsMalformedCitationAndDropsVerbatimRepeats() throws Exception {
    String law = "<component><pLaw><meta><dc:title>Chap. I: x.</dc:title>"
        + "<citableAs>2 Stat. 329.</citableAs><dc:date>1802-01-01</dc:date>"
        + "<dc:type>Chapter</dc:type><docNumber>I</docNumber><congress>7</congress>"
        + "<session>1</session><publicPrivate>public</publicPrivate></meta>"
        + "<main><longTitle><officialTitle>x.</officialTitle></longTitle>"
        + "<section><content>Be it enacted, that the law is a law.</content></section></main>"
        + "</pLaw></component>";
    String xml = "<statutesAtLarge xmlns=\"http://schemas.gpo.gov/xml/uslm\" "
        + "xmlns:dc=\"http://purl.org/dc/elements/1.1/\"><main>" + law + law + "</main>"
        + "</statutesAtLarge>";
    File f = File.createTempFile("statute-test-", ".xml");
    try {
      java.nio.file.Files.write(f.toPath(), xml.getBytes(java.nio.charset.StandardCharsets.UTF_8));
      List<Map<String, Object>> rows = StatutesAtLargeProvider.parse(f, 2, "test");
      assertEquals(1, rows.size());
      assertEquals("2 Stat. 329.", rows.get(0).get("stat_citation"));
      assertEquals("329", rows.get(0).get("stat_page"));
      assertEquals(Boolean.TRUE, rows.get(0).get("citation_in_volume"));
      assertFalse(rows.get(0).containsKey("law_citation"));
    } finally {
      java.nio.file.Files.deleteIfExists(f.toPath());
    }
  }
}
