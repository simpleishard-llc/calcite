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

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Parsing of the House Clerk's discharge petition list and signature pages. */
@Tag("unit")
class DischargePetitionsProviderTest {

  private static final String LIST_NEW =
      "<div id=\"x\">1 - 10 of 30 Results</div>"
      + "<div class=\"role-call-vote discharge-petition-result\"><div class=\"row\">"
      + "<div class=\"first-row heading\">Discharge Petition No. 1</div>"
      + "<p><label>Description:</label> Providing for the consideration of the resolution"
      + " (H. Res. 23) permitting parental remote voting by proxy.</p>"
      + "<a href=\"/DischargePetition/2025031001?Page=2\">View Petition</a>"
      + "<p><label>Bill Number:</label>"
      + "<a aria-label=\"Bill Number: H.Res. 164\" href=https://www.congress.gov/bill/119/HRes/164>"
      + "H.Res. 164</a></p>"
      + "<p><label>Petition Date:</label> March 10th, 2025</p>"
      + "<p><label>Sponsor:</label><a aria-label=\"Sponsor: Anna Paulina Luna\""
      + " href=\"/Members/L000596\">Anna Paulina Luna</a></p>"
      + "<p><label>Referral Date:</label> February 25th, 2025</p></div></div>";

  private static final String LIST_OLD =
      "<div class=\"role-call-vote discharge-petition-result\"><div class=\"row\">"
      + "<div class=\"first-row heading\">Discharge Petition No. 1</div>"
      + "<p><label>Description:</label> The Committee on Rules from the consideration of the"
      + " resolution.</p>"
      + "<a href=\"https://clerk.house.gov/dp/105/lrc/pd/petitions/Dis1.htm\">View Petition</a>"
      + "<p><label>Bill Number:</label><a aria-label=\"Bill Number: H.Res. 141\""
      + " href=https://www.congress.gov/bill/105/HRes/141>H.Res. 141</a></p>"
      + "<p><label>Petition Date:</label> September 11th, 1997</p>"
      + "<p><label>Sponsor:</label></p><p><label>Referral Date:</label></p></div></div>";

  private static final String DETAIL =
      "<table id=\"signatures-table\"><tbody>"
      + "<tr><td>1.</td><td><a href=\"/Members/L000596\">Anna Paulina Luna</a></td>"
      + "<td>Anna Paulina Luna</td><td>Florida</td><td>FL</td><td>13</td><td>Republican</td>"
      + "<td><span>03/10/2025 00:00:00</span> March 10th, 2025</td><td>x</td></tr>"
      + "<tr><td>2.</td><td><a href=\"/Members/F000483\">Laura Friedman</a></td>"
      + "<td>Laura Friedman</td><td>California</td><td>CA</td><td></td><td>Democratic</td>"
      + "<td><span>03/11/2025 00:00:00</span> March 11th, 2025</td><td>x</td></tr>"
      + "<tr id=\"nomatch\" style=\"display:none;\"><td></td><td></td><td></td><td></td><td></td>"
      + "<td colspan=\"6\">No data found</td><td></td><td></td><td></td></tr>"
      + "</tbody></table>";

  @Test void parsesListRowWithPetitionPage() throws IOException {
    List<DischargePetitionsProvider.Petition> ps =
        DischargePetitionsProvider.parseList(Jsoup.parse(LIST_NEW), 119);
    assertEquals(1, ps.size());
    DischargePetitionsProvider.Petition p = ps.get(0);
    assertEquals(1, p.number);
    assertEquals("H.Res. 164", p.billNumber);
    assertEquals(LocalDate.of(2025, 3, 10), p.petitionDate);
    assertEquals(LocalDate.of(2025, 2, 25), p.referralDate);
    assertEquals("Anna Paulina Luna", p.sponsorName);
    assertEquals("L000596", p.sponsorBioguideId);
    assertEquals("2025031001", p.detailId);
  }

  @Test void parsesOldListRowWithoutSponsorOrPage() throws IOException {
    DischargePetitionsProvider.Petition p =
        DischargePetitionsProvider.parseList(Jsoup.parse(LIST_OLD), 105).get(0);
    assertNull(p.sponsorName);
    assertNull(p.sponsorBioguideId);
    assertNull(p.referralDate);
    assertNull(p.detailId);
    assertEquals("https://clerk.house.gov/dp/105/lrc/pd/petitions/Dis1.htm", p.petitionUrl);
    Map<String, Object> row = DischargePetitionsProvider.petitionRow(p, null, DischargePetitionsProvider.committeeOf(p.description));
    assertNull(row.get("signature_count"));
    assertNull(row.get("reached_threshold"));
    assertEquals("Committee on Rules", row.get("committee"));
    assertEquals("1997-09-11", row.get("petition_date"));
  }

  @Test void parsesSignatures() throws IOException {
    Document doc = Jsoup.parse(DETAIL);
    List<Map<String, Object>> s = DischargePetitionsProvider.parseSignatures(doc);
    assertEquals(2, s.size());
    assertEquals(1, s.get(0).get("signature_number"));
    assertEquals("L000596", s.get(0).get("bioguide_id"));
    assertEquals("FL", s.get(0).get("state_code"));
    assertEquals("2025-03-10", s.get(0).get("signed_date"));
    assertNull(s.get(1).get("district"));
    assertEquals("Democratic", s.get(1).get("party"));
  }

  @Test void thresholdIsAMajorityOfTheHouse() throws IOException {
    DischargePetitionsProvider.Petition p =
        DischargePetitionsProvider.parseList(Jsoup.parse(LIST_NEW), 119).get(0);
    List<Map<String, Object>> two = DischargePetitionsProvider.parseSignatures(Jsoup.parse(DETAIL));
    assertEquals(2, DischargePetitionsProvider.petitionRow(p, two, null).get("signature_count"));
    assertFalse((Boolean) DischargePetitionsProvider.petitionRow(p, two, null).get("reached_threshold"));
    List<Map<String, Object>> many = new java.util.ArrayList<Map<String, Object>>();
    for (int i = 0; i < DischargePetitionsProvider.DISCHARGE_THRESHOLD; i++) {
      many.add(two.get(0));
    }
    assertTrue((Boolean) DischargePetitionsProvider.petitionRow(p, many, null).get("reached_threshold"));
  }

  @Test void committeeIsReadFromThePetitionText() {
    assertEquals("Committee on Rules", DischargePetitionsProvider.committeeOf(
        "move to discharge the  Committee on Rules from the consideration of the resolution"));
    assertNull(DischargePetitionsProvider.committeeOf("A bill to do something"));
  }

  @Test void badInputThrows() {
    assertThrows(IOException.class,
        () -> DischargePetitionsProvider.parseLongDate("not a date"));
    assertThrows(IOException.class, () -> DischargePetitionsProvider.parseSignatures(
        Jsoup.parse("<table id=\"signatures-table\"><tbody><tr><td>1.</td></tr></tbody></table>")));
  }
}
