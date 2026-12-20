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

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("unit")
class MedicaidSdpPreprintsTransformerTest {

  private static String item(String id, String state, String desc) {
    return "usa-accordion-wrapper\">\n<h4><button aria-controls=\"node-4711\">\n\tSDP Identifier:\n\t"
        + id + "\n    </button></h4>\n<div class=\"x\"><div class=\"grid-row\">\n"
        + "<div class=\"grid-col-12 margin-bottom-2 margin-top-1em\">\n" + state + "\n</div>\n</div>\n"
        + "<div class=\"grid-row\">\n<div class=\"grid-col-12 margin-bottom-3\">\n" + desc
        + "\n</div>\n</div>\n"
        + "<div><b>Approval Date:</b>\n May 15, 2025\n</div>\n"
        + "<div><b>Effective Date:</b>\n January 1, 2025\n</div>\n"
        + "<div><b>Links:</b><ul><li><a href=\"/medicaid/managed-care/downloads/" + id
        + ".pdf\" title=\"t\">Approval Package</a></li></ul></div>\n"
        + "<div><b>State Rating Period:</b>\n July 1, 2024\n -\n June 30, 2025\n</div>\n"
        + "<div><b>Payment Type:</b><span class=\"usa-chip\">Fee schedule</span>"
        + "<span class=\"usa-chip\">Value-based payment</span></div>\n"
        + "<div><b>Review Type:</b><span class=\"usa-chip\">New</span></div>\n"
        + "<div><b>Approval Period:</b><span class=\"usa-chip\">Single Rating Period</span></div>\n"
        + "<div><b>Provider Class:</b><span class=\"usa-chip\">Other</span></div>\n</div>\n";
  }

  @Test void parsesOneItem() {
    Map<String, Object> r = MedicaidSdpPreprintsTransformer.parsePage(item(
        "SC_Fee_Oth3_New_20240701-20250630", "South Carolina",
        "<p>Uniform increase up to $8,183,729.</p>")).get(0);
    assertEquals(4711L, r.get("node_id"));
    assertEquals("SC", r.get("state_abbr"));
    assertEquals("2025-05-15", r.get("approval_date"));
    assertEquals("2024-07-01", r.get("rating_period_start"));
    assertEquals("2025-06-30", r.get("rating_period_end"));
    assertEquals("Fee schedule; Value-based payment", r.get("payment_types"));
    assertEquals(8183729L, r.get("stated_amount_usd"));
    assertEquals("stated", r.get("amount_basis"));
    assertEquals("https://www.medicaid.gov/medicaid/managed-care/downloads/"
        + "SC_Fee_Oth3_New_20240701-20250630.pdf", r.get("approval_package_url"));
  }

  @Test void noStateTakesPrefixAndNullName() {
    Map<String, Object> r = MedicaidSdpPreprintsTransformer.parsePage(item(
        "NH_Fee_Oth1_Amendment_20250701-20260630", "No state", "<p>Minimum fee schedule.</p>"))
        .get(0);
    assertEquals("NH", r.get("state_abbr"));
    assertNull(r.get("state_name"));
    assertEquals("not_stated", r.get("amount_basis"));
    assertNull(r.get("stated_amount_usd"));
  }

  @Test void sumsParagraphsAndUnits() {
    Map<String, Object> r = MedicaidSdpPreprintsTransformer.parsePage(item(
        "KY_Fee_X_Amend_20260101-20261231", "Kentucky",
        "<p>a up to $1,887,207,120.<br>b up to $471,801,780.</p>")).get(0);
    assertEquals(2359008900L, r.get("stated_amount_usd"));
    r = MedicaidSdpPreprintsTransformer.parsePage(item("GA_Fee_X_New_20260101-20261231", "Georgia",
        "<p>up to $17.86 million</p>")).get(0);
    assertEquals(17860000L, r.get("stated_amount_usd"));
  }

  @Test void totalAmountWinsAndMultipleFiguresAreAmbiguous() {
    Map<String, Object> r = MedicaidSdpPreprintsTransformer.parsePage(item(
        "MD_VBP_X_New_20260401-20280331", "Maryland",
        "<p>up to $50 million for each period, for a total amount of $100,000,000.</p>")).get(0);
    assertEquals(100000000L, r.get("stated_amount_usd"));
    r = MedicaidSdpPreprintsTransformer.parsePage(item("MD_VBP_X_New_20260401-20280331", "Maryland",
        "<p>up to $72 million for 2025; $72 million for 2026</p>")).get(0);
    assertEquals("ambiguous", r.get("amount_basis"));
    assertNull(r.get("stated_amount_usd"));
    r = MedicaidSdpPreprintsTransformer.parsePage(item("MD_VBP_X_New_20260401-20280331", "Maryland",
        "<p>up to $104,200,00</p>")).get(0);
    assertEquals("ambiguous", r.get("amount_basis"));
  }

  @Test void listingStateWinsAndConflictIsFlagged() {
    Map<String, Object> r = MedicaidSdpPreprintsTransformer.parsePage(
        item("IA_Fee_X_New_20240701-20250630", "Florida", "<p>x</p>")).get(0);
    assertEquals("FL", r.get("state_abbr"));
    assertEquals("listing_conflicts_identifier", r.get("state_basis"));
    r = MedicaidSdpPreprintsTransformer.parsePage(
        item("Tx-Fee-Oth-Renewal-20230901-20240831", "Texas", "<p>x</p>")).get(0);
    assertEquals("listing", r.get("state_basis"));
    assertThrows(IllegalStateException.class, () -> MedicaidSdpPreprintsTransformer.parsePage(
        item("ZZ_Fee_X_New_20240701-20250630", "No state", "<p>x</p>")));
  }
}
