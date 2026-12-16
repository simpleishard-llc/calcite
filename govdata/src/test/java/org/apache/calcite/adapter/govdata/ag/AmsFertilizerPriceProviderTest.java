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

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The report layouts of AMS 3195 / GX_GR210, each cut from a published release. */
@Tag("unit")
class AmsFertilizerPriceProviderTest {

  private static List<Map<String, Object>> parse(String... lines) throws IOException {
    return AmsFertilizerPriceProvider.parse(String.join("\n", lines), "test");
  }

  private static void assertRow(Map<String, Object> row, String product, double low,
      double high, double average) {
    assertEquals(product, row.get("product"));
    assertEquals(low, row.get("price_low_usd_per_short_ton"));
    assertEquals(high, row.get("price_high_usd_per_short_ton"));
    assertEquals(average, row.get("price_avg_usd_per_short_ton"));
  }

  @Test void textReportWithGradeInPlaceOfName() throws IOException {
    List<Map<String, Object>> rows = parse(
        "Springfield       Aug 12,2021     USDA-IL Dept of Ag Market News",
        "Product                                     Offer        Average     Change",
        "46-0-0                                  545.00-600.00    575.00     DN 15.00",
        "Farm Diesel Fuel per gal <1000 gallons    2.48-2.83       2.64      DN 0.03");
    assertEquals(1, rows.size());
    assertEquals("2021-08-12", rows.get(0).get("report_date"));
    assertRow(rows.get(0), "Urea (46-0-0)", 545, 600, 575);
  }

  @Test void pdfWithWrappedNamesAndSingleOffer() throws IOException {
    List<Map<String, Object>> rows = parse(
        "Report for week ending 05/31/2024",
        "Class Sale Type Package Price Range Average Change Freight Delivery Period",
        "ATS (Sulfate) Ask 350.00 350.00 0.00 F.O.B. Current",
        "MAP (Monoammonium Ask 760.00 - 810.00 792.17 0.00 F.O.B. Current",
        "Phosphate 11-34-0)",
        "Potash (White 0-0-62) Ask 471.00 - 540.00 513.42 (8.33) F.O.B. Current",
        "Fuels");
    assertRow(rows.get(0), "Ammonium thiosulfate", 350, 350, 350);
    assertRow(rows.get(1), "MAP (monoammonium phosphate)", 760, 810, 792.17);
    assertRow(rows.get(2), "Potash", 471, 540, 513.42);
  }

  @Test void pdfWithRangeSplitOverTwoLines() throws IOException {
    List<Map<String, Object>> rows = parse(
        "Report for 9/8/2022",
        "Product Offer Average Change ",
        "1150.00- UP ",
        "Anhydrous ammonia 1485.00 1243.89 91.03 ",
        "    ",
        "Ask - DELV(Applied)",
        "Liquid Nitrogen 28% spread 560.00-630.00 585.00 19.71 ");
    assertRow(rows.get(0), "Anhydrous ammonia", 1150, 1485, 1243.89);
    assertEquals("FOB", rows.get(0).get("freight_basis"));
    assertRow(rows.get(1), "Liquid nitrogen (28% N)", 560, 630, 585);
    assertEquals("delivered", rows.get(1).get("freight_basis"));
  }

  @Test void noBreakSpacesAndUnicodeHyphens() throws IOException {
    List<Map<String, Object>> rows = parse(
        "Report for  5/5/2022",
        "Product Unit Offer Average Change",
        "Urea 46‐0‐0 Per ton 900.00‐1020.00 985.67 UP 8.33");
    assertEquals("2022-05-05", rows.get(0).get("report_date"));
    assertRow(rows.get(0), "Urea (46-0-0)", 900, 1020, 985.67);
  }

  @Test void unknownProductFails() {
    assertThrows(IOException.class, () -> parse(
        "Report for 5/5/2022",
        "Product Unit Offer Average Change",
        "Gypsum Per ton 10.00-20.00 15.00 UNCH"));
  }
}
