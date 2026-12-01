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
package org.apache.calcite.adapter.govdata.edu;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for {@link IpedsNetPriceByIncomeResponseTransformer}. */
@Tag("unit")
class IpedsNetPriceByIncomeResponseTransformerTest {

  private final IpedsNetPriceByIncomeResponseTransformer transformer =
      new IpedsNetPriceByIncomeResponseTransformer();

  private static Map<String, Object> source() {
    Map<String, Object> row = new LinkedHashMap<String, Object>();
    row.put("year", 2023);
    row.put("unitid", 100654);
    return row;
  }

  @Test void publicInStateColumnsBecomeOneRowPerReportedBand() {
    Map<String, Object> source = source();
    source.put("NPIS412", 12000);
    source.put("GIS4N12", 100);
    source.put("GIS4G12", 98);
    source.put("GIS4T12", 900000);
    source.put("GIS4A12", 9184);
    // Top band with students counted as zero and no published price.
    source.put("GIS4N52", 0);
    source.put("NPIS452", null);

    List<Map<String, Object>> rows = transformer.expand(source);

    assertEquals(2, rows.size());
    Map<String, Object> low = rows.get(0);
    assertEquals("0-30000", low.get("income_band"));
    assertEquals(0, low.get("income_min_usd"));
    assertEquals(30000, low.get("income_max_usd"));
    assertEquals("public_in_state", low.get("net_price_basis"));
    assertEquals(12000, low.get("avg_net_price"));
    assertEquals(100, low.get("title_iv_students_n"));
    assertEquals(98, low.get("grant_recipients_n"));
    assertEquals(900000, low.get("grant_aid_total"));
    assertEquals(9184, low.get("grant_aid_avg"));
    assertEquals(100654, low.get("unitid"));
    assertEquals(2023, low.get("year"));
    Map<String, Object> top = rows.get(1);
    assertEquals("110001+", top.get("income_band"));
    assertTrue(top.containsKey("income_max_usd"));
    assertNull(top.get("income_max_usd"));
    assertNull(top.get("avg_net_price"));
    assertEquals(0, top.get("title_iv_students_n"));
  }

  @Test void privateColumnsAreMarkedAsSuchAndNegativePricesSurvive() {
    Map<String, Object> source = source();
    source.put("NPT422", -150);
    source.put("GRN4N22", 7);

    List<Map<String, Object>> rows = transformer.expand(source);

    assertEquals(1, rows.size());
    assertEquals("30001-48000", rows.get(0).get("income_band"));
    assertEquals("private_or_program_reporter", rows.get(0).get("net_price_basis"));
    assertEquals(-150, rows.get(0).get("avg_net_price"));
    assertEquals(7, rows.get(0).get("title_iv_students_n"));
  }

  @Test void institutionWithoutIncomeDataYieldsNoRows() {
    assertTrue(transformer.expand(source()).isEmpty());
  }

  @Test void bandReportedUnderBothFamiliesFailsTheLoad() {
    Map<String, Object> source = source();
    source.put("NPIS412", 1);
    source.put("NPT412", 2);

    assertThrows(IllegalStateException.class, () -> transformer.expand(source));
  }

  @Test void sourceColumnsAndFileNameFollowTheNcesLayout() {
    assertEquals("sfa2223", transformer.csvBaseName("2023"));
    assertEquals("unitid", transformer.columnMap().get("UNITID"));
    assertEquals("NPIS452", transformer.columnMap().get("NPIS452"));
    assertEquals("GRN4A12", transformer.columnMap().get("GRN4A12"));
    // UNITID + 2 families x 5 measures x 5 bands.
    assertEquals(51, transformer.columnMap().size());
  }
}
