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
package org.apache.calcite.adapter.govdata.ref;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The derived display columns of the canonical entity tables. */
@Tag("unit")
class EntityShortNameAndRoleTest {

  private static void shortens(String expected, String name) {
    assertEquals(expected, EntityBridgeListener.orgShortName(name), name);
  }

  @Test void legalEndingsComeOffAsWritten() {
    shortens("ARISTEIA CAPITAL", "ARISTEIA CAPITAL, L.L.C.");
    shortens("Apple", "Apple Inc.");
    shortens("BARCLAYS", "BARCLAYS PLC");
    shortens("JPMorgan Chase Bank", "JPMorgan Chase Bank, National Association");
    shortens("CITIBANK", "CITIBANK, N.A.");
    shortens("QUALCOMM", "QUALCOMM INC/DE");
    shortens("Coca-Cola", "Coca-Cola Co (The)");
    shortens("ACME DRILLING", "ACME DRILLING CO., INC.");
    shortens("Blackstone", "Blackstone L.P.");
    shortens("BOXSHOP", "BOXSHOP LIMITED, (THE)");
    shortens("CLUB HOUSE", "CLUB HOUSE, (THE)");
  }

  @Test void theJoinerBeforeAnEndingGoesWithIt() {
    shortens("Merck", "Merck & Co., Inc.");
    shortens("Eli Lilly", "Eli Lilly and Company");
  }

  @Test void wordsThatNameTheEntityStay() {
    shortens("Berkshire Hathaway", "Berkshire Hathaway");
    shortens("Apple Trust", "Apple Trust");
    shortens("Vanguard Group", "Vanguard Group Inc");
    shortens("Johnson & Johnson", "Johnson & Johnson");
    shortens("Costco", "Costco");
    shortens("Siemens AG", "Siemens AG");
  }

  @Test void anEndingThatIsTheNameStays() {
    shortens("The Limited", "The Limited");
    shortens("Bank of PA", "Bank of PA");
    shortens("Inc", "Inc");
    assertNull(EntityBridgeListener.orgShortName(null));
  }

  @Test void publicRoleNamesEveryRoleTheRowsIdsShow() {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("cms_physician_profile_id", "1");
    assertNull(EntityBridgeListener.publicRole(row));
    row.put("fec_candidate_id", "H0XX00000");
    row.put("officials_member_bioguide_id", "X000001");
    assertEquals("member_of_congress,candidate", EntityBridgeListener.publicRole(row));
    row.clear();
    row.put("officials_judge_jid", "7");
    assertEquals("judge", EntityBridgeListener.publicRole(row));
    row.clear();
    row.put("sec_reporting_person_cik", "0000000001");
    assertEquals("insider", EntityBridgeListener.publicRole(row));
  }
}
