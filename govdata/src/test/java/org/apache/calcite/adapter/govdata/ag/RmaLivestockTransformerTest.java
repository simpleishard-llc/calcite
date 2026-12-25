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
package org.apache.calcite.adapter.govdata.ag;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Row mapping for the RMA livestock files, using rows copied from the 2022 files. */
@Tag("unit")
class RmaLivestockTransformerTest {

  private static final String LRP = "2022|2022|01|AL|001|Autauga                       |0801"
      + "|Feeder Cattle                 |81|Livestock Risk Protection|810|Steers Weight 2|208"
      + "|Endorsement Ending in August Yr1|2022-02-03|26|183.500|184.621|.993900|.041820|7.674"
      + "|2022-08-04|1|1|375|3093.75|8309|23741|15432|567703|24967";

  private static final String LGM = "2022|2022|17|IL|067|Hancock                       |0815|Swine"
      + "|82|Livestock Gross Margin|806|Sew Pig Finishing|801|Jan. - June Insurance Period"
      + "|2021-12-02|0|0|0|0|10|1400|0|0|0|0|0|.000000|.000000|.000000|.000000|.000000|.000000"
      + "|.000000|.000000|.000000|.000000|.000000|.000000|.000000|.000000|.000000|.000000"
      + "|.000000|.000000|.000000|.000000|1|0|10.00|.00|.00|.00|218926|11922|5603|6319|0";

  private static final String DRP = "2022|2022|04|AZ|013|Maricopa                           |0830"
      + "|Milk|83|Dairy Revenue Protection|A|Additional|831|Class Price Option|804"
      + "|Jul - Sep/Yr2 - Qtr3|2021-07-19 00:00:00.000|.9500|1.50|1.00|.00|.00|.00|1|0|21466666"
      + "|106461|241956|135495|5457255|0";

  @Test void lrpRow() {
    Map<String, Object> r = RmaLivestockTransformer.parseRow("lrp", LRP, "t");
    assertEquals("LRP", r.get("plan"));
    assertEquals(2022, r.get("year"));
    assertEquals("01001", r.get("county_fips"));
    assertEquals("Autauga", r.get("county_name"));
    assertEquals("2022-02-03", r.get("sales_effective_date"));
    assertEquals(26, r.get("endorsement_length_weeks"));
    assertEquals(0.9939, (Double) r.get("coverage_level"), 1e-9);
    assertEquals(375.0, r.get("insured_quantity"));
    assertEquals("head", r.get("quantity_unit"));
    assertEquals(8309.0, r.get("subsidy_amount"));
    assertEquals(23741.0, r.get("total_premium_amount"));
    assertEquals(15432.0, r.get("producer_premium_amount"));
    assertEquals(567703.0, r.get("liability_amount"));
    assertEquals(24967.0, r.get("indemnity_amount"));
    assertNull(r.get("protection_factor"));
  }

  @Test void lgmRow() {
    Map<String, Object> r = RmaLivestockTransformer.parseRow("lgm", LGM, "t");
    assertEquals("LGM", r.get("plan"));
    assertEquals("17067", r.get("county_fips"));
    assertEquals(1410.0, r.get("insured_quantity"));
    assertEquals("head", r.get("quantity_unit"));
    assertEquals(10.0, r.get("deductible_per_head"));
    assertEquals(218926.0, r.get("liability_amount"));
    assertEquals(11922.0, r.get("total_premium_amount"));
    assertEquals(5603.0, r.get("subsidy_amount"));
    assertEquals(6319.0, r.get("producer_premium_amount"));
    assertEquals(0.0, r.get("indemnity_amount"));
  }

  @Test void drpRow() {
    Map<String, Object> r = RmaLivestockTransformer.parseRow("drp", DRP, "t");
    assertEquals("DRP", r.get("plan"));
    assertEquals("A", r.get("coverage_type_code"));
    assertEquals("Class Price Option", r.get("type_name"));
    assertEquals("2021-07-19", r.get("sales_effective_date"));
    assertEquals(0.95, (Double) r.get("coverage_level"), 1e-9);
    assertEquals(21466666.0, r.get("insured_quantity"));
    assertEquals("cwt", r.get("quantity_unit"));
    assertEquals(106461.0, r.get("subsidy_amount"));
    assertEquals(241956.0, r.get("total_premium_amount"));
    assertEquals(135495.0, r.get("producer_premium_amount"));
    assertEquals(5457255.0, r.get("liability_amount"));
  }

  @Test void wrongFieldCountFails() {
    assertThrows(RuntimeException.class,
        () -> RmaLivestockTransformer.parseRow("drp", LRP, "t"));
  }
}
